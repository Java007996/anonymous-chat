<template>
  <div class="feedback-page">
    <van-nav-bar title="反馈与帮助" left-arrow @click-left="goBack" fixed placeholder />

    <div class="content">
      <!-- 常见问题 -->
      <div class="section">
        <h2 class="section-title">常见问题</h2>
        <van-collapse v-model="activeNames">
          <van-collapse-item title="如何开始匹配？" name="1">
            <p>在首页点击"开始匹配"按钮，系统会自动为你寻找合适的聊天对象。</p>
          </van-collapse-item>
          <van-collapse-item title="暗号匹配是什么？" name="2">
            <p>暗号匹配是一种精准匹配方式，你和朋友输入相同的暗号即可快速配对聊天。</p>
          </van-collapse-item>
          <van-collapse-item title="VIP有什么特权？" name="3">
            <p>VIP用户可以设置期望性别、年龄段、城市等匹配条件，享受更精准的匹配体验。</p>
          </van-collapse-item>
          <van-collapse-item title="如何发布树洞动态？" name="4">
            <p>在树洞页面点击右下角的"+"按钮，输入内容并选择标签即可发布。</p>
          </van-collapse-item>
          <van-collapse-item title="如何举报不良用户？" name="5">
            <p>在聊天页面点击右上角"举报"按钮，填写举报原因即可提交。</p>
          </van-collapse-item>
        </van-collapse>
      </div>

      <!-- 意见反馈 -->
      <div class="section">
        <h2 class="section-title">意见反馈</h2>
        <div class="feedback-form">
          <van-field
            v-model="feedbackContent"
            rows="4"
            autosize
            type="textarea"
            maxlength="500"
            placeholder="请描述您遇到的问题或建议..."
            show-word-limit
          />
          <van-field
            v-model="feedbackContact"
            placeholder="联系方式（选填）"
          />
          <van-button type="primary" block round @click="submitFeedback" :loading="submitting">
            提交反馈
          </van-button>
        </div>
      </div>

      <!-- 联系我们 -->
      <div class="section">
        <h2 class="section-title">联系我们</h2>
        <div class="contact-info">
          <div class="contact-item">
            <van-icon name="envelop-o" />
            <span>邮箱：support@opencod.com</span>
          </div>
          <div class="contact-item">
            <van-icon name="service-o" />
            <span>客服：工作日 9:00-18:00</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'

const router = useRouter()
const activeNames = ref([])
const feedbackContent = ref('')
const feedbackContact = ref('')
const submitting = ref(false)

function goBack() {
  router.back()
}

async function submitFeedback() {
  if (!feedbackContent.value.trim()) {
    showToast('请输入反馈内容')
    return
  }
  submitting.value = true
  try {
    // TODO: 调用后端接口
    await new Promise(resolve => setTimeout(resolve, 500))
    showToast('反馈已提交，感谢您的建议！')
    feedbackContent.value = ''
    feedbackContact.value = ''
  } catch (e) {
    showToast('提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.feedback-page {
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

.feedback-form {
  background: white;
  border-radius: 12px;
  padding: 16px;
}

.feedback-form .van-button {
  margin-top: 16px;
}

:deep(.van-button--primary) {
  background: #1f2937;
  border-color: #1f2937;
}

.contact-info {
  background: white;
  border-radius: 12px;
  padding: 16px;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f3f4f6;
  color: #374151;
  font-size: 14px;
}

.contact-item:last-child {
  border-bottom: none;
}

.contact-item .van-icon {
  font-size: 20px;
  color: #6b7280;
}
</style>
