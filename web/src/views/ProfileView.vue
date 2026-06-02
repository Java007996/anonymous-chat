<template>
  <div class="profile-page">
    <!-- 头部资料区 -->
    <div class="profile-header">
      <van-icon name="setting-o" class="settings-icon" @click="goSettings" />
      <div class="avatar-wrapper">
        <van-image round width="80" height="80" :src="user?.avatarUrl" class="avatar" />
      </div>
      <h2 class="nickname">{{ user?.nickname || '匿名用户' }}</h2>
      <p class="user-id">ID: {{ user?.id || '---' }} · 活跃等级 Lv.{{ Math.floor((user?.id || 0) % 10) + 1 }}</p>
      <div class="stats">
        <div class="stat-item">
          <div class="stat-num">{{ vipDaysRemaining }}</div>
          <div class="stat-label">VIP天数</div>
        </div>
      </div>
    </div>

    <!-- VIP 模块 -->
    <div class="vip-section" @click="goVip">
      <div class="vip-card">
        <div class="vip-left">
          <div class="vip-icon-wrapper">
            <van-icon name="vip-card" class="vip-icon" />
          </div>
          <div class="vip-info">
            <div class="vip-title">{{ isVip ? '会员' : '开通VIP' }}</div>
            <div class="vip-desc">{{ isVip ? `剩余${vipDaysRemaining}天 · 专享精准匹配` : '专享精准匹配 & 无限畅聊' }}</div>
          </div>
        </div>
        <button class="vip-btn">{{ isVip ? '立即续费' : '立即开通' }}</button>
      </div>
    </div>

    <!-- 功能列表组 1 -->
    <div class="list-group">
      <div class="list-item" @click="goMyPosts">
        <div class="list-left">
          <van-icon name="comment-o" />
          <span>我的树洞动态</span>
        </div>
        <van-icon name="arrow" class="list-arrow" />
      </div>
      <div class="list-item" @click="goLiked">
        <div class="list-left">
          <van-icon name="like-o" />
          <span>我赞过的</span>
        </div>
        <van-icon name="arrow" class="list-arrow" />
      </div>
    </div>

    <!-- 功能列表组 2 -->
    <div class="list-group">
      <div class="list-item" @click="goPrivacy">
        <div class="list-left">
          <van-icon name="shield-o" />
          <span>隐私与安全</span>
        </div>
        <van-icon name="arrow" class="list-arrow" />
      </div>
      <div class="list-item" @click="goFeedback">
        <div class="list-left">
          <van-icon name="service-o" />
          <span>反馈与帮助</span>
        </div>
        <van-icon name="arrow" class="list-arrow" />
      </div>
      <div class="list-item" @click="goAbout">
        <div class="list-left">
          <van-icon name="info-o" />
          <span>关于我们</span>
        </div>
        <div class="list-right">
          <span class="version">v2.4.0</span>
          <van-icon name="arrow" class="list-arrow" />
        </div>
      </div>
    </div>

    <div class="logout-section">
      <button class="logout-btn" @click="logout">退出登录</button>
    </div>

    <bottom-nav />
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { useUserStore } from '../stores/user'
import { disconnectWebSocket } from '../services/websocket'
import BottomNav from '../components/BottomNav.vue'

const router = useRouter()
const userStore = useUserStore()

const user = computed(() => userStore.user)
const isVip = computed(() => userStore.isVip)
const vipDaysRemaining = computed(() => userStore.vipDaysRemaining)

onMounted(() => {
  if (!userStore.user) {
    userStore.fetchProfile()
  }
})

function goSettings() {
  router.push('/settings')
}

function goVip() {
  router.push('/vip')
}

function goTreeHole() {
  router.push('/treehole')
}

function goMyPosts() {
  router.push('/my-posts')
}

function goLiked() {
  router.push('/liked-posts')
}

function goPrivacy() {
  router.push('/privacy')
}

function goFeedback() {
  router.push('/feedback')
}

function goAbout() {
  showToast('VeilMist v2.4.0')
}

async function logout() {
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '确定要退出登录吗？'
    })
    disconnectWebSocket()
    userStore.clearAuth()
    router.push('/login')
    showToast('已退出登录')
  } catch (e) {
    // cancelled
  }
}
</script>

<style scoped>
.profile-page {
  min-height: 100vh;
  background: #f9fafb;
  padding-bottom: 80px;
}

.profile-header {
  background: white;
  padding: 24px 24px 32px;
  text-align: center;
  position: relative;
}

.settings-icon {
  position: absolute;
  right: 24px;
  top: 24px;
  font-size: 24px;
  color: #6b7280;
}

.avatar-wrapper {
  margin-bottom: 16px;
}

.avatar {
  border: 4px solid #f9fafb;
}

.nickname {
  font-size: 18px;
  font-weight: bold;
  color: #1f2937;
  margin: 0 0 4px;
}

.user-id {
  font-size: 12px;
  color: #9ca3af;
  margin: 0;
}

.stats {
  display: flex;
  justify-content: center;
  gap: 32px;
  margin-top: 24px;
}

.stat-item {
  text-align: center;
}

.stat-num {
  font-size: 16px;
  font-weight: bold;
  color: #1f2937;
}

.stat-label {
  font-size: 10px;
  color: #9ca3af;
  text-transform: uppercase;
  margin-top: 2px;
}

.vip-section {
  padding: 0 16px;
  margin-top: -16px;
  margin-bottom: 24px;
}

.vip-card {
  background: #1f2937;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
}

.vip-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.vip-icon-wrapper {
  width: 40px;
  height: 40px;
  background: #374151;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.vip-icon {
  font-size: 24px;
  color: #fbbf24;
}

.vip-info {
  color: white;
}

.vip-title {
  font-size: 14px;
  font-weight: bold;
}

.vip-desc {
  font-size: 10px;
  color: #9ca3af;
  margin-top: 2px;
}

.vip-btn {
  padding: 6px 16px;
  background: white;
  color: #1f2937;
  border: none;
  border-radius: 9999px;
  font-size: 10px;
  font-weight: bold;
  cursor: pointer;
}

.list-group {
  background: white;
  margin-bottom: 16px;
}

.list-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
  cursor: pointer;
}

.list-item:last-child {
  border-bottom: none;
}

.list-left {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: #374151;
}

.list-left .van-icon {
  font-size: 20px;
  color: #6b7280;
}


.list-right {
  display: flex;
  align-items: center;
  gap: 4px;
}

.version {
  font-size: 10px;
  color: #d1d5db;
}

.logout-section {
  padding: 16px 24px;
}

.logout-btn {
  width: 100%;
  padding: 12px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  color: #9ca3af;
  font-size: 14px;
  font-weight: 500;
  border-radius: 12px;
  cursor: pointer;
}

.logout-btn:active {
  background: #f3f4f6;
}
</style>
