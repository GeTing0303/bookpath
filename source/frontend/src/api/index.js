import { http } from './http'
export const authApi = {
  register: (data) => http.post('/auth/register', data),
  login: (data) => http.post('/auth/login', data),
  me: () => http.get('/me'),
  edit: (data) => http.put('/me', data),
  addresses: () => http.get('/addresses'),
  add: (data) => http.post('/addresses', data),
  update: (id, data) => http.put(`/addresses/${id}`, data),
  remove: (id) => http.delete(`/addresses/${id}`),
  primary: (id) => http.put(`/addresses/${id}/default`),
}
export const goodsApi = {
  categories: () => http.get('/categories'),
  list: (params) => http.get('/goods', { params }),
  detail: (id) => http.get(`/goods/${id}`),
}
export const cartApi = {
  list: () => http.get('/cart'),
  add: (data) => http.post('/cart', data),
  edit: (id, data) => http.patch(`/cart/${id}`, data),
  remove: (id) => http.delete(`/cart/${id}`),
  select: (selected) => http.put('/cart/selection', { selected }),
}
export const orderApi = {
  list: (params) => http.get('/orders', { params }),
  detail: (id) => http.get(`/orders/${id}`),
  place: (addressId) => http.post('/orders', { addressId }),
  move: (id, event) => http.post(`/orders/${id}/${event}`),
}
export const adminApi = {
  goods: (params) => http.get('/admin/goods', { params }),
  book: (id) => http.get(`/admin/goods/${id}`),
  save: (id, data) => (id ? http.put(`/admin/goods/${id}`, data) : http.post('/admin/goods', data)),
  remove: (id) => http.delete(`/admin/goods/${id}`),
  availability: (id, active) => http.patch(`/admin/goods/${id}/availability`, { active }),
  orders: (params) => http.get('/admin/orders', { params }),
  order: (id) => http.get(`/admin/orders/${id}`),
  ship: (id) => http.post(`/admin/orders/${id}/ship`),
  dashboard: () => http.get('/admin/dashboard'),
  stats: () => http.get('/admin/cache/stats'),
  upload: (file) => {
    const body = new FormData()
    body.append('file', file)
    return http.post('/admin/upload', body)
  },
}
