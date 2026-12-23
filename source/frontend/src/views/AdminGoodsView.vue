<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import PagerBar from '@/components/PagerBar.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import EmptyState from '@/components/EmptyState.vue'
import { money } from '@/utils/shop'
const store = useStore(),
  canEdit = computed(() => store.getters['user/role'] === 'ADMIN')
const categories = computed(() => store.state.goods.categories)
const rows = ref([]),
  page = ref(1),
  total = ref(0),
  q = ref(''),
  applied = ref(''),
  loading = ref(true),
  failed = ref(false),
  busy = ref(false),
  uploading = ref(false),
  dialog = ref(false),
  confirm = ref(false),
  target = ref(null),
  editing = ref(null)
const size = 5
const variant = () => ({ label: '', price: 39, stock: 0, active: true })
const form = reactive({})
const rules = {
  title: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类' }],
  author: [{ required: true, message: '请输入作者' }],
  publisher: [{ required: true, message: '请输入出版社' }],
  summary: [{ required: true, message: '请输入简介' }],
}
const formRef = ref(null)
let version = 0
async function load(next = 1) {
  const current = ++version
  loading.value = true
  failed.value = false
  try {
    const result = await adminApi.goods({ q: applied.value || undefined, page: next, size })
    if (current !== version) return
    if (!result.items.length && next > 1) {
      await load(next - 1)
      return
    }
    rows.value = result.items
    total.value = result.total
    page.value = next
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) loading.value = false
  }
}
function search() {
  applied.value = q.value.trim()
  load()
}
async function open(row) {
  busy.value = true
  try {
    editing.value = row?.id || null
    const data = row ? await adminApi.book(row.id) : null
    const book = data?.book
    Object.assign(form, {
      title: book?.title || '',
      author: book?.author || '',
      publisher: book?.publisher || '',
      summary: book?.summary || '',
      categoryId: book?.categoryId || null,
      cover: book?.cover || '/covers/web.png',
      active: book?.active ?? true,
      featured: book?.featured ?? false,
      variants: data?.variants.map((s) => ({
        id: s.id,
        label: s.label,
        price: Number(s.price),
        stock: s.stock,
        active: s.active,
      })) || [variant()],
    })
    dialog.value = true
  } catch {
  } finally {
    busy.value = false
  }
}
async function save() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  busy.value = true
  try {
    await adminApi.save(editing.value, { ...form, variants: form.variants.map((row) => ({ ...row })) })
    dialog.value = false
    ElMessage.success('商品已保存')
    await load(page.value)
  } catch {
  } finally {
    busy.value = false
  }
}
async function change(row) {
  busy.value = true
  try {
    await adminApi.availability(row.id, !row.active)
    await load(page.value)
  } catch {
  } finally {
    busy.value = false
  }
}
function askRemove(item) {
  target.value = item
  confirm.value = true
}
async function remove() {
  busy.value = true
  try {
    await adminApi.remove(target.value.id)
    confirm.value = false
    await load(page.value)
  } catch {
  } finally {
    busy.value = false
  }
}
async function upload({ file, onSuccess, onError }) {
  if (!['image/png', 'image/jpeg'].includes(file.type) || file.size > 2 * 1024 * 1024) {
    const e = new Error('请选择 2 MB 以内的 PNG 或 JPEG')
    ElMessage.error(e.message)
    onError(e)
    return
  }
  uploading.value = true
  try {
    const result = await adminApi.upload(file)
    form.cover = result.url
    onSuccess(result)
  } catch (e) {
    onError(e)
  } finally {
    uploading.value = false
  }
}
onMounted(() => {
  store.dispatch('goods/loadCategories').catch(() => {})
  load()
})
</script>
<template>
  <div class="section-heading">
    <h2>商品管理</h2>
    <el-button v-if="canEdit" type="primary" :disabled="busy" @click="open()">新增商品</el-button>
  </div>
  <form class="filter-bar" @submit.prevent="search">
    <label>关键词<input v-model="q" placeholder="书名、作者或出版社" maxlength="100" /></label
    ><button class="button" type="submit">查询</button>
  </form>
  <p v-if="loading" role="status">正在加载商品…</p>
  <EmptyState v-else-if="failed" title="商品加载失败"
    ><template #actions><button class="button" @click="load(page)">重试</button></template></EmptyState
  >
  <template v-else
    ><el-table :data="rows" stripe empty-text="没有匹配的商品" row-key="id"
      ><el-table-column prop="id" label="编号" width="72" /><el-table-column
        prop="title"
        label="书名"
        min-width="128"
      /><el-table-column prop="author" label="作者" width="100" /><el-table-column
        label="起价"
        width="100"
        ><template #default="{ row }">{{
          row.fromPrice == null ? '—' : `¥${money(row.fromPrice)}`
        }}</template></el-table-column
      ><el-table-column label="状态" width="90"
        ><template #default="{ row }"
          ><el-tag :type="row.active ? 'success' : 'info'">{{
            row.active ? '已上架' : '已下架'
          }}</el-tag></template
        ></el-table-column
      ><el-table-column label="操作" :min-width="canEdit ? 210 : 100"
        ><template #default="{ row }"
          ><el-button v-if="canEdit" link type="primary" :disabled="busy" @click="open(row)"
            >编辑</el-button
          ><el-button link type="primary" :disabled="busy" @click="change(row)">{{
            row.active ? '下架' : '上架'
          }}</el-button
          ><el-button v-if="canEdit" link type="danger" :disabled="busy" @click="askRemove(row)"
            >删除</el-button
          ></template
        ></el-table-column
      ></el-table
    ><PagerBar :page="page" :size="size" :total="total" @change="load"
  /></template>
  <el-dialog
    v-model="dialog"
    :title="editing ? '编辑图书' : '新增图书'"
    width="min(94vw, 740px)"
    :close-on-click-modal="!uploading && !busy"
    :close-on-press-escape="!uploading && !busy"
    :show-close="!uploading && !busy"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top"
      ><div class="form-grid">
        <el-form-item label="书名" prop="title"
          ><el-input v-model.trim="form.title" maxlength="100" /></el-form-item
        ><el-form-item label="分类" prop="categoryId"
          ><el-select v-model="form.categoryId" placeholder="请选择"
            ><el-option
              v-for="c in categories"
              :key="c.id"
              :value="c.id"
              :label="c.name" /></el-select></el-form-item
        ><el-form-item label="作者" prop="author"
          ><el-input v-model.trim="form.author" maxlength="70" /></el-form-item
        ><el-form-item label="出版社" prop="publisher"
          ><el-input v-model.trim="form.publisher" maxlength="70"
        /></el-form-item>
      </div>
      <el-form-item label="简介" prop="summary"
        ><el-input v-model.trim="form.summary" type="textarea" maxlength="2000"
      /></el-form-item>
      <div class="cover-editor">
        <img :src="form.cover" alt="封面预览" /><el-upload
          :http-request="upload"
          :show-file-list="false"
          :disabled="uploading"
          accept="image/png,image/jpeg"
          ><el-button :loading="uploading">上传封面</el-button></el-upload
        ><span class="muted">PNG 或 JPEG，最多 2 MB</span>
      </div>
      <div class="actions">
        <label>上架 <el-switch v-model="form.active" /></label
        ><label>首页推荐 <el-switch v-model="form.featured" /></label>
      </div>
      <div class="section-heading">
        <h3>图书规格</h3>
        <el-button :disabled="form.variants?.length >= 20" @click="form.variants.push(variant())"
          >添加规格</el-button
        >
      </div>
      <div v-for="(sku, index) in form.variants" :key="index" class="variant-row">
        <el-input
          v-model.trim="sku.label"
          maxlength="60"
          placeholder="规格名称"
          aria-label="规格名称"
        /><el-input-number
          v-model="sku.price"
          :min="0.01"
          :max="9999999"
          :precision="2"
          aria-label="价格"
        /><el-input-number v-model="sku.stock" :min="0" :max="1000000" aria-label="可售库存" /><el-switch
          v-model="sku.active"
          aria-label="启用规格"
        /><el-button
          link
          type="danger"
          :disabled="form.variants.length === 1"
          @click="form.variants.splice(index, 1)"
          >移除</el-button
        >
      </div> </el-form
    ><template #footer
      ><el-button :disabled="uploading || busy" @click="dialog = false">返回</el-button
      ><el-button type="primary" :loading="busy" :disabled="uploading" @click="save"
        >保存商品</el-button
      ></template
    >
  </el-dialog>
  <ConfirmDialog
    v-model="confirm"
    title="删除商品"
    :message="`下架并删除《${target?.title || ''}》？历史订单会保留。`"
    :busy="busy"
    @confirm="remove"
  />
</template>
