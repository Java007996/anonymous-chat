import axios from 'axios'
import { useUserStore } from '../stores/user'
import router from '../router'

/**
 * API 请求封装
 * 
 * 功能：
 * 1. 自动携带 JWT token
 * 2. 统一处理响应格式
 * 3. token 过期自动跳转登录页
 * 4. 错误信息统一展示
 */

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

/**
 * 清除登录状态并跳转到登录页
 */
function clearAuthAndRedirect() {
  const userStore = useUserStore()
  userStore.clearAuth()
  router.push('/login')
}

/**
 * 请求拦截器 - 自动添加 Authorization header
 */
api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * 响应拦截器 - 统一处理响应和错误
 */
api.interceptors.response.use(
  // 响应成功（HTTP 200）
  response => {
    const res = response.data
    if (res.code === 200) {
      return res
    }
    // 业务错误处理
    if (res.code === 401 || res.message?.includes('token') || res.message?.includes('过期')) {
      clearAuthAndRedirect()
    }
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  // HTTP 错误处理
  error => {
    const res = error.response?.data
    // 401 未授权 - 跳转登录页
    if (error.response?.status === 401) {
      clearAuthAndRedirect()
      return Promise.reject(new Error(res?.message || '登录已过期'))
    }
    // 其他错误
    if (res?.message) {
      return Promise.reject(new Error(res.message))
    }
    return Promise.reject(new Error(error.message || '网络错误'))
  }
)

export default api
