<template>
  <div class="chat-bubble" :class="{ self: isSelf }">
    <p>{{ content }}</p>
    <span class="time">{{ timeText }}</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatTime } from '../utils/time'

const props = defineProps({
  content: String,
  timestamp: Number,
  isSelf: Boolean
})

const timeText = computed(() => formatTime(props.timestamp))
</script>

<style scoped>
.chat-bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 12px;
  background: white;
  margin: 4px 0;
}

.chat-bubble.self {
  background: #1989fa;
  color: white;
  margin-left: auto;
}

.chat-bubble p {
  margin: 0 0 4px;
  word-break: break-word;
}

.chat-bubble .time {
  font-size: 10px;
  opacity: 0.7;
}
</style>
