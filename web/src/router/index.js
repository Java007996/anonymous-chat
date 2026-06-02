import { createRouter, createWebHistory } from 'vue-router'

/**
 * 路由配置
 * 
 * meta.requiresAuth: 标记页面需要登录才能访问
 * 路由守卫会检查 token 是否存在且未过期
 */

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/LoginView.vue')
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/HomeView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/matching',
    name: 'Matching',
    component: () => import('../views/MatchingView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('../views/ChatView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/settings',
    name: 'Settings',
    component: () => import('../views/SettingsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/vip',
    name: 'Vip',
    component: () => import('../views/VipView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/treehole',
    name: 'TreeHole',
    component: () => import('../views/TreeHoleView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('../views/ProfileView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/my-posts',
    name: 'MyPosts',
    component: () => import('../views/MyPostsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/feedback',
    name: 'Feedback',
    component: () => import('../views/FeedbackView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/privacy',
    name: 'Privacy',
    component: () => import('../views/PrivacyView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/liked-posts',
    name: 'LikedPosts',
    component: () => import('../views/LikedPostsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/ai-chat',
    name: 'AiChat',
    component: () => import('../views/AiChatView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/ai-settings',
    name: 'AiSettings',
    component: () => import('../views/AiSettingsView.vue'),
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 解析 JWT token 并检查是否过期
 * @param {string} token - JWT token
 * @returns {boolean} token 是否已过期
 */
function isTokenExpired(token) {
  if (!token) return true
  try {
    // 解析 JWT payload（第二部分）
    const payload = JSON.parse(atob(token.split('.')[1]))
    // exp 字段是秒级时间戳，转为毫秒比较
    return payload.exp * 1000 < Date.now()
  } catch {
    return true
  }
}

/**
 * 路由守卫 - 检查用户登录状态
 * 
 * 逻辑：
 * 1. 需要认证的页面：检查 token 是否存在且未过期
 * 2. 登录页：如果已登录，重定向到首页
 */
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('accessToken')
  
  // 需要认证的页面
  if (to.meta.requiresAuth) {
    if (!token || isTokenExpired(token)) {
      // token 不存在或已过期，清除登录状态并跳转登录页
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
      next('/login')
      return
    }
  }
  
  // 登录页：如果已登录，跳转首页
  if (to.path === '/login' && token && !isTokenExpired(token)) {
    next('/')
    return
  }
  
  next()
})

export default router
