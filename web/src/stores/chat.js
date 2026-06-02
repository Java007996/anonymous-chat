import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 聊天状态管理
 * 
 * 功能：
 * 1. 存储当前聊天对象信息
 * 2. 存储聊天消息列表
 * 3. 管理匹配和聊天状态
 * 4. 记录聊天开始时间（用于计时）
 */
export const useChatStore = defineStore('chat', () => {
  // 聊天对象信息
  const partner = ref(null)
  // 会话 ID
  const sessionId = ref(null)
  // 消息列表
  const messages = ref([])
  // 是否正在匹配中
  const isMatching = ref(false)
  // 对方是否正在输入
  const isTyping = ref(false)
  // 聊天开始时间戳
  const chatStartTime = ref(null)
  // 暗号匹配的暗号
  const secretMatch = ref(null)
  // 端到端加密状态
  const encryptionReady = ref(false)
  const encryptionStatus = ref('idle')
  const encryptionError = ref('')
  const pendingE2EEMessages = ref([])

  /**
   * 设置聊天对象
   * @param {Object} data - 对方用户信息（nickname, signature, gender, ageGroup, city）
   */
  function setPartner(data) {
    partner.value = data
  }

  /**
   * 设置会话 ID
   */
  function setSessionId(id) {
    sessionId.value = id
  }

  /**
   * 添加消息到列表
   * @param {Object} message - 消息对象（from, content, timestamp）
   */
  function addMessage(message) {
    messages.value.push({
      ...message,
      id: Date.now() + Math.random()  // 生成唯一 ID
    })
  }

  /**
   * 设置匹配状态
   */
  function setMatching(status) {
    isMatching.value = status
  }

  /**
   * 设置对方输入状态
   */
  function setPartnerTyping(status) {
    isTyping.value = status
  }

  /**
   * 设置暗号匹配
   */
  function setSecretMatch(secret) {
    secretMatch.value = secret
  }

  /**
   * 设置端到端加密状态
   */
  function setEncryptionStatus(status, error = '') {
    encryptionStatus.value = status
    encryptionError.value = error
    encryptionReady.value = status === 'ready'
  }

  /**
   * 暂存路由切换期间提前到达的加密消息
   */
  function queueE2EEMessage(message) {
    pendingE2EEMessages.value.push(message)
  }

  /**
   * 取出并清空待处理的加密消息
   */
  function consumePendingE2EEMessages() {
    const messages = [...pendingE2EEMessages.value]
    pendingE2EEMessages.value = []
    return messages
  }

  /**
   * 清除端到端加密状态
   */
  function resetEncryption() {
    encryptionReady.value = false
    encryptionStatus.value = 'idle'
    encryptionError.value = ''
    pendingE2EEMessages.value = []
  }

  /**
   * 开始聊天（记录开始时间）
   */
  function startChat() {
    resetEncryption()
    chatStartTime.value = Date.now()
  }

  /**
   * 清除聊天状态（结束聊天时调用）
   */
  function clearChat() {
    partner.value = null
    sessionId.value = null
    messages.value = []
    isTyping.value = false
    chatStartTime.value = null
    secretMatch.value = null
    resetEncryption()
  }

  return {
    partner,
    sessionId,
    messages,
    isMatching,
    isTyping,
    chatStartTime,
    secretMatch,
    encryptionReady,
    encryptionStatus,
    encryptionError,
    setPartner,
    setSessionId,
    addMessage,
    setMatching,
    setPartnerTyping,
    setSecretMatch,
    setEncryptionStatus,
    queueE2EEMessage,
    consumePendingE2EEMessages,
    resetEncryption,
    startChat,
    clearChat
  }
})
