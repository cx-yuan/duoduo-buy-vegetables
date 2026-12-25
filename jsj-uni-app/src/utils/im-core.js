/**
 * IM WebSocket 核心模块 — 平台无关
 *
 * 提供协议常量、消息监听、心跳、指数退避重连、离线消息队列、
 * 网络恢复重连、AUTH_RESP 处理等公共能力。
 * 由各平台适配层（UniApp / 原生小程序 / H5）调用。
 */

// 消息类型枚举
const MsgType = {
  AUTH: 1,
  AUTH_RESP: 2,
  HEARTBEAT: 3,
  CHAT: 5,
  GROUP_CHAT: 6,
  MSG_PUSH: 7,
  ACK: 8,
  SYSTEM: 9
}

// 连接状态
const State = {
  IDLE: 'idle',
  CONNECTING: 'connecting',
  OPEN: 'open',         // TCP 已连通，尚未鉴权
  AUTHED: 'authed',     // 已鉴权，可业务收发
  CLOSED: 'closed'
}

/**
 * 创建一个 IM WebSocket 客户端实例
 *
 * @param {Object} options
 * @param {Function} options.getToken          - 返回当前用户 token
 * @param {Function} options.getWsUrl          - 返回 WebSocket 地址
 * @param {Function} options.createSocket      - 平台适配：创建 socket 连接，返回 socket 对象
 * @param {Function} options.sendSocket        - 平台适配：socket.send(data)
 * @param {Function} options.closeSocket       - 平台适配：socket.close()
 * @param {Function} options.onSocketOpen      - 平台适配：监听 open
 * @param {Function} options.onSocketMessage   - 平台适配：监听 message
 * @param {Function} options.onSocketClose     - 平台适配：监听 close
 * @param {Function} options.onSocketError     - 平台适配：监听 error
 * @param {Function} [options.onNetworkChange] - 可选：订阅网络状态，回调(isOnline)
 * @param {number}   [options.heartbeatInterval=30000] - 心跳间隔(ms)
 * @param {number}   [options.pongTimeout=10000]       - 心跳无响应超时(ms)
 * @param {number}   [options.maxReconnect=0]          - 最大重连次数，0 表示无限
 * @param {number}   [options.maxQueueSize=200]        - 离线消息队列上限
 */
