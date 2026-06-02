<template>
  <div class="treehole-page">
    <!-- 顶部导航栏 -->
    <div class="top-bar">
      <h1 class="top-title">匿名树洞</h1>
    </div>

    <!-- 分类标签 -->
    <div class="tabs">
      <span class="tab" :class="{ active: activeTab === '' }" @click="onTabClick('')">广场</span>
      <span class="tab" :class="{ active: activeTab === '心情' }" @click="onTabClick('心情')">心情</span>
      <span class="tab" :class="{ active: activeTab === '求助' }" @click="onTabClick('求助')">求助</span>
      <span class="tab" :class="{ active: activeTab === '闲聊' }" @click="onTabClick('闲聊')">闲聊</span>
      <span class="tab" :class="{ active: activeTab === '吐槽' }" @click="onTabClick('吐槽')">吐槽</span>
    </div>

    <!-- 帖子列表 -->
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
          <div class="action-item" @click.stop="toggleLikePost(post)">
            <van-icon :name="post.userLiked ? 'good-job' : 'good-job-o'" :class="{ liked: post.userLiked }" />
            <span :class="{ liked: post.userLiked }">{{ post.likeCount }}</span>
          </div>
          <div class="action-item">
            <van-icon name="chat-o" />
            <span>{{ post.replyCount }}</span>
          </div>
          <div class="action-item share">
            <van-icon name="share-o" />
          </div>
        </div>
      </div>
      <div class="bottom-text">—— 已经到底啦 ——</div>
    </div>

    <!-- 空状态 -->
    <div class="empty-state" v-else>
      <van-icon name="comment-o" size="48" color="#d1d5db" />
      <p>暂无动态，快来发布第一条树洞吧</p>
    </div>

    <!-- 悬浮发帖按钮 -->
    <button class="floating-btn" @click="showPostDialog = true">
      <van-icon name="plus" size="28" />
    </button>

    <!-- 发帖弹窗 -->
    <van-dialog v-model:show="showPostDialog" title="发布树洞" show-cancel-button @confirm="submitPost">
      <div class="post-form">
        <van-field v-model="newPost.content" type="textarea" placeholder="说点什么..." maxlength="500" show-word-limit rows="4" />
        <van-cell title="选择标签" :value="newPost.tag || '未选择'" is-link @click="showTagPicker = true" />
      </div>
    </van-dialog>

    <!-- 标签选择 -->
    <van-action-sheet v-model:show="showTagPicker" :actions="tagOptions" @select="onTagSelect" />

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
          <div v-if="replies.length === 0" class="no-reply">暂无回复，来抢沙发吧</div>
        </div>
        <div class="reply-input">
          <van-field v-model="replyContent" placeholder="写下你的回复..." />
          <van-button type="primary" size="small" @click="submitReply">发送</van-button>
        </div>
      </div>
    </van-popup>

    <bottom-nav />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { showToast } from 'vant'
import api from '../services/api'
import { formatTime } from '../utils/time'
import BottomNav from '../components/BottomNav.vue'

const posts = ref([])
const loading = ref(false)
const page = ref(1)
const activeTab = ref('')

const showPostDialog = ref(false)
const showTagPicker = ref(false)
const newPost = ref({ content: '', tag: '' })

const showDetailPopup = ref(false)
const currentPost = ref(null)
const replies = ref([])
const replyContent = ref('')
const isLiked = ref(false)

const tagOptions = [
  { name: '心情', value: '心情' },
  { name: '求助', value: '求助' },
  { name: '闲聊', value: '闲聊' },
  { name: '吐槽', value: '吐槽' }
]

onMounted(() => {
  loadPosts()
})

async function loadPosts() {
  loading.value = true
  try {
    const res = await api.get('/post/list', {
      params: { tag: activeTab.value, page: page.value, size: 10 }
    })
    posts.value = res.data.map(post => ({ ...post, userLiked: false }))
  } catch (e) {
    showToast(e.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function onTabClick(tab) {
  activeTab.value = tab
  page.value = 1
  loadPosts()
}

function onTagSelect(option) {
  newPost.value.tag = option.value
  showTagPicker.value = false
}

async function submitPost() {
  if (!newPost.value.content.trim()) {
    showToast('请输入内容')
    return
  }
  try {
    await api.post('/post', newPost.value)
    showToast('发布成功')
    newPost.value = { content: '', tag: '' }
    page.value = 1
    loadPosts()
  } catch (e) {
    showToast(e.message || '发布失败')
  }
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

async function toggleLikePost(post) {
  try {
    const res = await api.post(`/post/${post.id}/like`)
    post.userLiked = res.data
    if (res.data) {
      post.likeCount++
    } else {
      post.likeCount--
    }
  } catch (e) {
    showToast(e.message || '操作失败')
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
.treehole-page {
  min-height: 100vh;
  background: #f9fafb;
  padding-bottom: 80px;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: white;
  border-bottom: 1px solid #f3f4f6;
}

.top-title {
  font-size: 18px;
  font-weight: bold;
  color: #1f2937;
  margin: 0;
}

.top-icon {
  font-size: 20px;
  color: #6b7280;
}

.tabs {
  display: flex;
  gap: 24px;
  padding: 12px 24px;
  background: white;
  border-bottom: 1px solid #f3f4f6;
  overflow-x: auto;
}

.tabs::-webkit-scrollbar {
  display: none;
}

.tab {
  font-size: 14px;
  color: #9ca3af;
  white-space: nowrap;
  cursor: pointer;
  padding-bottom: 4px;
}

.tab.active {
  font-weight: bold;
  color: #1f2937;
  border-bottom: 2px solid #1f2937;
}

.content {
  padding: 0;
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
  margin-bottom: 16px;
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
  cursor: pointer;
}

.action-item .van-icon {
  font-size: 18px;
}

.action-item.liked,
.action-item.liked span {
  color: #1f2937;
  font-weight: bold;
}

.action-item.share {
  margin-left: auto;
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

.floating-btn {
  position: fixed;
  bottom: 100px;
  right: 20px;
  width: 56px;
  height: 56px;
  border-radius: 28px;
  background: #1f2937;
  border: none;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0,0,0,0.2);
  cursor: pointer;
  z-index: 100;
}

.floating-btn:active {
  transform: scale(0.9);
}

.post-form {
  padding: 16px;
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
