/**
 * 原生微信小程序 WebSocket 适配层
 * 基于 ./im-core.js 核心，适配 wx.connectSocket API
 */
var imCore = require('./im-core.js')
var config = require('../config.js')

function _getToken() {
  return wx.getStorageSync('token') || ''
}

function _getWsUrl() {
  return config.wsUrl || 'ws://localhost:9001/ws'
}

/** 订阅网络状态变化 — 网络恢复时由 core 自动重连 */
function _onNetworkChange(cb) {
  wx.onNetworkStatusChange(function (res) {
    cb(!!res.isConnected)
  })
}

var client = imCore.createImClient({
  getToken: _getToken,
  getWsUrl: _getWsUrl,
  onNetworkChange: _onNetworkChange,

  createSocket: function (url) {
    return wx.connectSocket({ url: url })
  },
  sendSocket: function (socket, data) {
    socket.send({ data: data })
  },
  closeSocket: function (socket) {
    socket.close()
  },
  onSocketOpen: function (socket, cb) {
    socket.onOpen(cb)
  },
  onSocketMessage: function (socket, cb) {
    socket.onMessage(function (res) { cb(res.data) })
  },
  onSocketClose: function (socket, cb) {
    socket.onClose(cb)
  },
  onSocketError: function (socket, cb) {
    socket.onError(cb)
  }
})

module.exports = {
  MsgType: imCore.MsgType,
  State: imCore.State,
  connect: client.connect,
  disconnect: client.disconnect,
  send: client.send,
  on: client.on,
  off: client.off,
  onLifecycle: client.onLifecycle,
  notifyOnline: client.notifyOnline,
  isConnected: client.isConnected,
  isAuthed: client.isAuthed,
  getState: client.getState
}
