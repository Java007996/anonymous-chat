<template>
  <nav class="bottom-nav">
    <router-link to="/" class="nav-item" :class="{ active: $route.path === '/' }">
      <van-icon name="qr" :size="24" />
      <span>匹配</span>
    </router-link>
    <router-link to="/treehole" class="nav-item" :class="{ active: $route.path === '/treehole' }">
      <van-icon name="comment-o" :size="24" />
      <span>树洞</span>
    </router-link>
    <router-link to="/ai-chat" class="nav-item" :class="{ active: $route.path === '/ai-chat' || $route.path === '/ai-settings' }">
      <van-icon name="robot" :size="24" />
      <span>AI好友</span>
    </router-link>
    <router-link to="/profile" class="nav-item" :class="{ active: $route.path === '/profile' }">
      <van-icon name="contact" :size="24" />
      <span>我的</span>
    </router-link>
  </nav>
</template>

<style scoped>
.bottom-nav {
  position: fixed;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 100%;
  max-width: 430px;
  height: 70px;
  background: white;
  border-top: 1px solid #e5e7eb;
  display: flex;
  justify-content: space-around;
  align-items: center;
  padding-bottom: 10px;
  z-index: 100;
}

@media (max-width: 430px) {
  .bottom-nav {
    max-width: 100%;
    transform: none;
    left: 0;
  }
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: #9ca3af;
  text-decoration: none;
  font-size: 10px;
}

.nav-item.active {
  color: #1f2937;
  font-weight: bold;
}
</style>
