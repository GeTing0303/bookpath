<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { authApi } from '@/api'
import EmptyState from '@/components/EmptyState.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
const route = useRoute(),
  rows = ref([]),
  dialog = ref(false),
  confirm = ref(false),
  busy = ref(false),
  loading = ref(true),
  failed = ref(false),
  editing = ref(null),
  target = ref(null)
const form = reactive({ recipient: '', phone: '', detail: '', isDefault: false })
async function load() {
  loading.value = true
  failed.value = false
  try {
    rows.value = await authApi.addresses()
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
function edit(a) {
  editing.value = a?.id
  Object.assign(form, {
    recipient: a?.recipient || '',
    phone: a?.phone || '',
    detail: a?.detail || '',
    isDefault: a?.isDefault || false,
  })
  dialog.value = true
}
async function change(request, close) {
  busy.value = true
  try {
    rows.value = await request()
    if (close) close.value = false
  } catch {
  } finally {
    busy.value = false
  }
}
function save() {
  const data = { ...form }
  return change(() => (editing.value ? authApi.update(editing.value, data) : authApi.add(data)), dialog)
}
function askRemove(item) {
  target.value = item
  confirm.value = true
}
function remove() {
  return change(() => authApi.remove(target.value.id), confirm)
}
onMounted(load)
</script>
<template>
  <section class="panel">
    <div class="section-heading">
      <h2>收货地址</h2>
      <button class="button primary" @click="edit()">新增地址</button>
    </div>
    <RouterLink v-if="route.query.returnTo === 'checkout'" to="/checkout">返回确认订单 →</RouterLink>
    <p v-if="loading" role="status">正在加载地址…</p>
    <EmptyState v-else-if="failed || !rows.length" :title="failed ? '地址加载失败' : '暂无地址'"
      ><template #actions
        ><button v-if="failed" class="button" @click="load">重试</button></template
      ></EmptyState
    >
    <div v-for="a in rows" :key="a.id" class="address-row">
      <div>
        <strong>{{ a.recipient }}</strong> {{ a.phone }}
        <span v-if="a.isDefault" class="status-tag">默认</span>
        <p>{{ a.detail }}</p>
      </div>
      <div class="actions">
        <button type="button" class="text-button" :disabled="busy" @click="edit(a)">编辑</button
        ><button
          v-if="!a.isDefault"
          type="button"
          class="text-button"
          :disabled="busy"
          @click="change(() => authApi.primary(a.id))"
        >
          设为默认</button
        ><button type="button" class="text-button" :disabled="busy" @click="askRemove(a)">删除</button>
      </div>
    </div>
  </section>
  <el-dialog v-model="dialog" :title="editing ? '编辑地址' : '新增地址'" width="min(90vw, 470px)"
    ><form class="form-stack" @submit.prevent="save">
      <label>收件人<input v-model.trim="form.recipient" required maxlength="40" /></label
      ><label
        >手机号<input
          v-model.trim="form.phone"
          inputmode="numeric"
          pattern="1[3-9][0-9]{9}"
          maxlength="11"
          required /></label
      ><label>详细地址<input v-model.trim="form.detail" required maxlength="180" /></label
      ><label class="check-label"><input v-model="form.isDefault" type="checkbox" /> 设为默认地址</label
      ><button class="button primary" type="submit" :disabled="busy">保存地址</button>
    </form></el-dialog
  >
  <ConfirmDialog
    v-model="confirm"
    title="删除地址"
    :message="`删除 ${target?.recipient || ''} 的地址？`"
    :busy="busy"
    @confirm="remove"
  />
</template>
