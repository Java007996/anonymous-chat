<template>
  <div class="home-page">
    <div class="header">
      <h1 class="text-lg font-bold text-gray-800">VeilMist</h1>
    </div>

    <div class="content">
      <!-- 用户信息卡 -->
      <div class="user-card" @click="goProfile">
        <van-image round width="48" height="48" :src="user?.avatarUrl" class="avatar" />
        <div class="tags">
          <span class="tag">{{ user?.city || '未知' }}</span>
          <span class="tag">{{ genderText }}</span>
          <span class="tag">{{ user?.ageGroupText }}</span>
        </div>
      </div>

      <!-- 匹配操作 -->
      <div class="match-section">
        <button class="match-btn" @click="startMatch" :disabled="matching">
          {{ matching ? '匹配中...' : '开始匹配' }}
        </button>
        <p class="match-tip">点击开始匹配，系统将为你找到合适的聊天对象</p>
        <div class="divider">
          <span>或者</span>
        </div>
        <button class="secret-btn" @click="showSecretDialog = true">
          <van-icon name="lock" /> 暗号匹配
        </button>
        <p class="match-tip">输入相同暗号，与朋友快速配对</p>
      </div>

      <!-- 匹配偏好 -->
      <div class="preference-section">
        <h2 class="section-title">匹配偏好</h2>
        <div class="pref-card">
          <div class="pref-item" @click="isVip && (showGenderPicker = true)">
            <div class="pref-left">
              <van-icon name="vip-card-o" class="pref-icon" />
              <span>期望性别</span>
            </div>
            <div class="pref-right">
              <span>{{ expectGenderText }}</span>
              <van-icon name="arrow" v-if="isVip" />
            </div>
          </div>
          <div class="pref-item" @click="isVip && goSettings()">
            <div class="pref-left">
              <van-icon name="vip-card-o" class="pref-icon" />
              <span>期望年龄段</span>
            </div>
            <div class="pref-right">
              <span>{{ expectAgeGroupText }}</span>
              <van-icon name="arrow" v-if="isVip" />
            </div>
          </div>
          <div class="pref-item" @click="isVip && goSettings()">
            <div class="pref-left">
              <van-icon name="vip-card-o" class="pref-icon" />
              <span>期望城市</span>
            </div>
            <div class="pref-right">
              <span>{{ user?.expectCity || '不限' }}</span>
              <van-icon name="arrow" v-if="isVip" />
            </div>
          </div>
          <div class="pref-item" @click="isVip && goSettings()">
            <div class="pref-left">
              <van-icon name="vip-card-o" class="pref-icon" />
              <span>兴趣标签</span>
            </div>
            <div class="pref-right">
              <span>{{ user?.tags || '未设置' }}</span>
              <van-icon name="arrow" v-if="isVip" />
            </div>
          </div>
        </div>
      </div>

      <!-- VIP引导 -->
      <div class="vip-tip" v-if="!isVip" @click="goVip">
        <van-icon name="vip-card" />
        <span>开通VIP，解锁精准匹配</span>
        <van-icon name="arrow" />
      </div>

      <!-- 更多功能 -->
      <div class="more-section">
        <h2 class="section-title">更多功能</h2>
        <div class="more-card" @click="goTreeHole">
          <div class="more-left">
            <van-icon name="comment-o" />
            <span>匿名树洞</span>
          </div>
          <van-icon name="arrow" />
        </div>
      </div>
    </div>

    <!-- 暗号匹配弹窗 -->
    <van-dialog v-model:show="showSecretDialog" title="暗号匹配" show-cancel-button @confirm="onSecretConfirm" @cancel="onSecretCancel">
      <div class="secret-dialog-content">
        <p class="secret-tip">输入暗号，与朋友配对聊天</p>
        <van-field v-model="secretCode" placeholder="请输入暗号（如：hello123）" maxlength="50" clearable />
        <p class="secret-status" v-if="secretWaiting">
          <van-loading size="14px" /> 等待对方输入相同暗号...
        </p>
      </div>
    </van-dialog>

    <van-popup v-model:show="showGenderPicker" position="bottom">
      <van-picker :columns="genderColumns" @confirm="onGenderConfirm" @cancel="showGenderPicker = false" />
    </van-popup>

    <bottom-nav />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '../stores/user'
import { useChatStore } from '../stores/chat'
import { connectWebSocket } from '../services/websocket'
import api from '../services/api'
import BottomNav from '../components/BottomNav.vue'

const router = useRouter()
const userStore = useUserStore()
const chatStore = useChatStore()

const matching = ref(false)
const showGenderPicker = ref(false)
const showSecretDialog = ref(false)
const secretCode = ref('')
const secretWaiting = ref(false)

const user = computed(() => userStore.user)
const isVip = computed(() => userStore.isVip)
const vipDaysRemaining = computed(() => userStore.vipDaysRemaining)

const genderText = computed(() => {
  if (!user.value) return ''
  return user.value.gender === 1 ? '男' : '女'
})

const expectGenderText = computed(() => {
  if (!user.value) return ''
  const map = { 0: '女', 1: '男', 2: '不限' }
  return map[user.value.expectGender] || '不限'
})

const expectAgeGroupText = computed(() => {
  if (!user.value) return '不限'
  if (user.value.expectAgeGroup < 0) return '不限'
  const texts = ['00后', '95后', '90后', '85后', '80后及更早']
  return texts[user.value.expectAgeGroup] || '不限'
})

