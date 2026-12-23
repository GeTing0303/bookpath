<script setup>
defineProps({
  title: { type: String, default: '确认操作' },
  message: { type: String, required: true },
  busy: { type: Boolean, default: false },
})
const open = defineModel({ type: Boolean, default: false })
const emit = defineEmits(['confirm'])
</script>
<template>
  <el-dialog v-model="open" :title="title" width="min(90vw, 440px)"
    ><p>{{ message }}</p>
    <template #footer
      ><el-button @click="open = false">返回</el-button
      ><el-button type="danger" :loading="busy" @click="emit('confirm')">确认</el-button></template
    ></el-dialog
  >
</template>
