import { createRouter, createWebHistory } from 'vue-router'
import store from '@/store'
import { access } from '@/utils/shop'

const meta = (title, requiresAuth = false, roles) => ({ title, requiresAuth, roles })
const routes = [
  { path: '/', redirect: { name: 'home' } },
  { path: '/home', name: 'home', component: () => import('@/views/HomeView.vue'), meta: meta('首页') },
  {
    path: '/goods',
    name: 'goods',
    component: () => import('@/views/GoodsView.vue'),
    meta: meta('全部图书'),
  },
  {
    path: '/goods/:id(\\d+)',
    name: 'goods-detail',
    component: () => import('@/views/BookView.vue'),
    meta: meta('图书详情'),
  },
  { path: '/login', name: 'login', component: () => import('@/views/AuthView.vue'), meta: meta('登录') },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/AuthView.vue'),
    meta: meta('注册'),
  },
  {
    path: '/cart',
    name: 'cart',
    component: () => import('@/views/CartView.vue'),
    meta: meta('购物车', true),
  },
  {
    path: '/checkout',
    name: 'checkout',
    component: () => import('@/views/CheckoutView.vue'),
    meta: meta('确认订单', true),
    beforeEnter: async () => {
      try {
        await store.dispatch('cart/load')
      } catch {
        return false
      }
      return store.getters['cart/selected'].length ? true : { name: 'cart' }
    },
  },
  {
    path: '/orders',
    name: 'orders',
    component: () => import('@/views/OrdersView.vue'),
    meta: meta('我的订单', true),
  },
  {
    path: '/orders/:id(\\d+)',
    name: 'order-detail',
    component: () => import('@/views/OrderView.vue'),
    meta: meta('订单详情', true),
  },
  {
    path: '/account',
    name: 'account',
    component: () => import('@/views/AccountLayout.vue'),
    meta: meta('个人中心', true),
    redirect: { name: 'profile' },
    children: [
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: meta('个人资料', true),
      },
      {
        path: 'addresses',
        name: 'addresses',
        component: () => import('@/views/AddressesView.vue'),
        meta: meta('收货地址', true),
      },
    ],
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('@/views/AdminLayout.vue'),
    meta: meta('管理后台', true, access.backoffice),
    redirect: { name: 'admin-dashboard' },
    children: [
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: meta('数据看板', true, access.backoffice),
      },
      {
        path: 'goods',
        name: 'admin-goods',
        component: () => import('@/views/AdminGoodsView.vue'),
        meta: meta('商品管理', true, access.backoffice),
      },
      {
        path: 'orders',
        name: 'admin-orders',
        component: () => import('@/views/AdminOrdersView.vue'),
        meta: meta('订单管理', true, access.backoffice),
      },
    ],
  },
  {
    path: '/forbidden',
    name: 'forbidden',
    component: () => import('@/views/ErrorView.vue'),
    meta: meta('访问受限'),
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/ErrorView.vue'),
    meta: meta('页面未找到'),
  },
]
const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })
router.beforeEach(async (to) => {
  if (!to.meta.requiresAuth) return true
  const login = { name: 'login', query: { redirect: to.fullPath } }
  if (!store.state.user.token) return login
  if (!store.state.user.profile) {
    try {
      await store.dispatch('user/fetch')
    } catch {
      return login
    }
  }
  if (to.meta.roles && !to.meta.roles.includes(store.getters['user/role'])) return { name: 'forbidden' }
  return true
})
router.afterEach((to, _from, failure) => {
  if (!failure) document.title = `${to.meta.title || '书径'} · ${import.meta.env.VITE_APP_NAME}`
})
export default router
