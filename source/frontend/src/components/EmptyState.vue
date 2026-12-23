<script setup>
defineProps({ title: { type: String, default: '暂无内容' }, message: { type: String, default: '' } })
</script>
<template>
  <div class="empty">
    <h2>{{ title }}</h2>
    <p v-if="message">{{ message }}</p>
    <div v-if="$slots.actions" class="empty-actions"><slot name="actions" /></div>
  </div>
</template>
