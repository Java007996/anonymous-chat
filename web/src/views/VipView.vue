<template>
  <div class="vip-page">
    <van-nav-bar title="VIP会员" left-arrow @click-left="goBack" fixed placeholder />

    <div class="content">
      <!-- VIP状态卡片 -->
      <div class="vip-card">
        <div class="vip-icon-wrapper">
          <van-icon name="vip-card" class="vip-icon" />
        </div>
        <div class="vip-info">
          <h2 class="vip-title">{{ isVip ? '黑金会员' : '开通VIP' }}</h2>
          <p class="vip-desc">
            {{ isVip ? `剩余${vipDaysRemaining}天 · 专享精准匹配` : '解锁精准匹配 & 无限畅聊' }}
          </p>
        </div>
      </div>

      <!-- VIP特权 -->
      <div class="section">
        <h2 class="section-title">VIP特权</h2>
        <div class="privilege-card">
          <div class="privilege-item">
            <div class="privilege-icon">
              <van-icon name="friends-o" />
            </div>
            <div class="privilege-text">
              <span class="privilege-title">选择期望性别</span>
              <span class="privilege-desc">精准匹配心仪的TA</span>
            </div>
          </div>
          <div class="privilege-item">
            <div class="privilege-icon">
              <van-icon name="location-o" />
            </div>
            <div class="privilege-text">
              <span class="privilege-title">选择期望城市</span>
              <span class="privilege-desc">找到同城的聊天伙伴</span>
            </div>
          </div>
          <div class="privilege-item">
            <div class="privilege-icon">
              <van-icon name="underway-o" />
            </div>
            <div class="privilege-text">
              <span class="privilege-title">选择期望年龄段</span>
              <span class="privilege-desc">匹配同频的聊天对象</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 套餐选择 -->
      <div class="section">
        <h2 class="section-title">套餐选择</h2>
        <div class="package-list">
          <div
            class="package-item"
            v-for="pkg in packages"
            :key="pkg.id"
            :class="{ selected: selectedPackage?.id === pkg.id }"
            @click="selectPackage(pkg)"
          >
            <div class="package-info">
              <h3 class="package-name">{{ pkg.name }}</h3>
              <p class="package-desc">{{ pkg.description }}</p>
            </div>
            <div class="package-price">
              <span class="price-symbol">¥</span>
              <span class="price-num">{{ pkg.price }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部按钮 -->
      <div class="vip-footer">
        <van-button type="primary" block round disabled>
          暂未开放支付
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '../stores/user'
import api from '../services/api'

const router = useRouter()
const userStore = useUserStore()

const packages = ref([])
const selectedPackage = ref(null)

const isVip = computed(() => userStore.isVip)
const vipDaysRemaining = computed(() => userStore.vipDaysRemaining)

onMounted(async () => {
  try {
    const res = await api.get('/user/vip/packages')
    packages.value = res.data
  } catch (e) {
    console.error('获取套餐失败', e)
  }
})

function goBack() {
  router.back()
}

function selectPackage(pkg) {
  selectedPackage.value = pkg
  showToast(`选择了${pkg.name}，支付功能暂未开放`)
}
</script>

<style scoped>
.vip-page {
  min-height: 100vh;
  background: #f9fafb;
}

.content {
  padding: 16px;
}

.vip-card {
  background: #1f2937;
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.vip-icon-wrapper {
  width: 56px;
  height: 56px;
  background: #374151;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.vip-icon {
  font-size: 32px;
  color: #fbbf24;
}

.vip-info {
  color: white;
}

.vip-title {
  font-size: 20px;
  font-weight: bold;
  margin: 0 0 4px;
}

.vip-desc {
  font-size: 12px;
  color: #9ca3af;
  margin: 0;
}

.section {
  margin-bottom: 24px;
}

.section-title {
  font-size: 14px;
  font-weight: bold;
  color: #6b7280;
  margin: 0 0 12px 4px;
}

.privilege-card {
  background: white;
  border-radius: 16px;
  overflow: hidden;
}

.privilege-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
}

.privilege-item:last-child {
  border-bottom: none;
}

.privilege-icon {
  width: 40px;
  height: 40px;
  background: #f3f4f6;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #6b7280;
}

.privilege-text {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.privilege-title {
  font-size: 14px;
  font-weight: 500;
  color: #374151;
}

.privilege-desc {
  font-size: 12px;
  color: #9ca3af;
}

.package-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.package-item {
  background: white;
  border-radius: 16px;
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  border: 2px solid transparent;
  transition: border-color 0.2s;
}

.package-item.selected {
  border-color: #1f2937;
}

.package-name {
  font-size: 16px;
  font-weight: bold;
  color: #1f2937;
  margin: 0 0 4px;
}

.package-desc {
  font-size: 12px;
  color: #9ca3af;
  margin: 0;
}

.package-price {
  display: flex;
  align-items: baseline;
  color: #1f2937;
}

.price-symbol {
  font-size: 14px;
  font-weight: bold;
}

.price-num {
  font-size: 24px;
  font-weight: bold;
}

.vip-footer {
  padding: 16px 0;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}
</style>
