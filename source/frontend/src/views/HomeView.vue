<script setup>
import { computed, onMounted, ref } from 'vue'
import { useStore } from 'vuex'
import { goodsApi } from '@/api'
import HeroCarousel from '@/components/HeroCarousel.vue'
import BookCard from '@/components/BookCard.vue'
import EmptyState from '@/components/EmptyState.vue'
const store = useStore()
const sections = computed(() => store.state.goods.categories.filter((c) => c.parentId === null))
const books = ref([]),
  loading = ref(true),
  error = ref(false)
async function load() {
  loading.value = true
  error.value = false
  try {
    await Promise.all([
      store.dispatch('goods/loadCategories'),
      goodsApi.list({ featured: true, size: 4 }).then((result) => {
        books.value = result.items
      }),
    ])
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
<template>
  <HeroCarousel />
  <nav class="shelf-nav" aria-label="按主题找书">
    <RouterLink v-for="c in sections" :key="c.id" :to="{ name: 'goods', query: { category: c.id } }"
      >{{ c.name }} <span aria-hidden="true">↗</span></RouterLink
    >
  </nav>
  <div class="section-heading">
    <h2>本期推荐</h2>
    <RouterLink to="/goods">查看全部图书 →</RouterLink>
  </div>
  <p v-if="loading" class="muted" role="status">正在加载推荐图书…</p>
  <EmptyState v-else-if="error || !books.length" :title="error ? '推荐暂时无法加载' : '暂无推荐图书'"
    ><template #actions
      ><button v-if="error" class="button" @click="load">重试</button></template
    ></EmptyState
  >
  <div v-else class="book-grid"><BookCard v-for="book in books" :key="book.id" :book="book" /></div>
</template>
