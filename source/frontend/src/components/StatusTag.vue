<script setup>
import { labels } from '@/utils/shop'
defineProps({
  status: { type: String, required: true, validator: (value) => Object.hasOwn(labels, value) },
})
</script>
<template>
  <span class="status-tag" :data-status="status">{{ labels[status] }}</span>
</template>
