<template>
  <div class="chat-page">
    <div class="chat-bg"></div>

    <div class="chat-header">
      <van-icon name="arrow-left" size="20" class="back-btn" @click="endChat" />
      <div class="header-center">
        <h3>{{ partner?.nickname }}</h3>
        <div class="partner-tags">
          <van-tag plain type="primary">{{ partner?.gender === 1 ? '男' : '女' }}</van-tag>
          <van-tag plain>{{ partner?.ageGroup }}</van-tag>
        </div>
        <p class="signature">{{ partner?.signature || '随缘聊天' }}</p>
        <span class="duration">已聊天 {{ chatDuration }}</span>
      </div>
      <div class="actions">
        <van-button size="small" type="warning" plain @click="showReportDialog = true">举报</van-button>
        <van-button size="small" type="danger" plain @click="endChat">结束</van-button>
      </div>
    </div>

    <div class="chat-body" ref="chatBody">
      <div v-if="encryptionStatusText" class="encryption-status" :class="{ error: chatStore.encryptionStatus === 'error' }">
        {{ encryptionStatusText }}
      </div>
      <div v-for="msg in messages" :key="msg.id" class="message-item" :class="{ self: msg.from === 'self' }">
        <div class="message-bubble">
          <p>{{ msg.content }}</p>
          <span class="time">{{ formatTime(msg.timestamp) }}</span>
        </div>
      </div>
      <div v-if="isTyping" class="typing-indicator">对方正在输入...</div>
    </div>

    <div class="chat-footer">
      <van-icon name="smile-o" size="24" @click="showEmoji = !showEmoji" class="emoji-btn" />
      <van-field
        v-model="inputText"
        :placeholder="inputPlaceholder"
        class="input-field"
        :disabled="!chatStore.encryptionReady"
        @input="handleInput"
        @keyup.enter="sendMessage"
      />
      <van-button type="primary" size="small" @click="sendMessage" :disabled="!canSend">发送</van-button>
    </div>

    <van-popup v-model:show="showEmoji" position="bottom" :style="{ height: '200px' }">
      <div class="emoji-panel">
        <span v-for="emoji in emojis" :key="emoji" class="emoji-item" @click="insertEmoji(emoji)">{{ emoji }}</span>
      </div>
    </van-popup>

    <van-dialog v-model:show="showReportDialog" title="举报" show-cancel-button @confirm="submitReport">
      <van-field v-model="reportReason" label="原因" placeholder="请输入举报原因" />
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { useChatStore } from '../stores/chat'
import {
  sendTyping,
  sendChatEnd,
  sendReport,
  connectWebSocket,
  sendE2EEPublicKey,
  sendE2EEReady,
  sendEncryptedTextMessage
} from '../services/websocket'
import {
  PROTOCOL_VERSION,
  clearE2EEContext,
  createE2EEContext,
  decryptText,
  encryptText,
  importPartnerPublicKey
} from '../services/crypto'
import { formatTime, formatChatDuration } from '../utils/time'

const router = useRouter()
const chatStore = useChatStore()

const chatBody = ref(null)
const inputText = ref('')
const showEmoji = ref(false)
const showReportDialog = ref(false)
const reportReason = ref('')
const currentTime = ref(Date.now())
let typingTimer = null
let durationTimer = null
let encryptionTimer = null
let e2eeContext = null

const partner = computed(() => chatStore.partner)
const messages = computed(() => chatStore.messages)
const isTyping = computed(() => chatStore.isTyping)
const chatDuration = computed(() => {
  currentTime.value
  return formatChatDuration(chatStore.chatStartTime)
})
const canSend = computed(() => chatStore.encryptionReady && !!inputText.value.trim())
const inputPlaceholder = computed(() => {
  if (chatStore.encryptionReady) return '输入消息...'
  if (chatStore.encryptionStatus === 'error') return '加密会话不可用'
  return '正在建立加密会话...'
})
const encryptionStatusText = computed(() => {
  if (chatStore.encryptionStatus === 'ready') return ''
  if (chatStore.encryptionStatus === 'error') {
    return chatStore.encryptionError || '加密会话建立失败，请重新匹配'
  }
  if (chatStore.encryptionStatus === 'starting' || chatStore.encryptionStatus === 'waiting') {
    return '正在建立端到端加密会话...'
  }
  return ''
})

