/**
 * WebSocket 服务封装
 * 
 * 功能：
 * 1. 自动连接和断开
 * 2. 心跳保活（每15秒）
 * 3. 断线自动重连（指数退避）
 * 4. 消息分发
 * 
 * 消息类型：
 * - HEARTBEAT: 心跳
 * - TEXT: 文本消息
 * - TYPING: 正在输入
 * - MATCHED: 匹配成功
 * - MATCH_TIMEOUT: 匹配超时
 * - PARTNER_LEFT: 对方离开
 * - CHAT_ENDED: 聊天结束
 * - SYSTEM: 系统通知
 */

let ws = null                    // WebSocket 实例
let reconnectAttempts = 0        // 重连尝试次数
const maxReconnectAttempts = 5   // 最大重连次数
const reconnectDelays = [1000, 2000, 4000, 8000, 16000, 30000]  // 重连延迟（毫秒）
let messageCallback = null       // 消息回调函数
let heartbeatTimer = null        // 心跳定时器

/**
 * 连接 WebSocket
 * @param {Function} onMessage - 收到消息时的回调函数
 */
export function connectWebSocket(onMessage) {
  const token = localStorage.getItem('accessToken')
  if (!token) return

  messageCallback = onMessage

  // 如果已连接，只更新回调
  if (ws && ws.readyState === WebSocket.OPEN) {
    return
  }

  // 构建 WebSocket URL
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const wsUrl = `${protocol}//${window.location.host}/ws/chat?token=${token}`

  ws = new WebSocket(wsUrl)

  // 连接成功
  ws.onopen = () => {
    reconnectAttempts = 0
    console.log('WebSocket connected')
    startHeartbeat()
  }

  // 收到消息
  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      messageCallback?.(data)
    } catch (e) {
      console.error('Parse message error:', e)
    }
  }

  // 连接关闭
  ws.onclose = () => {
    console.log('WebSocket disconnected')
    stopHeartbeat()
    attemptReconnect()
  }

  // 连接错误
  ws.onerror = (error) => {
    console.error('WebSocket error:', error)
  }
}

/**
 * 启动心跳定时器
 * 每15秒发送一次心跳，服务端45秒未收到心跳判定断线
 */
function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (ws && ws.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'HEARTBEAT' }))
    }
  }, 15000)
}

/**
 * 停止心跳定时器
 */
function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

/**
 * 尝试重连（指数退避策略）
 */
function attemptReconnect() {
  if (reconnectAttempts >= maxReconnectAttempts) {
    console.log('Max reconnect attempts reached')
    return
  }

  const delay = reconnectDelays[Math.min(reconnectAttempts, reconnectDelays.length - 1)]
  reconnectAttempts++

  setTimeout(() => {
    console.log(`Reconnect attempt ${reconnectAttempts}`)
    connectWebSocket(messageCallback)
  }, delay)
}

/**
 * 发送消息（内部方法）
 */
function send(data) {
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify(data))
  }
}

/**
 * 发送心跳
 */
export function sendHeartbeat() {
  send({ type: 'HEARTBEAT' })
}

/**
 * 发送文本消息
 * @param {string} content - 消息内容
 */
export function sendTextMessage(content) {
  send({ type: 'TEXT', content })
}

/**
 * 发送端到端加密公钥
 */
export function sendE2EEPublicKey(sessionId, publicKey, protocolVersion) {
  send({
    type: 'E2EE_PUBLIC_KEY',
    sessionId,
    publicKey,
    protocolVersion
  })
}

/**
 * 通知对方本端加密会话已就绪
 */
export function sendE2EEReady(sessionId, protocolVersion) {
  send({
    type: 'E2EE_READY',
    sessionId,
    protocolVersion
  })
}

/**
 * 发送端到端加密后的文本消息
 */
export function sendEncryptedTextMessage(envelope) {
  send(envelope)
}

/**
 * 发送正在输入状态
 * @param {boolean} isTyping - 是否正在输入
 */
export function sendTyping(isTyping) {
  send({ type: 'TYPING', isTyping })
}

/**
 * 发送开始匹配
 */
export function sendMatchStart() {
  send({ type: 'MATCH_START' })
}

/**
 * 发送取消匹配
 */
export function sendMatchCancel() {
  send({ type: 'MATCH_CANCEL' })
}

/**
 * 发送结束聊天
 */
export function sendChatEnd() {
  send({ type: 'CHAT_END' })
}

/**
 * 发送举报
 * @param {number} reportedId - 被举报用户ID
 * @param {number} sessionId - 会话ID
 * @param {string} reason - 举报原因
 */
export function sendReport(reportedId, sessionId, reason) {
  send({ type: 'REPORT', reportedId, sessionId, reason })
}

/**
 * 断开 WebSocket 连接
 */
export function disconnectWebSocket() {
  stopHeartbeat()
  if (ws) {
    ws.close()
    ws = null
  }
}

/**
 * 检查是否已连接
 */
export function isConnected() {
  return ws && ws.readyState === WebSocket.OPEN
}
