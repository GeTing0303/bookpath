<script setup>
import { reactive, ref, watch } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
const store = useStore(),
  form = reactive({ nickname: '', phone: '' }),
  busy = ref(false)
watch(
  () => store.state.user.profile,
  (p) => {
    if (p) {
      form.nickname = p.nickname
      form.phone = p.phone
    }
  },
  { immediate: true },
)
async function save() {
  busy.value = true
  try {
    await store.dispatch('user/edit', { ...form })
    ElMessage.success('资料已保存')
  } catch {
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <section class="panel">
    <h2>个人资料</h2>
    <p>用户名 {{ store.state.user.profile?.username }}</p>
    <form class="form-stack narrow" @submit.prevent="save">
      <label>昵称<input v-model.trim="form.nickname" required maxlength="40" /></label
      ><label
        >手机<input
          v-model.trim="form.phone"
          inputmode="numeric"
          pattern="1[3-9][0-9]{9}"
          maxlength="11" /></label
      ><button class="button primary" type="submit" :disabled="busy">保存资料</button>
    </form>
  </section>
</template>
