<script setup>
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
echarts.use([BarChart, LineChart, GridComponent, TooltipComponent, CanvasRenderer])
const props = defineProps({
  names: { type: Array, required: true },
  values: { type: Array, required: true },
  kind: { type: String, required: true },
  title: { type: String, required: true },
})
const host = ref(null)
let chart, observer
function draw() {
  chart?.setOption({
    color: ['#246558'],
    grid: { left: 20, right: 18, top: 18, bottom: 24, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: props.names, axisLabel: { hideOverlap: true } },
    yAxis: { type: 'value', minInterval: props.kind === 'line' ? 0 : 1 },
    series: [{ name: props.title, type: props.kind, data: props.values, smooth: true, barMaxWidth: 40 }],
  })
}
onMounted(() => {
  chart = echarts.init(host.value)
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(host.value)
  draw()
})
watch(() => [props.names, props.values], draw)
onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
})
</script>
<template>
  <article class="panel chart">
    <h3>{{ title }}</h3>
    <div v-if="!names.length">这段时间还没有已付款商品。</div>
    <div v-show="names.length" ref="host" class="chart-host" role="img" :aria-label="title" />
  </article>
</template>
