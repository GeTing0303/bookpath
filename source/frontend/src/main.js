import { createApp } from 'vue'
import {
  ElAlert,
  ElButton,
  ElDialog,
  ElForm,
  ElFormItem,
  ElInput,
  ElInputNumber,
  ElOption,
  ElSelect,
  ElSwitch,
  ElTable,
  ElTableColumn,
  ElTag,
  ElUpload,
} from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import store from '@/store'
import router from '@/router'
import { wireHttp } from '@/api/http'
import '@/assets/theme.css'

wireHttp(store, router)
const app = createApp(App)
for (const widget of [
  ElAlert,
  ElButton,
  ElDialog,
  ElForm,
  ElFormItem,
  ElInput,
  ElInputNumber,
  ElOption,
  ElSelect,
  ElSwitch,
  ElTable,
  ElTableColumn,
  ElTag,
  ElUpload,
]) {
  app.component(widget.name, widget)
}
app.use(store).use(router).mount('#app')
