<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { access, safeRedirect } from '@/utils/shop'
const route = useRoute(),
  router = useRouter(),
  store = useStore()
const form = reactive({ username: '', nickname: '', password: '', confirm: '' })
const registering = computed(() => route.name === 'register')
const feedback = ref(''),
  busy = ref(false)
watch(registering, () => {
  feedback.value = ''
  form.password = ''
  form.confirm = ''
})
async function submit() {
  feedback.value = ''
  if (registering.value && !/^[A-Za-z][A-Za-z0-9_]{3,31}$/.test(form.username)) {
    feedback.value = '用户名须以字母开头，长度 4 至 32'
    return
  }
  if (registering.value && !/^(?=.*[A-Za-z])(?=.*\d)[!-~]{8,64}$/.test(form.password)) {
    feedback.value = '密码须为 8 至 64 位且同时含字母和数字'
    return
  }
  if (registering.value && form.confirm !== form.password) {
    feedback.value = '两次输入的密码不一致'
    return
  }
  busy.value = true
  const { username, password, nickname } = form
  try {
    if (registering.value) {
      await authApi.register({ username, password, nickname })
      ElMessage.success('注册成功，请登录')
      await router.push({ name: 'login', query: route.query })
    } else {
      const profile = await store.dispatch('user/login', { username, password })
      await router.replace(
        route.query.redirect
          ? safeRedirect(route.query.redirect)
          : access.backoffice.includes(profile.role)
            ? '/admin/dashboard'
            : '/home',
      )
    }
  } catch {
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <section class="auth-card">
    <h1>{{ registering ? '创建书径账号' : '登录书径' }}</h1>
    <form class="form-stack" @submit.prevent="submit">
      <label
        >用户名<input
          v-model.trim="form.username"
          autocomplete="username"
          maxlength="32"
          required /></label
      ><label v-if="registering"
        >昵称<input v-model.trim="form.nickname" maxlength="40" required /></label
      ><label
        >密码<input
          v-model="form.password"
          type="password"
          :autocomplete="registering ? 'new-password' : 'current-password'"
          maxlength="72"
          required /></label
      ><label v-if="registering"
        >确认密码<input v-model="form.confirm" type="password" autocomplete="new-password" required
      /></label>
      <p v-if="feedback" class="error" role="alert">{{ feedback }}</p>
      <button class="button primary" :disabled="busy" type="submit">
        {{ registering ? '注册' : '登录' }}
      </button>
    </form>
    <RouterLink :to="{ name: registering ? 'login' : 'register', query: route.query }">{{
      registering ? '已有账号，去登录' : '没有账号？立即注册'
    }}</RouterLink>
  </section>
</template>
