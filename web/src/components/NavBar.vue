<template>
  <van-nav-bar
    :title="title"
    :left-arrow="showBack"
    @click-left="onClickLeft"
    fixed
    placeholder
  />
</template>

<script setup>
import { useRouter } from 'vue-router'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  showBack: {
    type: Boolean,
    default: false
  }
})

const router = useRouter()

function onClickLeft() {
  router.back()
}
</script>
