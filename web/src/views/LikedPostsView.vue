<template>
  <div class="liked-page">
    <van-nav-bar title="我赞过的" left-arrow @click-left="goBack" fixed placeholder />

    <div class="content" v-if="posts.length > 0">
      <div class="post-card" v-for="post in posts" :key="post.id" @click="showDetail(post)">
        <div class="post-author">
          <div class="author-avatar">
            <van-icon name="friends-o" />
          </div>
          <div class="author-info">
            <div class="author-name">{{ post.nickname }}</div>
            <div class="author-time">{{ formatTime(post.createdAt) }}</div>
          </div>
        </div>
        <div class="post-text">{{ post.content }}</div>
        <div class="post-actions">
          <div class="action-item liked">
            <van-icon name="good-job" />
            <span>{{ post.likeCount }}</span>
          </div>
          <div class="action-item">
            <van-icon name="chat-o" />
            <span>{{ post.replyCount }}</span>
          </div>
        </div>
      </div>
      <div class="bottom-text">—— 已经到底啦 ——</div>
    </div>

    <div class="empty-state" v-else>
      <van-icon name="good-job-o" size="48" color="#d1d5db" />
      <p>你还没有赞过任何帖子</p>
    </div>

    <!-- 帖子详情弹窗 -->
    <van-popup v-model:show="showDetailPopup" position="bottom" :style="{ height: '80%' }" round>
      <div class="detail-container" v-if="currentPost">
        <div class="detail-header">
          <span class="nickname">{{ currentPost.nickname }}</span>
          <van-icon name="cross" @click="showDetailPopup = false" />
        </div>
        <div class="detail-content">{{ currentPost.content }}</div>
        <div class="detail-actions">
          <span @click="toggleLike">
            <van-icon :name="isLiked ? 'good-job' : 'good-job-o'" :color="isLiked ? '#1f2937' : ''" />
            {{ currentPost.likeCount }}
          </span>
        </div>
        <van-divider>回复</van-divider>
        <div class="reply-list">
          <div class="reply-item" v-for="reply in replies" :key="reply.id">
            <span class="reply-nickname">{{ reply.nickname }}:</span>
            <span class="reply-content">{{ reply.content }}</span>
            <span class="reply-time">{{ formatTime(reply.createdAt) }}</span>
          </div>
          <div v-if="replies.length === 0" class="no-reply">暂无回复</div>
        </div>
        <div class="reply-input">
          <van-field v-model="replyContent" placeholder="写下你的回复..." />
          <van-button type="primary" size="small" @click="submitReply">发送</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import api from '../services/api'
import { formatTime } from '../utils/time'

const router = useRouter()
const posts = ref([])
const page = ref(1)

const showDetailPopup = ref(false)
const currentPost = ref(null)
const replies = ref([])
const replyContent = ref('')
const isLiked = ref(false)

onMounted(() => {
  loadPosts()
})

async function loadPosts() {
  try {
    const res = await api.get('/post/liked', {
      params: { page: page.value, size: 20 }
    })
    posts.value = res.data.map(post => ({ ...post, userLiked: true }))
  } catch (e) {
    showToast(e.message || '加载失败')
  }
}

function goBack() {
  router.back()
}

async function showDetail(post) {
  replies.value = []
  isLiked.value = false
  currentPost.value = post
  showDetailPopup.value = true
  replyContent.value = ''
  
  try {
    const [replyRes, likeRes] = await Promise.all([
      api.get(`/post/${post.id}/replies`),
      api.get(`/post/${post.id}/liked`)
    ])
    replies.value = replyRes.data
    isLiked.value = likeRes.data
  } catch (e) {
    console.error('加载详情失败', e)
  }
}

async function toggleLike() {
  try {
    const res = await api.post(`/post/${currentPost.value.id}/like`)
    isLiked.value = res.data
    if (res.data) {
      currentPost.value.likeCount++
    } else {
      currentPost.value.likeCount--
    }
  } catch (e) {
    showToast(e.message || '操作失败')
  }
}

async function submitReply() {
  if (!replyContent.value.trim()) {
    showToast('请输入回复内容')
    return
  }
  try {
    await api.post(`/post/${currentPost.value.id}/reply`, { content: replyContent.value })
    showToast('回复成功')
    replyContent.value = ''
    currentPost.value.replyCount++
    const res = await api.get(`/post/${currentPost.value.id}/replies`)
    replies.value = res.data
  } catch (e) {
    showToast(e.message || '回复失败')
  }
}
</script>

<style scoped>
.liked-page {
  min-height: 100vh;
  background: #f9fafb;
}

.content {
  padding: 8px 0;
}

.post-card {
  background: white;
  border-bottom: 1px solid #f3f4f6;
  padding: 16px;
}

.post-author {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.author-avatar {
  width: 40px;
  height: 40px;
  background: #e5e7eb;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #9ca3af;
}

.author-info {
  flex: 1;
}

.author-name {
  font-size: 14px;
  font-weight: bold;
  color: #374151;
}

.author-time {
  font-size: 10px;
  color: #9ca3af;
  margin-top: 2px;
}

.post-text {
  font-size: 14px;
  line-height: 1.6;
  color: #4b5563;
  margin-bottom: 12px;
  word-break: break-word;
}

.post-actions {
  display: flex;
  align-items: center;
  gap: 24px;
  color: #9ca3af;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.action-item .van-icon {
  font-size: 18px;
}

.action-item.liked,
.action-item.liked span {
  color: #1f2937;
  font-weight: bold;
}

.bottom-text {
  padding: 32px;
  text-align: center;
  color: #d1d5db;
  font-size: 12px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 32px;
  color: #9ca3af;
}

.empty-state p {
  margin-top: 16px;
  font-size: 14px;
}

.detail-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.detail-header .nickname {
  font-size: 16px;
  font-weight: bold;
  color: #374151;
}

.detail-content {
  font-size: 16px;
  line-height: 1.8;
  color: #333;
  margin-bottom: 16px;
}

.detail-actions {
  display: flex;
  gap: 20px;
  margin-bottom: 16px;
}

.detail-actions span {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #666;
  cursor: pointer;
}

.reply-list {
  flex: 1;
  overflow-y: auto;
  margin-bottom: 12px;
}

.reply-item {
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.reply-nickname {
  color: #e94560;
  font-size: 13px;
  margin-right: 8px;
}

.reply-content {
  color: #333;
  font-size: 14px;
}

.reply-time {
  color: #999;
  font-size: 11px;
  margin-left: 8px;
}

.no-reply {
  text-align: center;
  color: #999;
  padding: 30px 0;
}

.reply-input {
  display: flex;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.reply-input .van-field {
  flex: 1;
  background: #f5f5f5;
  border-radius: 20px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}
</style>
