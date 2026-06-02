import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../services/api'

/**
 * 用户状态管理
 * 
 * 功能：
 * 1. 存储用户信息和认证 token
 * 2. 提供登录状态判断
 * 3. 封装用户信息获取和更新
 * 4. 登出时清除所有状态
 */
export const useUserStore = defineStore('user', () => {
  // 用户信息
  const user = ref(null)
  // 访问令牌（2小时有效）
  const accessToken = ref(localStorage.getItem('accessToken') || '')
  // 刷新令牌（7天有效）
  const refreshToken = ref(localStorage.getItem('refreshToken') || '')

  // 是否已登录（有 token 且有用户信息）
  const isLoggedIn = computed(() => !!accessToken.value && !!user.value)

  // 是否VIP
  const isVip = computed(() => user.value?.isVip || false)

  // VIP剩余天数
  const vipDaysRemaining = computed(() => user.value?.vipDaysRemaining || 0)

  /**
   * 设置认证 token
   * @param {string} access - 访问令牌
   * @param {string} refresh - 刷新令牌
   */
  function setTokens(access, refresh) {
    accessToken.value = access
    refreshToken.value = refresh
    localStorage.setItem('accessToken', access)
    localStorage.setItem('refreshToken', refresh)
  }

  /**
   * 设置用户信息
   */
  function setUser(data) {
    user.value = data
  }

  /**
   * 清除认证状态（登出时调用）
   */
  function clearAuth() {
    user.value = null
    accessToken.value = ''
    refreshToken.value = ''
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
  }

  /**
   * 获取用户信息（从服务器）
   */
  async function fetchProfile() {
    try {
      const res = await api.get('/user/profile')
      setUser(res.data)
    } catch (e) {
      console.error('获取用户信息失败', e)
    }
  }

  /**
   * 更新用户信息
   * @param {Object} data - 要更新的字段（nickname, signature, expectGender, tags 等）
   * @returns {Object} 更新后的用户信息
   */
  async function updateProfile(data) {
    const res = await api.put('/user/profile', data)
    setUser(res.data)
    return res.data
  }

  return {
    user,
    accessToken,
    refreshToken,
    isLoggedIn,
    isVip,
    vipDaysRemaining,
    setTokens,
    setUser,
    clearAuth,
    fetchProfile,
    updateProfile
  }
})
