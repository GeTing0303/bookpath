<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { goodsApi } from '@/api'
import EmptyState from '@/components/EmptyState.vue'
import { money } from '@/utils/shop'
const route = useRoute(),
  router = useRouter(),
  store = useStore()
const detail = ref(null),
  selected = ref(null),
  qty = ref(1),
  loading = ref(true),
  busy = ref(false)
const sku = computed(() => detail.value?.variants.find((row) => row.id === selected.value))
let generation = 0
async function load(id) {
  const version = ++generation
  detail.value = null
  selected.value = null
  qty.value = 1
  loading.value = true
  try {
    const result = await goodsApi.detail(id)
    if (version === generation) {
      detail.value = result
      selected.value = result.variants.find((row) => row.stock > 0)?.id || result.variants[0]?.id
    }
  } catch {
    if (version === generation) detail.value = null
  } finally {
    if (version === generation) loading.value = false
  }
}
watch(
  () => route.params.id,
  (id) => {
    if (route.name === 'goods-detail') load(id)
  },
  { immediate: true },
)
watch(selected, () => {
  qty.value = 1
})
async function add() {
  if (!store.state.user.token) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  busy.value = true
  try {
    await store.dispatch('cart/add', { skuId: sku.value.id, quantity: qty.value })
    ElMessage.success('已加入购物车')
  } catch {
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <RouterLink class="crumb" to="/goods">← 全部图书</RouterLink>
  <p v-if="loading" role="status">正在加载图书…</p>
  <EmptyState v-else-if="!detail" title="图书无法显示" message="可能已下架，或服务暂不可用。"
    ><template #actions
      ><button class="button" @click="load(route.params.id)">重新加载</button></template
    ></EmptyState
  >
  <article v-else class="detail-grid">
    <div class="detail-image"><img :src="detail.book.cover" :alt="`${detail.book.title}封面`" /></div>
    <div class="detail-copy">
      <p class="muted">{{ detail.book.author }} · {{ detail.book.publisher }}</p>
      <h1>{{ detail.book.title }}</h1>
      <p class="summary">{{ detail.book.summary }}</p>
      <div class="price-line">
        <strong v-if="sku">¥{{ money(sku.price) }}</strong
        ><span v-if="sku">可售 {{ sku.stock }} 册</span>
      </div>
      <fieldset>
        <legend>版本与装帧</legend>
        <label v-for="spec in detail.variants" :key="spec.id" class="sku-option"
          ><input v-model="selected" type="radio" name="variant" :value="spec.id" />{{
            spec.label
          }}</label
        >
      </fieldset>
      <label class="quantity"
        >数量 <input v-model.number="qty" type="number" min="1" :max="Math.min(99, sku?.stock || 1)"
      /></label>
      <button
        class="button primary"
        :disabled="
          busy || !sku?.stock || !Number.isInteger(qty) || qty < 1 || qty > Math.min(99, sku.stock)
        "
        @click="add"
      >
        {{ sku?.stock ? '加入购物车' : '暂无库存' }}
      </button>
    </div>
  </article>
</template>
