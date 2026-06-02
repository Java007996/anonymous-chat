<template>
  <div class="login-page">
    <div class="login-container">
      <!-- Logo & Title -->
      <div class="login-header">
        <div class="logo-icon">
          <van-icon name="chat-o" size="40" color="#1f2937" />
        </div>
        <h1 class="app-title">VeilMist</h1>
        <p class="app-desc">与陌生人随机聊天</p>
      </div>

      <!-- Login/Register Tabs -->
      <div class="login-card">
        <van-tabs v-model:active="activeTab" class="login-tabs">
          <van-tab title="登录">
            <van-form @submit="onLogin" class="form">
              <van-field
                v-model="loginForm.username"
                label="账号"
                placeholder="请输入账号"
                required
              />
              <van-field
                v-model="loginForm.password"
                label="密码"
                placeholder="请输入密码"
                type="password"
                required
              />
              <div class="btn-group">
                <van-button
                  type="primary"
                  block
                  round
                  native-type="submit"
                  :loading="loading"
                >
                  登录
                </van-button>
              </div>
            </van-form>
          </van-tab>

          <van-tab title="注册">
            <van-form @submit="onRegister" class="form">
              <van-field
                v-model="registerForm.username"
                label="账号"
                placeholder="请输入账号"
                required
              />
              <van-field
                v-model="registerForm.password"
                label="密码"
                placeholder="请输入密码"
                type="password"
                required
              />
              <van-field
                v-model="registerForm.nickname"
                label="昵称"
                placeholder="请输入昵称"
                required
              />
              <van-field label="性别" required>
                <template #input>
                  <van-radio-group v-model="registerForm.gender" direction="horizontal">
                    <van-radio :name="1">男</van-radio>
                    <van-radio :name="0">女</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field
                v-model="registerForm.birthYear"
                label="出生年份"
                placeholder="如 1995"
                type="number"
                required
              />
              <div class="btn-group">
                <van-button
                  type="primary"
                  block
                  round
                  native-type="submit"
                  :loading="loading"
                >
                  注册
                </van-button>
              </div>
            </van-form>
          </van-tab>
        </van-tabs>
      </div>

      <!-- Quick Entry -->
      <div class="quick-entry">
        <div class="divider">
          <span>或者</span>
        </div>
        <van-button
          block
          round
          @click="onQuickEntry"
          :loading="quickLoading"
          class="quick-btn"
        >
          随机身份快速体验
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '../stores/user'
import api from '../services/api'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref(0)
const loading = ref(false)
const quickLoading = ref(false)

const loginForm = ref({
  username: '',
  password: ''
})

const registerForm = ref({
  username: '',
  password: '',
  nickname: '',
  gender: 1,
  birthYear: ''
})

async function onLogin() {
  loading.value = true
  try {
    const res = await api.post('/auth/login', loginForm.value)
    userStore.setTokens(res.data.accessToken, res.data.refreshToken)
    userStore.setUser(res.data.user)
    showToast('登录成功')
    router.push('/')
  } catch (e) {
    showToast(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  loading.value = true
  try {
    const data = {
      ...registerForm.value,
      birthYear: parseInt(registerForm.value.birthYear)
    }
    const res = await api.post('/auth/register', data)
    userStore.setTokens(res.data.accessToken, res.data.refreshToken)
    userStore.setUser(res.data.user)
    showToast('注册成功')
    router.push('/')
  } catch (e) {
    showToast(e.message || '注册失败')
  } finally {
    loading.value = false
  }
}

async function onQuickEntry() {
  quickLoading.value = true
  try {
    const res = await api.post('/auth/quick-entry')
    userStore.setTokens(res.data.accessToken, res.data.refreshToken)
    userStore.setUser(res.data.user)
    showToast('进入成功')
    router.push('/')
  } catch (e) {
    showToast(e.message || '进入失败')
  } finally {
    quickLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: #f9fafb;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.login-container {
  width: 100%;
  max-width: 400px;
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo-icon {
  width: 72px;
  height: 72px;
  background: white;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.app-title {
  font-size: 24px;
  font-weight: bold;
  color: #1f2937;
  margin: 0 0 8px;
}

.app-desc {
  font-size: 14px;
  color: #9ca3af;
  margin: 0;
}

.login-card {
  background: white;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.login-tabs :deep(.van-tabs__wrap) {
  padding: 0 16px;
}

.form {
  padding: 16px 0;
}

.btn-group {
  padding: 16px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}

.quick-entry {
  margin-top: 24px;
}

.divider {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e5e7eb;
}

.divider span {
  padding: 0 16px;
  font-size: 12px;
  color: #9ca3af;
}

.quick-btn {
  background: white;
  border: 1px solid #e5e7eb;
  color: #374151;
}
</style>
