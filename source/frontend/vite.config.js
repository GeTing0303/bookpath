import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [vue()],
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    server: { proxy: { '/api': env.DEV_API_TARGET || 'http://127.0.0.1:8080' } },
    build: {
      rollupOptions: {
        output: {
          manualChunks(id) {
            if (id.includes('/echarts/') || id.includes('/zrender/')) return 'charts'
            if (id.includes('/element-plus/') || id.includes('/@element-plus/')) return 'element'
          },
        },
      },
    },
  }
})
