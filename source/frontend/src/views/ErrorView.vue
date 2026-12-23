<script setup>
import { useRoute } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
const route = useRoute()
</script>
<template>
  <EmptyState
    :title="route.name === 'forbidden' ? '403 · 访问受限' : '404 · 页面未找到'"
    :message="route.name === 'forbidden' ? '当前登录角色没有该页面权限。' : '请检查链接或返回书径首页。'"
    ><template #actions
      ><RouterLink class="button primary" to="/home">返回首页</RouterLink></template
    ></EmptyState
  >
</template>
