<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { goodsApi } from '@/api'
import BookCard from '@/components/BookCard.vue'
import PagerBar from '@/components/PagerBar.vue'
import EmptyState from '@/components/EmptyState.vue'
const route = useRoute(),
  router = useRouter(),
  store = useStore()
const categories = computed(() => store.state.goods.categories)
const q = ref(''),
  category = ref(''),
  total = ref(0),
  loading = ref(true),
  error = ref(false),
  books = ref([])
const size = 4
const page = computed(() => Math.min(100000, Math.max(1, Math.floor(Number(route.query.page) || 1))))
let generation = 0
async function load() {
  const id = ++generation
  q.value = typeof route.query.q === 'string' ? route.query.q : ''
  category.value = /^\d{1,8}$/.test(route.query.category || '') ? String(route.query.category) : ''
  loading.value = true
  error.value = false
  try {
    const result = await goodsApi.list({
      q: q.value || undefined,
      category: category.value || undefined,
      page: page.value,
      size,
    })
    if (id !== generation) return
    total.value = result.total
    books.value = result.items
    const last = Math.max(1, Math.ceil(total.value / size))
    if (page.value > last) router.replace({ query: { ...route.query, page: last } })
  } catch {
    if (id === generation) error.value = true
  } finally {
    if (id === generation) loading.value = false
  }
}
function search(next = 1) {
  router.push({
    name: 'goods',
    query: {
      q: q.value.trim() || undefined,
      category: category.value || undefined,
      page: next === 1 ? undefined : next,
    },
  })
}
onMounted(() => store.dispatch('goods/loadCategories').catch(() => {}))
watch(
  () => route.fullPath,
  () => {
    if (route.name === 'goods') load()
  },
  { immediate: true },
)
</script>
<template>
  <div class="page-intro">
    <h1>全部图书</h1>
    <p>按主题找书，或搜索书名、作者和出版社。</p>
  </div>
  <form class="filter-bar" @submit.prevent="search()">
    <label>关键词 <input v-model="q" placeholder="书名、作者或出版社" maxlength="100" /></label
    ><label
      >分类
      <select v-model="category" @change="search()">
        <option value="">全部分类</option>
        <option v-for="c in categories" :key="c.id" :value="String(c.id)">
          {{ c.parentId ? '\u3000' : '' }}{{ c.name }}
        </option>
      </select></label
    ><button class="button primary" type="submit">搜索</button>
  </form>
  <p v-if="loading" role="status" class="muted">正在查询图书…</p>
  <EmptyState v-else-if="error || !books.length" :title="error ? '查询失败' : '没有符合条件的图书'"
    ><template #actions
      ><button v-if="error" class="button" @click="load">重试</button
      ><RouterLink v-else to="/goods">清除筛选</RouterLink></template
    ></EmptyState
  >
  <template v-else
    ><p class="muted">共 {{ total }} 本</p>
    <div class="book-grid"><BookCard v-for="book in books" :key="book.id" :book="book" /></div>
    <PagerBar :page="page" :size="size" :total="total" @change="search"
  /></template>
</template>
