<script setup>
import { computed } from 'vue'
const props = defineProps({
  page: { type: Number, required: true, validator: (n) => Number.isInteger(n) && n >= 1 },
  size: { type: Number, required: true },
  total: { type: Number, required: true },
})
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const emit = defineEmits(['change'])
</script>
<template>
  <nav v-if="pages > 1" class="pagination" aria-label="分页">
    <button type="button" class="button" :disabled="page <= 1" @click="emit('change', page - 1)">
      上一页</button
    ><span>第 {{ page }} / {{ pages }} 页</span
    ><button type="button" class="button" :disabled="page >= pages" @click="emit('change', page + 1)">
      下一页
    </button>
  </nav>
</template>