function createImClient(options) {
  const {
    getToken,
    getWsUrl,
    createSocket,
    sendSocket,
    closeSocket,
    onSocketOpen,
    onSocketMessage,
    onSocketClose,
    onSocketError,
    onNetworkChange,
    heartbeatInterval = 30000,
    pongTimeout = 10000,
    maxReconnect = 0,
    maxQueueSize = 200
  } = options

  let socket = null
  let state = State.IDLE
  let isManualClose = false
  let reconnectTimer = null
  let heartbeatTimer = null
  let pongTimer = null
  let reconnectCount = 0
  let lastPongTs = 0

  // msgType -> [callback]
  const listeners = new Map()
  // 生命周期事件监听
  const lifecycleListeners = new Map()
  // 离线消息队列 [{msgType, body, requestId}]
  const pendingQueue = []

  // ---------- 公开 API ----------

  function connect() {
    if (state === State.CONNECTING || state === State.OPEN || state === State.AUTHED) return
    isManualClose = false
    state = State.CONNECTING

    const url = getWsUrl()
    socket = createSocket(url)

    onSocketOpen(socket, function () {
      state = State.OPEN
      reconnectCount = 0
      if (reconnectTimer) {
        clearTimeout(reconnectTimer)
        reconnectTimer = null
      }
      _emit('open')
      _auth()
      _startHeartbeat()
    })

    onSocketMessage(socket, function (data) {
      let packet
      try {
        packet = typeof data === 'string' ? JSON.parse(data) : data
      } catch (e) {
        return
      }
      // 任何消息都视为对端存活信号
      lastPongTs = Date.now()
      _clearPongTimer()
      _dispatch(packet)
    })

    onSocketClose(socket, function () {
      _handleDisconnect('close')
    })

    onSocketError(socket, function (err) {
      _emit('error', err)
      _handleDisconnect('error')
    })
  }

  function disconnect() {
    isManualClose = true
    state = State.CLOSED
    _clearReconnectTimer()
    _stopHeartbeat()
    if (socket) {
      try { closeSocket(socket) } catch (e) { /* ignore */ }
      socket = null
    }
    pendingQueue.length = 0
  }

  /**
   * 发送业务消息 — 未连接 / 未鉴权时进入离线队列，连接鉴权成功后自动 flush
   */
  function send(msgType, body, requestId) {
    const packet = {
      msgType: msgType,
      requestId: requestId || _uuid(),
      timestamp: Date.now(),
      body: body || {}
    }
    // AUTH / HEARTBEAT 直通，不进队列
    if (msgType === MsgType.AUTH || msgType === MsgType.HEARTBEAT) {
      if (state === State.OPEN || state === State.AUTHED) {
        _rawSend(packet)
      }
      return packet.requestId
    }
    if (state !== State.AUTHED) {
      _enqueue(packet)
      return packet.requestId
    }
    _rawSend(packet)
    return packet.requestId
  }

  function on(msgType, callback) {
    if (!listeners.has(msgType)) listeners.set(msgType, [])
    listeners.get(msgType).push(callback)
  }

  function off(msgType, callback) {
    if (!listeners.has(msgType)) return
    listeners.set(msgType, listeners.get(msgType).filter(fn => fn !== callback))
  }

  /**
   * 订阅生命周期事件：open / authed | auth-failed | kicked | close | error | reconnect
   */
  function onLifecycle(event, callback) {
    if (!lifecycleListeners.has(event)) lifecycleListeners.set(event, [])
    lifecycleListeners.get(event).push(callback)
  }

  function isConnected() {
    return state === State.OPEN || state === State.AUTHED
  }

  function isAuthed() {
    return state === State.AUTHED
  }

  function getState() {
    return state
  }

  // 供业务层在网络恢复时主动调用；也可由适配器通过 onNetworkChange 自动驱动
  function notifyOnline() {
    if (isManualClose) return
    if (state === State.CLOSED || state === State.IDLE) {
      reconnectCount = 0
      connect()
    }
  }

  // ---------- 内部方法 ----------

  function _auth() {
    const token = getToken()
    if (!token) {
      _emit('auth-failed', { reason: 'no-token' })
      disconnect()
      return
    }
    _rawSend({
      msgType: MsgType.AUTH,
      requestId: _uuid(),
      timestamp: Date.now(),
      body: { token: token }
    })
  }

  function _rawSend(packet) {
    if (!socket) return
    try {
      sendSocket(socket, JSON.stringify(packet))
    } catch (e) {
      // 写入失败视为连接已断开
      _handleDisconnect('send-error')
    }
  }

  function _startHeartbeat() {
    _stopHeartbeat()
    lastPongTs = Date.now()
    heartbeatTimer = setInterval(function () {
      if (state !== State.OPEN && state !== State.AUTHED) return
      _rawSend({
        msgType: MsgType.HEARTBEAT,
        requestId: _uuid(),
        timestamp: Date.now(),
        body: {}
      })
      // 心跳发出后启动 pong 超时
      _clearPongTimer()
      pongTimer = setTimeout(function () {
        // 超时未收到任何数据 — 视为半开连接，强制断开触发重连
        if (Date.now() - lastPongTs >= pongTimeout) {
          _emit('pong-timeout')
          if (socket) {
            try { closeSocket(socket) } catch (e) { /* ignore */ }
          }
        }
      }, pongTimeout)
    }, heartbeatInterval)
  }

  function _stopHeartbeat() {
    if (heartbeatTimer) {
      clearInterval(heartbeatTimer)
      heartbeatTimer = null
    }
    _clearPongTimer()
  }

  function _clearPongTimer() {
    if (pongTimer) {
      clearTimeout(pongTimer)
      pongTimer = null
    }
  }

  function _clearReconnectTimer() {
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }
  }

  function _handleDisconnect(_reason) {
    state = State.CLOSED
    _stopHeartbeat()
    _emit('close')
    if (!isManualClose) {
      _scheduleReconnect()
    }
  }

  function _scheduleReconnect() {
    if (maxReconnect > 0 && reconnectCount >= maxReconnect) {
      _emit('reconnect-abort', { count: reconnectCount })
      return
    }
    // 指数退避 + 20% 抖动，避免雪崩
    const base = Math.min(1000 * Math.pow(2, reconnectCount), 30000)
    const jitter = base * 0.2 * Math.random()
    const delay = Math.floor(base + jitter)
    reconnectCount++
    _emit('reconnect', { count: reconnectCount, delay: delay })
    reconnectTimer = setTimeout(function () { connect() }, delay)
  }

  function _dispatch(packet) {
    if (!packet || typeof packet.msgType !== 'number') return

    // AUTH_RESP：成功 -> flush 离线队列；失败 -> 通知业务登出
    if (packet.msgType === MsgType.AUTH_RESP) {
      const ok = packet.body && (packet.body.success === true || packet.body.code === 0)
      if (ok) {
        state = State.AUTHED
        _emit('authed', packet)
        _flushQueue()
      } else {
        _emit('auth-failed', packet)
        // 鉴权失败不再自动重连，避免 token 失效后死循环
        isManualClose = true
        if (socket) {
          try { closeSocket(socket) } catch (e) { /* ignore */ }
        }
      }
      return
    }

    // 服务端踢下线通知（约定：SYSTEM + body.type = 'kicked'）
    if (packet.msgType === MsgType.SYSTEM && packet.body && packet.body.type === 'kicked') {
      _emit('kicked', packet)
      isManualClose = true
      if (socket) {
        try { closeSocket(socket) } catch (e) { /* ignore */ }
      }
      return
    }

    const cbs = listeners.get(packet.msgType)
    if (cbs) cbs.forEach(fn => { try { fn(packet) } catch (e) { /* ignore */ } })
  }

  function _enqueue(packet) {
    if (pendingQueue.length >= maxQueueSize) {
      // 丢弃最旧一条，保证新消息不被阻塞
      pendingQueue.shift()
    }
    pendingQueue.push(packet)
  }

  function _flushQueue() {
    while (pendingQueue.length && state === State.AUTHED) {
      _rawSend(pendingQueue.shift())
    }
  }

  function _emit(event, payload) {
    const cbs = lifecycleListeners.get(event)
    if (cbs) cbs.forEach(fn => { try { fn(payload) } catch (e) { /* ignore */ } })
  }

  function _uuid() {
    // 优先使用密码学随机；降级到 Math.random
    try {
      if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
        return crypto.randomUUID()
      }
    } catch (e) { /* ignore */ }
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function (c) {
      const r = Math.random() * 16 | 0
      return (c === 'x' ? r : (r & 0x3 | 0x8)).toString(16)
    })
  }

  // 若适配层提供了网络状态订阅，接入自动恢复
  if (typeof onNetworkChange === 'function') {
    onNetworkChange(function (isOnline) {
      if (isOnline) notifyOnline()
    })
  }

  return {
    connect: connect,
    disconnect: disconnect,
    send: send,
    on: on,
    off: off,
    onLifecycle: onLifecycle,
    notifyOnline: notifyOnline,
    isConnected: isConnected,
    isAuthed: isAuthed,
    getState: getState,
    MsgType: MsgType,
    State: State
  }
}

// 同时支持 ES Module 和 CommonJS
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { MsgType: MsgType, State: State, createImClient: createImClient }
}
if (typeof exports !== 'undefined') {
  exports.MsgType = MsgType
  exports.State = State
  exports.createImClient = createImClient
}

// ES Module 导出（Vite / Rollup 构建时使用）
export { MsgType, State, createImClient }
