<template>
  <div class="page-intro"><h1>管理后台</h1></div>
  <div class="side-layout">
    <nav class="side-nav" aria-label="后台导航">
      <RouterLink to="/admin/dashboard">数据看板</RouterLink
      ><RouterLink to="/admin/goods">商品管理</RouterLink
      ><RouterLink to="/admin/orders">订单管理</RouterLink>
    </nav>
    <div class="staff-content"><RouterView /></div>
  </div>
</template>
