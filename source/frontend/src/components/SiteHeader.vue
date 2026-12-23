<script setup>
import { access } from '@/utils/shop'
defineProps({ profile: { type: Object, default: null }, count: { type: Number, default: 0 } })
defineEmits(['logout'])
</script>
<template>
  <header class="masthead">
    <div class="frame masthead-inner">
      <RouterLink class="brand" to="/home"
        ><span class="brand-mark" aria-hidden="true">书</span>书径</RouterLink
      >
      <nav class="nav" aria-label="主导航">
        <RouterLink to="/home">首页</RouterLink><RouterLink to="/goods">全部图书</RouterLink>
        <RouterLink v-if="profile" to="/orders">我的订单</RouterLink>
        <RouterLink v-if="access.backoffice.includes(profile?.role)" to="/admin">管理后台</RouterLink>
      </nav>
      <div class="account-links">
        <RouterLink class="cart-link" to="/cart"
          >购物车<span v-if="count" class="cart-count">{{ count }}</span></RouterLink
        >
        <template v-if="profile"
          ><RouterLink to="/account/profile">{{ profile.nickname }}</RouterLink
          ><button class="text-button" type="button" @click="$emit('logout')">退出</button></template
        >
        <RouterLink v-else to="/login">登录</RouterLink>
      </div>
    </div>
  </header>
</template>