const genderColumns = [
  { text: '男', value: 1 },
  { text: '女', value: 0 },
  { text: '不限', value: 2 }
]

onMounted(() => {
  if (!userStore.user) {
    userStore.fetchProfile()
  }
  connectWebSocket(handleMessage)
})

function handleMessage(data) {
  switch (data.type) {
    case 'MATCHED':
      chatStore.setPartner(data.partner)
      chatStore.setSessionId(data.sessionId)
      chatStore.startChat()
      chatStore.setMatching(false)
      matching.value = false
      router.push('/chat')
      break
    case 'SECRET_MATCHED':
      secretWaiting.value = false
      showSecretDialog.value = false
      secretCode.value = ''
      chatStore.setPartner(data.partner)
      chatStore.setSessionId(data.sessionId)
      chatStore.startChat()
      chatStore.setMatching(false)
      chatStore.setSecretMatch(null)
      router.push('/chat')
      break
    case 'MATCH_TIMEOUT':
      showToast(data.content)
      matching.value = false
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

async function startMatch() {
  matching.value = true
  try {
    await api.post('/match/start')
    chatStore.setMatching(true)
    router.push('/matching')
  } catch (e) {
    matching.value = false
    showToast(e.message || '匹配失败')
  }
}

function goSettings() {
  router.push('/settings')
}

function goVip() {
  router.push('/vip')
}

function goTreeHole() {
  router.push('/treehole')
}

function goProfile() {
  router.push('/profile')
}

async function onGenderConfirm({ selectedOptions }) {
  const gender = selectedOptions[0].value
  await userStore.updateProfile({ expectGender: gender })
  showGenderPicker.value = false
  showToast('偏好已更新')
}

async function onSecretConfirm() {
  if (!secretCode.value.trim()) {
    showToast('请输入暗号')
    return
  }
  showSecretDialog.value = false
  try {
    const res = await api.post('/match/secret', { secret: secretCode.value.trim() })
    if (res.data) {
      showToast('匹配成功！')
    } else {
      chatStore.setMatching(true)
      chatStore.setSecretMatch(secretCode.value.trim())
      router.push('/matching')
    }
  } catch (e) {
    showToast(e.message || '匹配失败')
  }
  secretCode.value = ''
}

function onSecretCancel() {
  if (secretWaiting.value && secretCode.value) {
    api.post('/match/secret/cancel', { secret: secretCode.value.trim() }).catch(() => {})
  }
  secretWaiting.value = false
  secretCode.value = ''
}
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background: #f9fafb;
  padding-bottom: 80px;
}

.header {
  background: white;
  padding: 12px 16px;
  text-align: center;
  border-bottom: 1px solid #f3f4f6;
}

.content {
  padding: 16px;
}

.user-card {
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  cursor: pointer;
}

.avatar {
  flex-shrink: 0;
}

.tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.tag {
  padding: 4px 8px;
  background: #e5e7eb;
  color: #6b7280;
  font-size: 12px;
  border-radius: 4px;
}

.match-section {
  text-align: center;
  margin-bottom: 24px;
}

.match-btn {
  width: 100%;
  padding: 16px;
  background: #1f2937;
  color: white;
  border: none;
  border-radius: 9999px;
  font-size: 18px;
  font-weight: bold;
  cursor: pointer;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
  transition: transform 0.1s;
}

.match-btn:active {
  transform: scale(0.95);
}

.match-btn:disabled {
  opacity: 0.7;
}

.match-tip {
  margin-top: 12px;
  font-size: 12px;
  color: #9ca3af;
  padding: 0 32px;
}

.divider {
  display: flex;
  align-items: center;
  gap: 16px;
  margin: 16px 0;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e5e7eb;
}

.divider span {
  font-size: 12px;
  color: #9ca3af;
}

.secret-btn {
  width: 100%;
  padding: 12px;
  background: transparent;
  color: #1f2937;
  border: 2px solid #1f2937;
  border-radius: 9999px;
  font-size: 16px;
  font-weight: bold;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: background 0.1s;
}

.secret-btn:active {
  background: #f9fafb;
}

.section-title {
  font-size: 14px;
  font-weight: bold;
  color: #6b7280;
  margin: 0 0 12px 4px;
}

.pref-card {
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  overflow: hidden;
}

.pref-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
}

.pref-item:last-child {
  border-bottom: none;
}

.pref-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #374151;
}

.pref-icon {
  color: #9ca3af;
}

.pref-right {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #9ca3af;
}

.vip-tip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 12px 16px;
  margin-top: 16px;
  cursor: pointer;
}

.vip-tip .van-icon:first-child {
  color: #4b5563;
  font-size: 20px;
}

.vip-tip span {
  flex: 1;
  margin: 0 8px;
  font-size: 12px;
  font-weight: bold;
  color: #4b5563;
}

.vip-tip .van-icon:last-child {
  color: #9ca3af;
}

.more-section {
  margin-top: 24px;
  padding-bottom: 24px;
}

.more-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
}

.more-card:active {
  background: #f3f4f6;
}

.more-left {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  font-weight: 500;
  color: #374151;
}

.secret-dialog-content {
  padding: 16px;
}

.secret-tip {
  color: #666;
  font-size: 14px;
  margin-bottom: 16px;
  text-align: center;
}

.secret-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 16px;
  color: #e94560;
  font-size: 14px;
}
</style>
