<script setup>
import { computed, onMounted, ref } from 'vue'
import { useStore } from 'vuex'
import { money, usable } from '@/utils/shop'
import EmptyState from '@/components/EmptyState.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
const store = useStore(),
  loading = ref(true),
  busy = ref(false),
  error = ref(false),
  confirm = ref(false),
  target = ref(null)
const items = computed(() => store.state.cart.items)
const selected = computed(() => store.getters['cart/selected'])
async function load() {
  loading.value = true
  error.value = false
  try {
    await store.dispatch('cart/load')
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}
async function update(action, data) {
  busy.value = true
  try {
    await store.dispatch(`cart/${action}`, data)
    return true
  } catch {
    return false
  } finally {
    busy.value = false
  }
}
function askRemove(item) {
  target.value = item
  confirm.value = true
}
async function remove() {
  if (await update('remove', target.value.id)) confirm.value = false
}
onMounted(load)
</script>
<template>
  <div class="page-intro">
    <h1>购物车</h1>
    <p>勾选本次要结算的图书与规格。</p>
  </div>
  <p v-if="loading" role="status">正在加载购物车…</p>
  <EmptyState v-else-if="error || !items.length" :title="error ? '购物车加载失败' : '你的购物车还是空的'"
    ><template #actions
      ><button v-if="error" class="button" @click="load">重试</button
      ><RouterLink v-else class="button primary" to="/goods">选一本书</RouterLink></template
    ></EmptyState
  >
  <template v-else
    ><div class="panel cart-lines">
      <label class="select-all"
        ><input
          type="checkbox"
          :checked="store.getters['cart/all']"
          :disabled="busy || !store.getters['cart/available'].length"
          @change="update('select', $event.target.checked)"
        />
        全选可结算商品</label
      >
      <article v-for="line in items" :key="line.id" class="cart-row">
        <input
          type="checkbox"
          :aria-label="`选择 ${line.title}`"
          :checked="line.selected && usable(line)"
          :disabled="busy || !usable(line)"
          @change="update('edit', { id: line.id, selected: $event.target.checked })"
        /><img :src="line.cover" alt="" />
        <div>
          <RouterLink :to="{ name: 'goods-detail', params: { id: line.bookId } }">{{
            line.title
          }}</RouterLink>
          <p class="muted">{{ line.label }} · {{ line.available ? `库存 ${line.stock}` : '已下架' }}</p>
        </div>
        <strong>¥{{ money(line.price) }}</strong>
        <div class="stepper" :aria-label="`${line.title} 数量`">
          <button
            type="button"
            :disabled="busy || !line.available || line.quantity <= 1"
            @click="update('edit', { id: line.id, quantity: Math.min(line.quantity - 1, line.stock) })"
          >
            −</button
          ><span>{{ line.quantity }}</span
          ><button
            type="button"
            :disabled="busy || !line.available || line.quantity >= Math.min(line.stock, 99)"
            @click="update('edit', { id: line.id, quantity: line.quantity + 1 })"
          >
            ＋
          </button>
        </div>
        <button type="button" class="text-button" :disabled="busy" @click="askRemove(line)">删除</button>
      </article>
    </div>
    <div class="total-bar">
      <span>已选 {{ selected.length }} 种</span
      ><strong>合计 ¥{{ money(store.getters['cart/total']) }}</strong
      ><RouterLink v-if="selected.length && !busy" to="/checkout" class="button primary"
        >去结算</RouterLink
      ><button v-else class="button" disabled>去结算</button>
    </div></template
  >
  <ConfirmDialog
    v-model="confirm"
    title="删除购物车商品"
    :message="`移除《${target?.title || ''}》？`"
    :busy="busy"
    @confirm="remove"
  />
</template>
