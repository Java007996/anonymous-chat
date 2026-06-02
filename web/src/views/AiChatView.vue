<template>
  <div class="ai-chat-page">
    <!-- 顶栏 -->
    <div class="top-bar">
      <van-icon name="arrow-left" class="back-icon" @click="goBack" />
      <h1 class="top-title">{{ aiFriend?.friendName || 'AI好友' }}</h1>
      <div class="top-actions">
        <van-icon name="delete-o" class="top-icon" @click="clearChat" />
        <van-icon name="setting-o" class="top-icon" @click="goSettings" />
      </div>
    </div>

    <!-- 人设切换 -->
    <div class="character-bar" @click="goSettings">
      <van-tag :type="characterTagType" size="medium">{{ characterLabel }}</van-tag>
      <span class="character-name">{{ aiFriend?.friendName }}</span>
      <van-icon name="arrow" class="character-arrow" />
    </div>

    <!-- 消息列表 -->
    <div class="chat-body" ref="chatBody">
      <!-- 欢迎消息 -->
      <div class="message-item ai" v-if="messages.length === 0 && greeting">
        <div class="message-bubble">
          <p>{{ greeting }}</p>
        </div>
      </div>

      <!-- 对话消息 -->
      <div class="message-item" v-for="msg in messages" :key="msg.id" :class="{ ai: msg.role === 'ai' }">
        <div class="message-bubble">
          <p>{{ msg.content }}</p>
          <span class="msg-time">{{ formatTime(msg.createdAt) }}</span>
        </div>
      </div>

      <!-- 正在输入 -->
      <div class="message-item ai" v-if="isTyping">
        <div class="message-bubble typing-bubble">
          <span class="typing-dots"></span>
        </div>
      </div>
    </div>

    <!-- 额度提示 -->
    <div class="quota-bar" v-if="remainingQuota !== null">
      <span>今日剩余: {{ remainingQuota }}/50</span>
    </div>

    <!-- 输入栏 -->
    <div class="chat-footer">
      <van-field v-model="inputText" placeholder="输入消息..." class="input-field" @keyup.enter="sendMessage" />
      <van-button type="primary" size="small" @click="sendMessage" :disabled="!inputText.trim() || isTyping">发送</van-button>
    </div>

    <!-- 首次进入 - 人设选择 -->
    <van-popup v-model:show="showCharacterSelect" position="bottom" :style="{ height: '70%' }" round>
      <character-select @selected="onCharacterSelected" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import api from '../services/api'
import CharacterSelect from '../components/CharacterSelect.vue'

const router = useRouter()
const chatBody = ref(null)
const inputText = ref('')
const messages = ref([])
const isTyping = ref(false)
const greeting = ref('')
const aiFriend = ref(null)
const remainingQuota = ref(null)
const showCharacterSelect = ref(false)

const characterLabel = computed(() => {
  if (!aiFriend.value) return ''
  const map = { warm: '温柔', humorous: '幽默', wise: '知心' }
  return map[aiFriend.value.characterType] || ''
})

const characterTagType = computed(() => {
  if (!aiFriend.value) return 'default'
  return 'primary'
})

onMounted(async () => {
  await loadFriend()
  if (!aiFriend.value) {
    showCharacterSelect.value = true
  } else {
    await Promise.all([loadHistory(), loadQuota(), loadGreeting()])
  }
})

async function loadFriend() {
  try {
    const res = await api.get('/ai/friend')
    aiFriend.value = res.data
  } catch (e) {
    console.error('加载好友配置失败', e)
  }
}

async function loadHistory() {
  try {
    const res = await api.get('/ai/history')
    messages.value = res.data.map(msg => ({
      ...msg,
      id: msg.id
    }))
    scrollToBottom()
  } catch (e) {
    console.error('加载历史失败', e)
  }
}

async function loadQuota() {
  try {
    const res = await api.get('/ai/quota')
    remainingQuota.value = res.data.remaining
  } catch (e) {
    console.error('加载额度失败', e)
  }
}

