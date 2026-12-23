<script setup>
import { ref } from 'vue'
const slides = [
  {
    heading: '沿着书页，\n去更远的地方。',
    copy: '从小说、自然观察到技术与设计，找到下一本想读的书。',
    category: null,
    className: 'paper',
  },
  {
    heading: '在城市里，\n发现自然。',
    copy: '从一棵树、一片潮滩和一本观察手记开始。',
    category: 3,
    className: 'forest',
  },
  {
    heading: '翻开一本书，\n把想法做出来。',
    copy: '关于网页、设计和日常创作的一组入门读物。',
    category: 2,
    className: 'blue',
  },
]
const current = ref(0)
</script>
<template>
  <section class="hero" :class="slides[current].className" aria-label="图书主题推荐">
    <div class="hero-copy">
      <h1>{{ slides[current].heading }}</h1>
      <p>{{ slides[current].copy }}</p>
      <RouterLink
        class="button primary"
        :to="{
          name: 'goods',
          query: slides[current].category ? { category: slides[current].category } : {},
        }"
        >浏览图书 <span aria-hidden="true">→</span></RouterLink
      >
      <div class="slide-dots">
        <button
          v-for="(slide, index) in slides"
          :key="slide.className"
          type="button"
          :aria-label="`切换第 ${index + 1} 张推荐`"
          :aria-pressed="current === index"
          @click="current = index"
        />
      </div>
    </div>
    <div class="book-stack" aria-hidden="true">
      <img src="/covers/trees.png" alt="" /><img src="/covers/post.png" alt="" /><img
        src="/covers/design.png"
        alt=""
      />
    </div>
  </section>
</template>
