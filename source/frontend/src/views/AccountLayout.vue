<template>
  <div class="page-intro"><h1>个人中心</h1></div>
  <div class="side-layout">
    <nav class="side-nav" aria-label="个人中心">
      <RouterLink to="/account/profile">个人资料</RouterLink
      ><RouterLink to="/account/addresses">收货地址</RouterLink
      ><RouterLink to="/orders">我的订单</RouterLink>
    </nav>
    <div><RouterView /></div>
  </div>
</template>
