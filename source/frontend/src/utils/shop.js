export const money = (n) => Number(n || 0).toFixed(2)
export const dateTime = (stamp) =>
  stamp ? new Date(stamp).toLocaleString('zh-CN', { hour12: false }) : '—'
export const labels = Object.freeze({
  PENDING: '待付款',
  PAID: '待发货',
  SHIPPED: '待收货',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
})
export const usable = (line) => line.available && line.stock >= line.quantity
export const safeRedirect = (value) =>
  typeof value === 'string' &&
  /^\/(?!\/|\\)/.test(value) &&
  !value.includes('\\') &&
  !/^\/(login|register)([/?#]|$)/.test(value)
    ? value
    : '/home'
export const access = Object.freeze({ backoffice: ['ADMIN', 'OPERATOR'], edit: ['ADMIN'] })
