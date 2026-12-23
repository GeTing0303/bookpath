<script setup>
import { defineAsyncComponent, onMounted, ref } from 'vue'
import { adminApi } from '@/api'
import EmptyState from '@/components/EmptyState.vue'
const ChartPanel = defineAsyncComponent(() => import('@/components/ChartPanel.vue'))
const dashboard = ref(null),
  loading = ref(true),
  error = ref(false)
async function load() {
  loading.value = true
  error.value = false
  try {
    dashboard.value = await adminApi.dashboard()
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
<template>
  <div class="section-heading">
    <h2>经营看板</h2>
    <button class="button" :disabled="loading" @click="load">刷新数据</button>
  </div>
  <p class="muted">近 7 天（UTC）。订单量按创建日期统计，销售额与销量按付款日期统计。</p>
  <p v-if="loading" role="status">正在加载数据…</p>
  <EmptyState v-else-if="error" title="看板加载失败" />
  <div v-else-if="dashboard" class="dashboard-grid">
    <ChartPanel
      title="销售额（元）"
      kind="line"
      :names="dashboard.daily.map((x) => x.day.slice(5))"
      :values="dashboard.daily.map((x) => x.sales)"
    /><ChartPanel
      title="订单量（单）"
      kind="bar"
      :names="dashboard.daily.map((x) => x.day.slice(5))"
      :values="dashboard.daily.map((x) => x.orders)"
    /><ChartPanel
      title="商品销量（册）"
      kind="bar"
      :names="dashboard.ranking.map((x) => x.title)"
      :values="dashboard.ranking.map((x) => x.units)"
    />
  </div>
</template>
