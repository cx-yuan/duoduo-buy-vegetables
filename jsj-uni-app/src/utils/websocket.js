/**
 * UniApp WebSocket 适配层
 * 基于 ./im-core.js 核心，适配 uni.connectSocket API
 */
import { createImClient, MsgType, State } from './im-core.js'
import { getToken } from './auth'
import { getCurrentConfig } from '../config/index'

/** 订阅网络状态变化 — 网络恢复时由 core 自动重连 */
function onNetworkChange(cb) {
  uni.onNetworkStatusChange((res) => cb(res.networkType !== 'none' && res.isConnected !== false))
}

const client = createImClient({
  getToken,
  getWsUrl: () => getCurrentConfig().wsUrl,
  onNetworkChange,

  createSocket: (url) => uni.connectSocket({ url, complete: () => {} }),
  sendSocket: (socket, data) => socket.send({ data }),
  closeSocket: (socket) => socket.close(),
  onSocketOpen: (socket, cb) => socket.onOpen(cb),
  onSocketMessage: (socket, cb) => socket.onMessage(({ data }) => cb(data)),
  onSocketClose: (socket, cb) => socket.onClose(cb),
  onSocketError: (socket, cb) => socket.onError(cb)
})

export const {
  connect,
  disconnect,
  send,
  on,
  off,
  onLifecycle,
  notifyOnline,
  isConnected,
  isAuthed,
  getState
} = client
export { MsgType, State }
