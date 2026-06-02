<template>
  <div class="emoji-picker">
    <span v-for="emoji in emojis" :key="emoji" class="emoji-item" @click="$emit('select', emoji)">
      {{ emoji }}
    </span>
  </div>
</template>

<script setup>
defineEmits(['select'])

const emojis = ['😊', '😂', '🥰', '😎', '🤔', '😢', '😮', '👍', '❤️', '🎉', '🔥', '✨', '👋', '🙏', '💪', '🤝']
</script>

<style scoped>
.emoji-picker {
  display: flex;
  flex-wrap: wrap;
  padding: 12px;
}

.emoji-item {
  font-size: 24px;
  padding: 8px;
  cursor: pointer;
}

.emoji-item:hover {
  background: #f5f5f5;
  border-radius: 8px;
}
</style>
