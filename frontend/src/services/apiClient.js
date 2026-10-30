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
  deactivate: (id) => api.delete(`/plans/${id}`)
}

export const subscriptionApi = {
  activate: (data) => api.post('/subscriptions/activate', data),
  renew: (id) => api.post(`/subscriptions/${id}/renew`),
  cancel: (id) => api.post(`/subscriptions/${id}/cancel`),
  getAll: () => api.get('/subscriptions'),
  getByUser: (userId) => api.get(`/subscriptions/user/${userId}`),
  getById: (id) => api.get(`/subscriptions/${id}`),
  expireDue: () => api.get('/subscriptions/expire-due')
}

export const paymentApi = {
  getAll: () => api.get('/payments'),
  getByUser: (userId) => api.get(`/payments/user/${userId}`),
  charge: (data) => api.post('/payments/charge', data)
}