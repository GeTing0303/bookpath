import axios from 'axios'
import { ElMessage } from 'element-plus'
import { safeRedirect } from '@/utils/shop'

export const http = axios.create({ baseURL: import.meta.env.VITE_API_BASE, timeout: 8000 })
export function wireHttp(store, router) {
  let redirecting = false
  let latest = { text: '', at: 0 }
  function notify(text) {
    if (text === latest.text && Date.now() - latest.at < 2000) return
    latest = { text, at: Date.now() }
    ElMessage.error({ message: text, grouping: true })
  }
  function settle(config) {
    if (config?.bookpathPending) {
      config.bookpathPending = false
      store.commit('end')
    }
  }
  http.interceptors.request.use((config) => {
    const token = store.state.user.token
    if (token) config.headers.Authorization = `Bearer ${token}`
    config.bookpathPending = true
    store.commit('start')
    return config
  })
  http.interceptors.response.use(
    (response) => {
      settle(response.config)
      if (response.data?.code !== 0) {
        const text = response.data?.message || '返回数据格式不正确'
        notify(text)
        return Promise.reject(new Error(text))
      }
      return response.data.data
    },
    (error) => {
      settle(error.config)
      const { status, data } = error.response || {}
      if (status === 401 && data?.code !== 40101) {
        const sent = error.config?.headers?.Authorization
        const token = store.state.user.token
        if (!token || sent === `Bearer ${token}`) {
          store.dispatch('user/logout')
          if (!redirecting && router.currentRoute.value.name !== 'login') {
            redirecting = true
            const redirect = safeRedirect(router.currentRoute.value.fullPath)
            router.replace({ name: 'login', query: { redirect } }).finally(() => {
              redirecting = false
            })
          }
          notify('登录已失效，请重新登录')
        }
      } else {
        notify(
          status >= 500
            ? '服务器暂时不可用，请稍后重试'
            : data?.message || '网络请求失败，请检查服务是否已启动',
        )
      }
      return Promise.reject(error)
    },
  )
}
