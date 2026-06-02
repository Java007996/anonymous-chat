<template>
  <div class="privacy-page">
    <van-nav-bar title="隐私与安全" left-arrow @click-left="goBack" fixed placeholder />

    <div class="content">
      <!-- 安全设置 -->
      <div class="section">
        <h2 class="section-title">安全设置</h2>
        <div class="card">
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-desc">其他人将无法看到你是否在线</span>
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-desc">通过暗号匹配找到你</span>
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-desc">只接收已匹配用户的消息</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 隐私说明 -->
      <div class="section">
        <h2 class="section-title">隐私说明</h2>
        <div class="card">
          <div class="privacy-item">
            <van-icon name="shield-o" />
            <div class="privacy-text">
              <span class="privacy-title">匿名保护</span>
              <span class="privacy-desc">您的真实身份信息不会被展示给其他用户</span>
            </div>
          </div>
          <div class="privacy-item">
            <van-icon name="eye-o" />
            <div class="privacy-text">
              <span class="privacy-title">数据加密</span>
              <span class="privacy-desc">所有聊天内容均经过加密传输</span>
            </div>
          </div>
          <div class="privacy-item">
            <van-icon name="delete-o" />
            <div class="privacy-text">
              <span class="privacy-title">不存储聊天记录</span>
              <span class="privacy-desc">聊天内容仅在内存中保存，服务重启后自动清除</span>
            </div>
          </div>
          <div class="privacy-item">
            <van-icon name="location-o" />
            <div class="privacy-text">
              <span class="privacy-title">IP 定位仅用于城市匹配</span>
              <span class="privacy-desc">您的 IP 地址不会被记录或分享给其他用户</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 举报与封禁 -->
      <div class="section">
        <h2 class="section-title">举报与封禁</h2>
        <div class="card">
          <div class="info-item">
            <p>• 24小时内被3个不同用户举报，账号将自动封禁24小时</p>
            <p>• 举报过的用户不会再被匹配到您</p>
            <p>• 封禁期间无法使用匹配和聊天功能</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'

const router = useRouter()


function goBack() {
  router.back()
}
</script>

<style scoped>
.privacy-page {
  min-height: 100vh;
  background: #f9fafb;
}

.content {
  padding: 16px;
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

.card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.setting-title {
  font-size: 14px;
  color: #374151;
}

.setting-desc {
  font-size: 12px;
  color: #9ca3af;
}

.privacy-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
}

.privacy-item:last-child {
  border-bottom: none;
}

.privacy-item .van-icon {
  font-size: 20px;
  color: #6b7280;
  margin-top: 2px;
}

.privacy-text {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.privacy-title {
  font-size: 14px;
  font-weight: 500;
  color: #374151;
}

.privacy-desc {
  font-size: 12px;
  color: #9ca3af;
}

.info-item {
  padding: 16px;
  font-size: 13px;
  color: #6b7280;
  line-height: 1.8;
}

.data-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-bottom: 1px solid #f3f4f6;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
}

.data-item:last-child {
  border-bottom: none;
}

.data-item:active {
  background: #f9fafb;
}

.data-item .van-icon {
  font-size: 20px;
  color: #6b7280;
}
</style>
