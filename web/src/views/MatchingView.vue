<template>
  <div class="matching-page">
    <van-icon name="arrow-left" size="24" class="back-btn" @click="cancelMatch" />
    
    <div class="matching-content">
      <div class="animation-container">
        <div class="pulse-ring"></div>
        <div class="pulse-ring delay"></div>
        <div class="center-icon">
          <van-icon name="lock" v-if="isSecretMatch" size="48" color="#fbbf24" />
          <van-icon name="search" v-else size="48" color="#f9fafb" />
        </div>
      </div>

      <h2 v-if="isSecretMatch">等待对方输入相同暗号...</h2>
      <h2 v-else>正在寻找聊天对象...</h2>
      <p class="tip">{{ statusText }}</p>
      <p class="time">已等待 {{ waitTime }} 秒</p>

      <van-button size="large" round block @click="cancelMatch" class="cancel-btn">
        取消匹配
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useChatStore } from '../stores/chat'
import { sendMatchCancel, connectWebSocket } from '../services/websocket'
import api from '../services/api'

const router = useRouter()
const chatStore = useChatStore()

const waitTime = ref(0)
let timer = null

const isSecretMatch = computed(() => !!chatStore.secretMatch)

const statusText = computed(() => {
  if (isSecretMatch.value) {
    return `暗号: ${chatStore.secretMatch}`
  }
  if (waitTime.value < 5) return '正在搜索附近的用户...'
  if (waitTime.value < 10) return '正在扩大搜索范围...'
  if (waitTime.value < 15) return '正在搜索同省用户...'
  return '正在搜索更多用户...'
})

onMounted(() => {
  timer = setInterval(() => {
    waitTime.value++
  }, 1000)

  connectWebSocket(handleMessage)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function handleMessage(data) {
  switch (data.type) {
    case 'MATCHED':
    case 'SECRET_MATCHED':
      chatStore.setPartner(data.partner)
      chatStore.setSessionId(data.sessionId)
      chatStore.startChat()
      chatStore.setMatching(false)
      router.push('/chat')
      break
    case 'MATCH_TIMEOUT':
      showToast(data.content)
      break
    case 'SYSTEM':
      showToast(data.content)
      break
    case 'E2EE_PUBLIC_KEY':
    case 'E2EE_READY':
    case 'TEXT_ENCRYPTED':
      chatStore.queueE2EEMessage(data)
      break
  }
}

async function cancelMatch() {
  try {
    if (isSecretMatch.value && chatStore.secretMatch) {
      // 暗号匹配取消
      await api.post('/match/secret/cancel', { secret: chatStore.secretMatch })
    } else {
      // 普通匹配取消
      await api.post('/match/cancel')
    }
    chatStore.setMatching(false)
    chatStore.setSecretMatch(null)
    router.push('/')
  } catch (e) {
    showToast(e.message || '取消失败')
  }
}
</script>

<style scoped>
.matching-page {
  min-height: 100vh;
  background: #1f2937;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.back-btn {
  position: absolute;
  top: 20px;
  left: 16px;
  color: rgba(255,255,255,0.6);
  z-index: 10;
}

.matching-content {
  text-align: center;
  color: #e5e7eb;
  padding: 20px;
}

.animation-container {
  position: relative;
  width: 120px;
  height: 120px;
  margin: 0 auto 32px;
}

.pulse-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 100%;
  height: 100%;
  border: 2px solid rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  animation: pulse 2s ease-out infinite;
}

.pulse-ring.delay {
  animation-delay: 1s;
}

@keyframes pulse {
  0% {
    transform: translate(-50%, -50%) scale(0.8);
    opacity: 1;
  }
  100% {
    transform: translate(-50%, -50%) scale(1.5);
    opacity: 0;
  }
}

.center-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 80px;
  height: 80px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(10px);
}

h2 {
  margin: 0 0 12px;
  font-size: 20px;
  color: #f9fafb;
}

.tip {
  margin: 0 0 8px;
  font-size: 14px;
  color: #9ca3af;
}

.time {
  margin: 0 0 32px;
  font-size: 16px;
  font-weight: bold;
  color: #fbbf24;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #e5e7eb;
}
</style>
