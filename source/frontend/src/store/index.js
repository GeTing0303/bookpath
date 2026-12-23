import { createStore } from 'vuex'
import { authApi, goodsApi, cartApi, orderApi } from '@/api'
import { usable } from '@/utils/shop'

const tokenKey = 'bookpath.token'
const user = {
  namespaced: true,
  state: () => ({ token: localStorage.getItem(tokenKey) || '', profile: null }),
  getters: {
    role: (state) => state.profile?.role || '',
    authenticated: (state) => Boolean(state.token),
  },
  mutations: {
    setSession(state, data) {
      state.token = data.token
      state.profile = data.profile
    },
    setProfile(state, profile) {
      state.profile = profile
    },
  },
  actions: {
    async login({ commit }, data) {
      const session = await authApi.login(data)
      localStorage.setItem(tokenKey, session.token)
      commit('setSession', session)
      return session.profile
    },
    async fetch({ commit, state }) {
      const token = state.token
      const profile = await authApi.me()
      if (state.token === token) commit('setProfile', profile)
      return profile
    },
    async edit({ commit }, data) {
      commit('setProfile', await authApi.edit(data))
    },
    logout({ commit }) {
      localStorage.removeItem(tokenKey)
      commit('setSession', { token: '', profile: null })
      commit('cart/setItems', [], { root: true })
      commit('order/setDetail', null, { root: true })
    },
  },
}
const goods = {
  namespaced: true,
  state: () => ({ categories: [] }),
  mutations: {
    setCategories(state, categories) {
      state.categories = categories
    },
  },
  actions: {
    async loadCategories({ state, commit }) {
      if (!state.categories.length) commit('setCategories', await goodsApi.categories())
      return state.categories
    },
  },
}
let cartQueue = Promise.resolve()
function runCart({ commit, rootState }, request) {
  const token = rootState.user.token
  const next = cartQueue.then(async () => {
    if (!token || rootState.user.token !== token) return []
    const items = await request()
    if (rootState.user.token === token) commit('setItems', items)
    return items
  })
  cartQueue = next.catch(() => {})
  return next
}
const cart = {
  namespaced: true,
  state: () => ({ items: [] }),
  getters: {
    available: (state) => state.items.filter(usable),
    selected: (_state, getters) => getters.available.filter((line) => line.selected),
    total: (_state, getters) =>
      getters.selected.reduce(
        (sum, row) => sum + Math.round(Number(row.price) * 100) * row.quantity,
        0,
      ) / 100,
    count: (state) => state.items.reduce((sum, row) => sum + row.quantity, 0),
    all: (_state, getters) =>
      getters.available.length > 0 && getters.available.length === getters.selected.length,
  },
  mutations: {
    setItems(state, items) {
      state.items = items
    },
  },
  actions: {
    load: (context) => runCart(context, cartApi.list),
    add: (context, data) => runCart(context, () => cartApi.add(data)),
    edit: (context, { id, ...data }) => runCart(context, () => cartApi.edit(id, data)),
    remove: (context, id) => runCart(context, () => cartApi.remove(id)),
    select: (context, value) => runCart(context, () => cartApi.select(value)),
  },
}
const order = {
  namespaced: true,
  state: () => ({ detail: null }),
  mutations: {
    setDetail(state, value) {
      state.detail = value
    },
  },
  actions: {
    async place({ commit, dispatch }, addressId) {
      const detail = await orderApi.place(addressId)
      commit('setDetail', detail)
      dispatch('cart/load', null, { root: true }).catch(() => {})
      return detail
    },
  },
}
export default createStore({
  state: () => ({ pending: 0 }),
  mutations: {
    start(state) {
      state.pending++
    },
    end(state) {
      state.pending = Math.max(0, state.pending - 1)
    },
  },
  modules: { user, goods, cart, order },
})
