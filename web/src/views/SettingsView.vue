<template>
  <div class="settings-page">
    <nav-bar title="个人设置" show-back />

    <!-- VIP状态卡片 -->
    <div class="vip-card" @click="goVip">
      <div class="vip-left">
        <van-icon name="vip-card" size="28" color="#f0c040" />
        <div class="vip-info">
          <span class="vip-title" v-if="isVip">VIP会员</span>
          <span class="vip-title" v-else>开通VIP</span>
          <span class="vip-desc" v-if="isVip">剩余{{ vipDaysRemaining }}天</span>
          <span class="vip-desc" v-else>解锁精准匹配功能</span>
        </div>
      </div>
      <div class="vip-right">
        <van-tag v-if="isVip" type="warning">已开通</van-tag>
        <van-tag v-else plain>未开通</van-tag>
        <van-icon name="arrow" color="#999" />
      </div>
    </div>

    <van-cell-group inset title="基本信息">
      <van-field v-model="form.nickname" label="昵称" placeholder="请输入昵称" />
      <van-field v-model="form.signature" label="个性签名" placeholder="请输入个性签名" type="textarea" rows="2" />
    </van-cell-group>

    <van-cell-group inset title="匹配偏好">
      <van-cell title="期望性别" :value="expectGenderText" :is-link="isVip" @click="isVip && (showGenderPicker = true)">
        <template #right-icon v-if="!isVip"><van-tag type="warning">VIP</van-tag></template>
      </van-cell>
      <van-cell title="期望年龄段" :value="expectAgeGroupText" :is-link="isVip" @click="isVip && (showAgeGroupPicker = true)">
        <template #right-icon v-if="!isVip"><van-tag type="warning">VIP</van-tag></template>
      </van-cell>
      <van-field v-model="form.expectCity" label="期望城市" placeholder="留空表示不限城市" :disabled="!isVip">
        <template #right-icon v-if="!isVip"><van-tag type="warning">VIP</van-tag></template>
      </van-field>
    </van-cell-group>

    <van-cell-group inset title="兴趣标签（最多选3个）">
      <div class="tags-container">
        <van-tag 
          v-for="tag in allTags" 
          :key="tag.id"
          :type="selectedTags.includes(tag.name) ? 'primary' : 'default'"
          size="medium"
          class="tag-item"
          @click="toggleTag(tag.name)"
        >
          {{ tag.name }}
        </van-tag>
      </div>
    </van-cell-group>

    <van-cell-group inset title="账号">
      <van-cell title="退出登录" is-link @click="logout" />
    </van-cell-group>

    <div class="btn-group">
      <van-button type="primary" block round @click="saveProfile" :loading="saving">保存</van-button>
    </div>

    <van-popup v-model:show="showGenderPicker" position="bottom">
      <van-picker
        :columns="genderColumns"
        @confirm="onGenderConfirm"
        @cancel="showGenderPicker = false"
      />
    </van-popup>

    <van-popup v-model:show="showAgeGroupPicker" position="bottom">
      <van-picker
        :columns="ageGroupColumns"
        @confirm="onAgeGroupConfirm"
        @cancel="showAgeGroupPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '../stores/user'
import { disconnectWebSocket } from '../services/websocket'
import api from '../services/api'
import NavBar from '../components/NavBar.vue'

const router = useRouter()
const userStore = useUserStore()
const { isVip } = userStore
const vipDaysRemaining = computed(() => userStore.vipDaysRemaining)

const saving = ref(false)
const showGenderPicker = ref(false)
const showAgeGroupPicker = ref(false)
const allTags = ref([])
const selectedTags = ref([])

const form = ref({
  nickname: '',
  signature: '',
  expectGender: 2,
  expectAgeGroup: -1,
  expectCity: '',
  tags: ''
})

const expectGenderText = computed(() => {
  const map = { 0: '女', 1: '男', 2: '不限' }
  return map[form.value.expectGender] || '不限'
})

const expectAgeGroupText = computed(() => {
  if (form.value.expectAgeGroup < 0) return '不限'
  const texts = ['00后', '95后', '90后', '85后', '80后及更早']
  return texts[form.value.expectAgeGroup] || '不限'
})

const genderColumns = [
  { text: '男', value: 1 },
  { text: '女', value: 0 },
  { text: '不限', value: 2 }
]

const ageGroupColumns = [
  { text: '不限', value: -1 },
  { text: '00后 (2000-2009)', value: 0 },
  { text: '95后 (1995-1999)', value: 1 },
  { text: '90后 (1990-1994)', value: 2 },
  { text: '85后 (1985-1989)', value: 3 },
  { text: '80后及更早', value: 4 }
]

onMounted(async () => {
  // 加载标签列表
  try {
    const res = await api.get('/user/tags')
    allTags.value = res.data
  } catch (e) {
    console.error('获取标签失败', e)
  }

  // 加载用户信息
  if (userStore.user) {
    form.value = {
      nickname: userStore.user.nickname,
      signature: userStore.user.signature || '',
      expectGender: userStore.user.expectGender ?? 2,
      expectAgeGroup: userStore.user.expectAgeGroup ?? -1,
      expectCity: userStore.user.expectCity || '',
      tags: userStore.user.tags || ''
    }
    // 解析已选标签
    if (userStore.user.tags) {
      selectedTags.value = userStore.user.tags.split(',').filter(t => t)
    }
  }
})

function toggleTag(tagName) {
  const index = selectedTags.value.indexOf(tagName)
  if (index > -1) {
    selectedTags.value.splice(index, 1)
  } else {
    if (selectedTags.value.length >= 3) {
      showToast('最多选择3个标签')
      return
    }
    selectedTags.value.push(tagName)
  }
  form.value.tags = selectedTags.value.join(',')
}

async function saveProfile() {
  saving.value = true
  try {
    await userStore.updateProfile(form.value)
    showToast('保存成功')
  } catch (e) {
    showToast(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function onGenderConfirm({ selectedOptions }) {
  form.value.expectGender = selectedOptions[0].value
  showGenderPicker.value = false
}

function onAgeGroupConfirm({ selectedOptions }) {
  form.value.expectAgeGroup = selectedOptions[0].value
  showAgeGroupPicker.value = false
}

function goVip() {
  router.push('/vip')
}

function logout() {
  disconnectWebSocket()
  userStore.clearAuth()
  router.push('/login')
  showToast('已退出登录')
}
</script>

<style scoped>
.settings-page {
  min-height: 100vh;
  background: #f9fafb;
}

.vip-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 16px;
  padding: 16px;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
  border-radius: 12px;
  cursor: pointer;
}

.vip-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.vip-info {
  display: flex;
  flex-direction: column;
  color: #fff;
}

.vip-title {
  font-size: 16px;
  font-weight: bold;
}

.vip-desc {
  font-size: 12px;
  color: rgba(255,255,255,0.7);
  margin-top: 4px;
}

.vip-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.btn-group {
  padding: 20px 16px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}

.tags-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 12px 16px;
}

.tag-item {
  cursor: pointer;
}

:deep(.van-tag--primary) {
  background: #1f2937;
  border-color: #1f2937;
}
</style>