async function loadGreeting() {
  try {
    const res = await api.get('/ai/greeting', {
      params: { characterType: aiFriend.value?.characterType || 'warm' }
    })
    greeting.value = res.data.greeting
  } catch (e) {
    console.error('加载问候失败', e)
  }
}

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || isTyping.value) return

  inputText.value = ''
  isTyping.value = true

  // 添加用户消息到列表
  messages.value.push({
    id: Date.now(),
    content: text,
    role: 'user',
    createdAt: new Date().toISOString()
  })
  scrollToBottom()

  try {
    // 模拟打字延迟 1-3 秒
    const delay = 1000 + Math.random() * 2000
    await new Promise(resolve => setTimeout(resolve, delay))

    const res = await api.post('/ai/chat', { message: text })
    messages.value.push({
      id: Date.now() + 1,
      content: res.data.reply,
      role: 'ai',
      createdAt: new Date().toISOString()
    })
    remainingQuota.value = res.data.remaining
    scrollToBottom()
  } catch (e) {
    showToast(e.message || '发送失败')
  } finally {
    isTyping.value = false
  }
}

async function clearChat() {
  try {
    await showConfirmDialog({
      title: '清空对话',
      message: '确定要清空所有对话记录吗？'
    })
    await api.delete('/ai/clear')
    messages.value = []
    showToast('已清空')
  } catch (e) {
    // cancelled
  }
}

function goSettings() {
  router.push('/ai-settings')
}

function goBack() {
  router.back()
}

async function onCharacterSelected(data) {
  try {
    await api.post('/ai/friend', data)
    showCharacterSelect.value = false
    await loadFriend()
    await loadGreeting()
    await loadQuota()
  } catch (e) {
    showToast(e.message || '创建失败')
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.ai-chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f9fafb;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: white;
  border-bottom: 1px solid #f3f4f6;
}

.top-title {
  font-size: 18px;
  font-weight: bold;
  color: #1f2937;
  margin: 0;
}

.top-actions {
  display: flex;
  gap: 16px;
}

.top-icon {
  font-size: 20px;
  color: #6b7280;
  cursor: pointer;
}

.character-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: white;
  border-bottom: 1px solid #f3f4f6;
  cursor: pointer;
}

.character-name {
  font-size: 14px;
  color: #374151;
}

.character-arrow {
  margin-left: auto;
  font-size: 12px;
  color: #9ca3af;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.message-item {
  margin-bottom: 12px;
  display: flex;
}

.message-item.ai {
  justify-content: flex-start;
}

.message-item:not(.ai) {
  justify-content: flex-end;
}

.message-bubble {
  max-width: 75%;
  padding: 10px 14px;
  border-radius: 12px;
  background: white;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.message-item:not(.ai) .message-bubble {
  background: #1f2937;
  color: white;
}

.message-bubble p {
  margin: 0 0 4px;
  word-break: break-word;
  font-size: 14px;
  line-height: 1.5;
}

.msg-time {
  font-size: 10px;
  opacity: 0.6;
}

.typing-bubble {
  padding: 12px 16px;
}

.typing-dots {
  display: inline-block;
  width: 20px;
  height: 12px;
  background: radial-gradient(circle, #9ca3af 2px, transparent 2px) 0 0,
              radial-gradient(circle, #9ca3af 2px, transparent 2px) 8px 0,
              radial-gradient(circle, #9ca3af 2px, transparent 2px) 16px 0;
  animation: typing 1.5s infinite;
}

@keyframes typing {
  0%, 100% { opacity: 0.3; }
  50% { opacity: 1; }
}

.quota-bar {
  text-align: center;
  padding: 4px;
  font-size: 11px;
  color: #9ca3af;
  background: white;
}

.chat-footer {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: white;
  border-top: 1px solid #f3f4f6;
}

.input-field {
  flex: 1;
  margin-right: 8px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}
</style>
