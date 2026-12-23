<script setup>
import { computed, watch } from 'vue'
import { useStore } from 'vuex'
import { useRoute, useRouter } from 'vue-router'
import SiteHeader from '@/components/SiteHeader.vue'
import SiteFooter from '@/components/SiteFooter.vue'
const store = useStore()
const route = useRoute()
const router = useRouter()
const staff = computed(() => route.path === '/admin' || route.path.startsWith('/admin/'))
watch(
  () => store.state.user.token,
  (token) => {
    if (token) {
      if (!store.state.user.profile) store.dispatch('user/fetch').catch(() => {})
      store.dispatch('cart/load').catch(() => {})
    }
  },
  { immediate: true },
)
function logout() {
  store.dispatch('user/logout')
  router.replace({ name: 'login' })
}
</script>
<template>
  <div v-if="store.state.pending" class="top-progress" role="status" aria-label="请求处理中" />
  <SiteHeader
    :profile="store.state.user.profile"
    :count="store.getters['cart/count']"
    @logout="logout"
  />
  <main class="frame" :class="{ 'staff-frame': staff }"><RouterView /></main>
  <SiteFooter />
</template>
