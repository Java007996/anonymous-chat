<template>
  <div class="ai-settings-page">
    <van-nav-bar title="AI好友设置" left-arrow @click-left="goBack" fixed placeholder />

    <div class="content">
      <!-- 好友名称 -->
      <div class="section">
        <h2 class="section-title">好友名称</h2>
        <div class="card">
          <van-field v-model="friendName" placeholder="输入好友名称" />
        </div>
      </div>

      <!-- 性格选择 -->
      <div class="section">
        <h2 class="section-title">性格选择</h2>
        <div class="character-list">
          <div class="character-card" v-for="char in characters" :key="char.type" :class="{ selected: selectedType === char.type }" @click="selectedType = char.type">
            <div class="character-avatar" :style="{ background: char.color }">
              <van-icon :name="char.icon" size="28" color="white" />
            </div>
            <div class="character-info">
              <h3 class="character-name">{{ char.name }}</h3>
              <p class="character-desc">{{ char.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 保存按钮 -->
      <div class="btn-group">
        <van-button type="primary" block round @click="saveSettings" :loading="saving">
          保存设置
        </van-button>
      </div>

      <!-- 删除好友 -->
      <div class="danger-zone">
        <van-button block round @click="deleteFriend" class="danger-btn">
          删除当前AI好友
        </van-button>
        <p class="danger-tip">删除后将清空所有对话记录</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import api from '../services/api'

const router = useRouter()
const friendName = ref('')
const selectedType = ref('warm')
const saving = ref(false)

const characters = [
  { type: 'warm', name: '小暖', desc: '温柔善解人意，耐心倾听你的心声', icon: 'fire-o', color: 'linear-gradient(135deg, #fbbf24, #f59e0b)' },
  { type: 'humorous', name: '小乐', desc: '幽默活泼开朗，能活跃气氛逗你开心', icon: 'smile-o', color: 'linear-gradient(135deg, #34d399, #10b981)' },
  { type: 'wise', name: '小安', desc: '成熟稳重知心，像老朋友一样自然', icon: 'star-o', color: 'linear-gradient(135deg, #60a5fa, #3b82f6)' }
]

onMounted(async () => {
  try {
    const res = await api.get('/ai/friend')
    if (res.data) {
      friendName.value = res.data.friendName
      selectedType.value = res.data.characterType
    }
  } catch (e) {
    console.error('加载配置失败', e)
  }
})

function goBack() {
  router.back()
}

async function saveSettings() {
  saving.value = true
  try {
    await api.put('/ai/friend', {
      characterType: selectedType.value,
      friendName: friendName.value
    })
    showToast('保存成功')
    router.back()
  } catch (e) {
    showToast(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function deleteFriend() {
  try {
    await showConfirmDialog({
      title: '删除AI好友',
      message: '确定要删除当前AI好友吗？所有对话记录将被清空且无法恢复。'
    })
    await api.delete('/ai/friend')
    showToast('已删除')
    router.replace('/ai-chat')
  } catch (e) {
    // cancelled
  }
}
</script>

<style scoped>
.ai-settings-page {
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

.character-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.character-card {
  background: white;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 16px;
  border: 2px solid transparent;
  cursor: pointer;
  transition: border-color 0.2s;
}

.character-card.selected {
  border-color: #1f2937;
}

.character-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.character-info {
  flex: 1;
}

.character-name {
  font-size: 16px;
  color: #1f2937;
  margin: 0 0 2px;
}

.character-desc {
  font-size: 12px;
  color: #9ca3af;
  margin: 0;
}

.btn-group {
  margin-bottom: 24px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}

.danger-zone {
  text-align: center;
}

.danger-btn {
  background: white;
  border: 1px solid #ef4444;
  color: #ef4444;
}

.danger-tip {
  font-size: 12px;
  color: #9ca3af;
  margin-top: 8px;
}
</style>
