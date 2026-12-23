<script setup>
import { computed, onMounted, ref } from 'vue'
import { useStore } from 'vuex'
import { adminApi } from '@/api'
import { labels, dateTime, money } from '@/utils/shop'
import StatusTag from '@/components/StatusTag.vue'
import PagerBar from '@/components/PagerBar.vue'
import EmptyState from '@/components/EmptyState.vue'
const store = useStore(),
  canShip = computed(() => store.getters['user/role'] === 'ADMIN')
const rows = ref([]),
  loading = ref(true),
  failed = ref(false),
  busy = ref(false),
  page = ref(1),
  total = ref(0),
  status = ref(''),
  detail = ref(null),
  open = ref(false)
const size = 8
let version = 0
async function load(next = 1) {
  const current = ++version
  loading.value = true
  failed.value = false
  try {
    const data = await adminApi.orders({ page: next, size, status: status.value || undefined })
    if (current === version) {
      page.value = next
      rows.value = data.items
      total.value = data.total
    }
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) loading.value = false
  }
}
async function inspect(row) {
  busy.value = true
  try {
    detail.value = await adminApi.order(row.id)
    open.value = true
  } catch {
  } finally {
    busy.value = false
  }
}
async function ship() {
  busy.value = true
  try {
    const data = await adminApi.ship(detail.value.order.id)
    detail.value = data
    await load(page.value)
  } catch {
  } finally {
    busy.value = false
  }
}
onMounted(() => load())
</script>
<template>
  <div class="section-heading"><h2>订单管理</h2></div>
  <label class="inline-filter"
    >订单状态
    <select v-model="status" @change="load()">
      <option value="">全部状态</option>
      <option v-for="(text, code) of labels" :key="code" :value="code">{{ text }}</option>
    </select></label
  >
  <p v-if="loading" role="status">正在加载订单…</p>
  <EmptyState v-else-if="failed" title="订单加载失败" /><template v-else
    ><el-table :data="rows" empty-text="当前没有订单" stripe
      ><el-table-column prop="orderNo" label="订单号" min-width="220" /><el-table-column
        prop="recipient"
        label="收件人"
        width="100"
      /><el-table-column label="金额" width="95"
        ><template #default="{ row }">¥{{ money(row.total) }}</template></el-table-column
      ><el-table-column label="状态" width="100"
        ><template #default="{ row }"><StatusTag :status="row.status" /></template></el-table-column
      ><el-table-column label="操作" width="100"
        ><template #default="{ row }"
          ><el-button link type="primary" :disabled="busy" @click="inspect(row)"
            >详情</el-button
          ></template
        ></el-table-column
      ></el-table
    ><PagerBar :page="page" :size="size" :total="total" @change="load"
  /></template>
  <el-dialog v-model="open" title="订单详情" width="min(94vw, 660px)"
    ><template v-if="detail"
      ><p>{{ detail.order.orderNo }}</p>
      <p>{{ detail.order.recipient }} · {{ detail.order.phone }} · {{ detail.order.address }}</p>
      <p>{{ dateTime(detail.order.createdAt) }} <StatusTag :status="detail.order.status" /></p>
      <div v-for="line in detail.lines" :key="line.id" class="order-line">
        <span>{{ line.title }} · {{ line.label }}</span
        ><span>× {{ line.quantity }}</span
        ><strong>¥{{ money(line.price * line.quantity) }}</strong>
      </div></template
    ><template #footer
      ><el-button @click="open = false">关闭</el-button
      ><el-button
        v-if="canShip && detail?.order.status === 'PAID'"
        type="primary"
        :loading="busy"
        @click="ship"
        >确认发货</el-button
      ></template
    ></el-dialog
  >
</template>
