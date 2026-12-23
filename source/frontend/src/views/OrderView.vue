<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { orderApi } from '@/api'
import { money, dateTime } from '@/utils/shop'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
const route = useRoute(),
  detail = ref(null),
  loading = ref(true),
  busy = ref(false),
  confirm = ref(false)
let version = 0
async function load(id = route.params.id) {
  const now = ++version
  loading.value = true
  detail.value = null
  try {
    const data = await orderApi.detail(id)
    if (now === version) detail.value = data
  } catch {
  } finally {
    if (now === version) loading.value = false
  }
}
watch(
  () => route.params.id,
  (id) => {
    if (route.name === 'order-detail') load(id)
  },
  { immediate: true },
)
async function move(event) {
  const id = detail.value.order.id
  busy.value = true
  try {
    const data = await orderApi.move(id, event)
    if (Number(route.params.id) === id) detail.value = data
    confirm.value = false
  } catch {
    if (Number(route.params.id) === id) await load(id)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <RouterLink class="crumb" to="/orders">← 我的订单</RouterLink>
  <div class="page-intro"><h1>订单详情</h1></div>
  <p v-if="loading" role="status">正在加载订单…</p>
  <EmptyState v-else-if="!detail" title="订单无法显示"
    ><template #actions><button class="button" @click="load()">重试</button></template></EmptyState
  >
  <template v-else
    ><div class="panel">
      <div class="section-heading">
        <h2>{{ detail.order.orderNo }}</h2>
        <StatusTag :status="detail.order.status" />
      </div>
      <p>下单时间 {{ dateTime(detail.order.createdAt) }}</p>
      <p v-if="detail.order.status === 'PENDING'">付款截止 {{ dateTime(detail.order.expiresAt) }}</p>
      <p>{{ detail.order.recipient }} · {{ detail.order.phone }} · {{ detail.order.address }}</p>
    </div>
    <div class="panel">
      <h2>订单明细</h2>
      <div v-for="line in detail.lines" :key="line.id" class="order-line">
        <div>
          {{ line.title }} <small>{{ line.label }}</small>
        </div>
        <span>× {{ line.quantity }}</span
        ><strong>¥{{ money(line.price * line.quantity) }}</strong>
      </div>
    </div>
    <div class="total-bar">
      <strong>订单金额 ¥{{ money(detail.order.total) }}</strong
      ><template v-if="detail.order.status === 'PENDING'"
        ><button class="button" :disabled="busy" @click="confirm = true">取消订单</button
        ><button class="button primary" :disabled="busy" @click="move('pay')">模拟付款</button></template
      ><button
        v-if="detail.order.status === 'SHIPPED'"
        class="button primary"
        :disabled="busy"
        @click="move('complete')"
      >
        确认收货
      </button>
    </div></template
  >
  <ConfirmDialog
    v-model="confirm"
    title="取消订单"
    message="取消后将释放该订单占用的库存。"
    :busy="busy"
    @confirm="move('cancel')"
  />
</template>