const emojis = ['😊', '😂', '🥰', '😎', '🤔', '😢', '😮', '👍', '❤️', '🎉', '🔥', '✨', '👋', '🙏', '💪', '🤝']

onMounted(async () => {
  connectWebSocket(handleMessage)
  await startEncryption()
  await processPendingE2EEMessages()
  durationTimer = setInterval(() => {
    currentTime.value = Date.now()
  }, 1000)
  scrollToBottom()
})

onUnmounted(() => {
  if (durationTimer) clearInterval(durationTimer)
  if (typingTimer) clearTimeout(typingTimer)
  dropEncryptionContext()
})

async function handleMessage(data) {
  switch (data.type) {
    case 'TEXT':
      chatStore.addMessage({
        from: 'system',
        content: '收到一条未加密消息，已忽略',
        timestamp: Date.now()
      })
      scrollToBottom()
      break
    case 'TEXT_ENCRYPTED':
      await handleEncryptedMessage(data)
      break
    case 'E2EE_PUBLIC_KEY':
      await handleE2EEPublicKey(data)
      break
    case 'E2EE_READY':
      break
    case 'TYPING':
      chatStore.setPartnerTyping(data.isTyping)
      break
    case 'PARTNER_LEFT':
      showToast(data.content)
      dropEncryptionContext()
      chatStore.clearChat()
      router.push('/')
      break
    case 'CHAT_ENDED':
      dropEncryptionContext()
      chatStore.clearChat()
      router.push('/')
      break
    case 'REPORT_SUCCESS':
      showToast('举报已提交')
      break
  }
}

async function startEncryption() {
  if (!chatStore.sessionId) {
    chatStore.setEncryptionStatus('error', '缺少聊天会话，请重新匹配')
    return
  }

  try {
    chatStore.setEncryptionStatus('starting')
    e2eeContext = await createE2EEContext(chatStore.sessionId)
    sendE2EEPublicKey(chatStore.sessionId, e2eeContext.publicKey, PROTOCOL_VERSION)
    chatStore.setEncryptionStatus('waiting')
    encryptionTimer = setTimeout(() => {
      if (!chatStore.encryptionReady) {
        chatStore.setEncryptionStatus('error', '加密会话建立超时，请重新匹配')
      }
    }, 10000)
  } catch (error) {
    chatStore.setEncryptionStatus('error', '当前浏览器不支持端到端加密')
  }
}

async function handleE2EEPublicKey(data) {
  if (String(data.sessionId) !== String(chatStore.sessionId)) return
  if (!e2eeContext) {
    chatStore.queueE2EEMessage(data)
    return
  }
  if (e2eeContext.ready) return

  try {
    await importPartnerPublicKey(e2eeContext, data.publicKey)
    if (encryptionTimer) {
      clearTimeout(encryptionTimer)
      encryptionTimer = null
    }
    chatStore.setEncryptionStatus('ready')
    sendE2EEReady(chatStore.sessionId, PROTOCOL_VERSION)
    await processPendingE2EEMessages()
  } catch (error) {
    chatStore.setEncryptionStatus('error', '加密会话建立失败，请重新匹配')
  }
}

async function handleEncryptedMessage(data) {
  if (!e2eeContext?.ready) {
    chatStore.queueE2EEMessage(data)
    return
  }

  try {
    const content = await decryptText(e2eeContext, data)
    chatStore.addMessage({
      from: 'partner',
      content,
      timestamp: data.timestamp
    })
  } catch (error) {
    chatStore.addMessage({
      from: 'system',
      content: '收到一条无法解密的消息',
      timestamp: Date.now()
    })
  }
  scrollToBottom()
}

async function processPendingE2EEMessages() {
  const pending = chatStore.consumePendingE2EEMessages()
  for (const message of pending) {
    await handleMessage(message)
  }
}

