<script setup>
import { money } from '@/utils/shop'
defineProps({
  book: {
    type: Object,
    required: true,
    validator: (value) => Number.isInteger(value.id) && typeof value.title === 'string',
  },
})
</script>
<template>
  <article class="book-card">
    <RouterLink :to="{ name: 'goods-detail', params: { id: book.id } }">
      <div class="card-cover">
        <img :src="book.cover" :alt="`${book.title}封面`" loading="lazy" width="280" height="392" />
      </div>
      <div class="card-copy">
        <h3>{{ book.title }}</h3>
        <p>{{ book.author }} · {{ book.publisher }}</p>
        <strong v-if="book.fromPrice != null">¥{{ money(book.fromPrice) }} <small>起</small></strong>
      </div>
    </RouterLink>
  </article>
</template>
