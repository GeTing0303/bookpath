<script setup>
import { computed, onMounted, ref } from 'vue'
import { useStore } from 'vuex'
import { useRouter } from 'vue-router'
import { authApi } from '@/api'
import { money } from '@/utils/shop'
import EmptyState from '@/components/EmptyState.vue'
const store = useStore(),
  router = useRouter(),
  addresses = ref([]),
  chosen = ref(null),
  loading = ref(true),
  failed = ref(false),
  busy = ref(false)
const selected = computed(() => store.getters['cart/selected'])
async function load() {
  loading.value = true
  failed.value = false
  try {
    addresses.value = await authApi.addresses()
    chosen.value = (addresses.value.find((a) => a.isDefault) || addresses.value[0])?.id
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
async function place() {
  busy.value = true
  try {
    const order = await store.dispatch('order/place', chosen.value)
    await router.replace({ name: 'order-detail', params: { id: order.order.id } })
  } catch {
    await store.dispatch('cart/load').catch(() => {})
  } finally {
    busy.value = false
  }
}
onMounted(load)
</script>
<template>
  <RouterLink to="/cart" class="crumb">← 返回购物车</RouterLink>
  <div class="page-intro">
    <h1>确认订单</h1>
    <p>核对地址和书目。提交后保留库存，支付为课程模拟流程。</p>
  </div>
  <section class="panel">
    <h2>收货地址</h2>
    <p v-if="loading" role="status">正在加载地址…</p>
    <EmptyState
      v-else-if="failed || !addresses.length"
      :title="failed ? '地址加载失败' : '先添加一个收货地址'"
      ><template #actions
        ><button v-if="failed" class="button" @click="load">重试</button
        ><RouterLink v-else class="button" :to="{ name: 'addresses', query: { returnTo: 'checkout' } }"
          >管理地址</RouterLink
        ></template
      ></EmptyState
    >
    <label v-for="a in addresses" :key="a.id" class="address-option"
      ><input v-model="chosen" type="radio" name="address" :value="a.id" />
      <strong>{{ a.recipient }}</strong> {{ a.phone }} · {{ a.detail }}
      <small v-if="a.isDefault">默认</small></label
    >
  </section>
  <section class="panel">
    <h2>商品清单</h2>
    <p v-if="!selected.length">当前没有可结算的商品，请返回购物车调整。</p>
    <div v-for="line in selected" :key="line.id" class="order-line">
      <div>
        {{ line.title }} <small>{{ line.label }}</small>
      </div>
      <span>× {{ line.quantity }}</span
      ><strong>¥{{ money(line.price * line.quantity) }}</strong>
    </div>
  </section>
  <div class="total-bar">
    <span>结算价格以提交时服务器核算为准</span
    ><strong>应付 ¥{{ money(store.getters['cart/total']) }}</strong
    ><button class="button primary" :disabled="!chosen || busy || !selected.length" @click="place">
      提交订单
    </button>
  </div>
</template>
