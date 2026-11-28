import api from './api'

export const authApi = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data)
}

export const userApi = {
  getAll: () => api.get('/users'),
  getById: (id) => api.get(`/users/${id}`),
  create: (data) => api.post('/users', data)
}

export const planApi = {
  getAll: (all = false) => api.get('/plans', { params: all ? { all: true } : {} }),
  getById: (id) => api.get(`/plans/${id}`),
  create: (data) => api.post('/plans', data),
  update: (id, data) => api.put(`/plans/${id}`, data),
  deactivate: (id) => api.delete(`/plans/${id}`),
  remove: (id) => api.delete(`/plans/${id}/delete`)
}

export const subscriptionApi = {
  activate: (data) => api.post('/subscriptions/activate', data),
  renew: (id) => api.post(`/subscriptions/${id}/renew`),
  cancel: (id) => api.post(`/subscriptions/${id}/cancel`),
  getAll: () => api.get('/subscriptions'),
  getByUser: (userId) => api.get(`/subscriptions/user/${userId}`),
  getById: (id) => api.get(`/subscriptions/${id}`),
  expireDue: () => api.post('/subscriptions/expire-due')
}

export const paymentApi = {
  getAll: () => api.get('/payments'),
  getByUser: (userId) => api.get(`/payments/user/${userId}`),
  charge: (data) => api.post('/payments/charge', data)
}

export const analyticsApi = {
  getSpending: (params) => api.get('/analytics/spending', { params })
}

export const notificationApi = {
  getByUser: (userId) => api.get(`/notifications/user/${userId}`),
  getUnreadCount: (userId) => api.get(`/notifications/user/${userId}/unread-count`),
  markRead: (id, userId) => api.post(`/notifications/${id}/read`, null, { params: { userId } }),
  markAllRead: (userId) => api.post(`/notifications/user/${userId}/read-all`),
  send: (data) => api.post('/notifications/send', data)
}

export const mailApi = {
  send: (data) => api.post('/notifications/send-mail', data)
}
