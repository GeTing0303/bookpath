<script setup>
import { onMounted, ref } from 'vue'
import { orderApi } from '@/api'
import { labels, money, dateTime } from '@/utils/shop'
import EmptyState from '@/components/EmptyState.vue'
import PagerBar from '@/components/PagerBar.vue'
import StatusTag from '@/components/StatusTag.vue'
const status = ref(''),
  rows = ref([]),
  total = ref(0),
  page = ref(1),
  loading = ref(true),
  error = ref(false)
const size = 8
let sequence = 0
async function load(next = 1) {
  const key = ++sequence
  page.value = next
  loading.value = true
  error.value = false
  try {
    const result = await orderApi.list({ status: status.value || undefined, page: next, size })
    if (key === sequence) {
      rows.value = result.items
      total.value = result.total
    }
  } catch {
    if (key === sequence) error.value = true
  } finally {
    if (key === sequence) loading.value = false
  }
}
onMounted(() => load())
</script>
<template>
  <div class="page-intro">
    <h1>我的订单</h1>
    <p>查看订单进度和每笔交易的商品明细。</p>
  </div>
  <label class="inline-filter"
    >订单状态
    <select v-model="status" @change="load()">
      <option value="">全部状态</option>
      <option v-for="(text, code) in labels" :key="code" :value="code">{{ text }}</option>
    </select></label
  >
  <p v-if="loading" role="status">正在加载订单…</p>
  <EmptyState v-else-if="error || !rows.length" :title="error ? '订单加载失败' : '没有匹配的订单'"
    ><template #actions
      ><button v-if="error" class="button" @click="load(page)">重试</button
      ><RouterLink v-else to="/goods">继续浏览</RouterLink></template
    ></EmptyState
  >
  <template v-else
    ><article v-for="o in rows" :key="o.id" class="panel order-overview">
      <div>
        <strong>{{ o.orderNo }}</strong>
        <p class="muted">{{ dateTime(o.createdAt) }}</p>
      </div>
      <StatusTag :status="o.status" /><strong>¥{{ money(o.total) }}</strong
      ><RouterLink class="button" :to="{ name: 'order-detail', params: { id: o.id } }"
        >查看详情</RouterLink
      >
    </article>
    <PagerBar :page="page" :size="size" :total="total" @change="load"
  /></template>
</template>
