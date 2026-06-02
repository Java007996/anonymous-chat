<template>
  <div class="character-select">
    <div class="select-header">
      <h2>选择你的AI好友</h2>
      <p class="select-desc">选择一个性格，开始聊天吧</p>
    </div>

    <div class="character-list">
      <div class="character-card" v-for="char in characters" :key="char.type" :class="{ selected: selectedType === char.type }" @click="selectedType = char.type">
        <div class="character-avatar" :style="{ background: char.color }">
          <van-icon :name="char.icon" size="32" color="white" />
        </div>
        <h3 class="character-name">{{ char.name }}</h3>
        <p class="character-desc">{{ char.desc }}</p>
      </div>
    </div>

    <div class="name-input">
      <van-field v-model="friendName" label="好友名称" placeholder="留空使用默认名称" />
    </div>

    <div class="select-footer">
      <van-button type="primary" block round @click="onConfirm" :disabled="!selectedType">
        开始聊天
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const emit = defineEmits(['selected'])

const selectedType = ref('warm')
const friendName = ref('')

const characters = [
  { type: 'warm', name: '小暖', desc: '温柔善解人意，耐心倾听你的心声', icon: 'fire-o', color: 'linear-gradient(135deg, #fbbf24, #f59e0b)' },
  { type: 'humorous', name: '小乐', desc: '幽默活泼开朗，能活跃气氛逗你开心', icon: 'smile-o', color: 'linear-gradient(135deg, #34d399, #10b981)' },
  { type: 'wise', name: '小安', desc: '成熟稳重知心，像老朋友一样自然', icon: 'star-o', color: 'linear-gradient(135deg, #60a5fa, #3b82f6)' }
]

function onConfirm() {
  emit('selected', {
    characterType: selectedType.value,
    friendName: friendName.value || null
  })
}
</script>

<style scoped>
.character-select {
  padding: 24px 16px;
}

.select-header {
  text-align: center;
  margin-bottom: 24px;
}

.select-header h2 {
  font-size: 20px;
  color: #1f2937;
  margin: 0 0 8px;
}

.select-desc {
  font-size: 14px;
  color: #9ca3af;
  margin: 0;
}

.character-list {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.character-card {
  flex: 1;
  background: white;
  border-radius: 16px;
  padding: 16px 12px;
  text-align: center;
  border: 2px solid #e5e7eb;
  cursor: pointer;
  transition: border-color 0.2s;
}

.character-card.selected {
  border-color: #1f2937;
}

.character-avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 12px;
}

.character-name {
  font-size: 16px;
  color: #1f2937;
  margin: 0 0 4px;
}

.character-desc {
  font-size: 11px;
  color: #9ca3af;
  margin: 0;
  line-height: 1.4;
}

.name-input {
  margin-bottom: 24px;
}

.select-footer {
  padding: 0 16px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}
</style>