function dropEncryptionContext() {
  if (encryptionTimer) {
    clearTimeout(encryptionTimer)
    encryptionTimer = null
  }
  clearE2EEContext(e2eeContext)
  e2eeContext = null
}

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text) return
  if (!e2eeContext?.ready || !chatStore.encryptionReady) {
    showToast('端到端加密会话尚未建立')
    return
  }

  try {
    const envelope = await encryptText(e2eeContext, text)
    chatStore.addMessage({
      from: 'self',
      content: text,
      timestamp: envelope.timestamp
    })
    sendEncryptedTextMessage(envelope)
    inputText.value = ''
    scrollToBottom()
  } catch (error) {
    chatStore.setEncryptionStatus('error', '消息加密失败，请重新匹配')
  }
}

function insertEmoji(emoji) {
  inputText.value += emoji
  showEmoji.value = false
}

function handleInput() {
  if (!chatStore.encryptionReady) return
  sendTyping(true)
  if (typingTimer) clearTimeout(typingTimer)
  typingTimer = setTimeout(() => sendTyping(false), 1000)
}

async function endChat() {
  try {
    await showConfirmDialog({
      title: '结束聊天',
      message: '确定要结束当前聊天吗？'
    })
    sendChatEnd()
    dropEncryptionContext()
    chatStore.clearChat()
    router.push('/')
  } catch (e) {
    // cancelled
  }
}

async function submitReport() {
  if (!reportReason.value.trim()) {
    showToast('请输入举报原因')
    return
  }
  sendReport(partner.value, chatStore.sessionId, reportReason.value)
  showReportDialog.value = false
  reportReason.value = ''
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}
</script>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  position: relative;
  background: #f5f5f0;
}

.chat-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: url('/src/static/backimg.png') center/cover no-repeat;
  z-index: 0;
  transform: scale(1.1);
  opacity: 0.6;
}

.chat-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(0,0,0,0.06);
  z-index: 1;
}

.back-btn {
  color: #666;
  margin-right: 8px;
}

.header-center {
  text-align: center;
  flex: 1;
}

.header-center h3 {
  margin: 0 0 4px;
  font-size: 16px;
  color: #333;
}

.header-center .partner-tags {
  display: flex;
  justify-content: center;
  gap: 6px;
  margin-bottom: 4px;
}

.header-center .partner-tags .van-tag {
  font-size: 10px;
}

.header-center .signature {
  margin: 0 0 4px;
  font-size: 11px;
  color: #999;
}

.header-center .duration {
  font-size: 11px;
  color: #e94560;
}

.actions {
  display: flex;
  gap: 8px;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  z-index: 1;
}

.encryption-status {
  margin: 0 auto 12px;
  max-width: 80%;
  padding: 8px 10px;
  border-radius: 8px;
  background: rgba(31, 41, 55, 0.72);
  color: #fff;
  font-size: 12px;
  text-align: center;
}

.encryption-status.error {
  background: rgba(185, 28, 28, 0.82);
}

.message-item {
  margin-bottom: 12px;
  display: flex;
}

.message-item.self {
  justify-content: flex-end;
}

.message-bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 12px;
  background: #f87389;
  backdrop-filter: blur(5px);
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
}

.message-item.self .message-bubble {
  background: rgba(255, 255, 255, 0.9);
  color: #666;
}

.message-bubble p {
  margin: 0 0 4px;
  word-break: break-word;
}

.message-bubble .time {
  font-size: 10px;
  opacity: 0.7;
}

.typing-indicator {
  font-size: 12px;
  color: #666;
  padding: 8px 0;
}

.chat-footer {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-top: 1px solid rgba(0,0,0,0.06);
  z-index: 1;
}

.emoji-btn {
  margin-right: 8px;
  color: #e94560;
}

.input-field {
  flex: 1;
  margin-right: 8px;
}

:deep(.van-button--primary) {
  background: #e94560;
  border-color: #e94560;
}

.emoji-panel {
  display: flex;
  flex-wrap: wrap;
  padding: 12px;
}

.emoji-item {
  font-size: 24px;
  padding: 8px;
  cursor: pointer;
}

.emoji-item:hover {
  background: #f5f5f0;
  border-radius: 8px;
}
</style>
