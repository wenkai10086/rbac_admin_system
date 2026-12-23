import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  logout: () => http.post('/auth/logout'),
  me: () => http.get('/auth/me')
}

export const userApi = {
  page: (params) => http.get('/users', { params }),
  detail: (id) => http.get(`/users/${id}`),
  create: (data) => http.post('/users', data),
  update: (id, data) => http.put(`/users/${id}`, data),
  remove: (id) => http.delete(`/users/${id}`),
  updateStatus: (id, status) => http.put(`/users/${id}/status`, { status }),
  assignRoles: (id, roleIds) => http.put(`/users/${id}/roles`, { roleIds })
}

export const roleApi = {
  list: () => http.get('/roles'),
  detail: (id) => http.get(`/roles/${id}`),
  create: (data) => http.post('/roles', data),
  update: (id, data) => http.put(`/roles/${id}`, data),
  remove: (id) => http.delete(`/roles/${id}`),
  assignPermissions: (id, permissionIds) => http.put(`/roles/${id}/permissions`, { permissionIds })
}

export const permissionApi = {
  list: () => http.get('/permissions')
}

export const assetApi = {
  page: (params) => http.get('/assets', { params }),
  options: () => http.get('/assets/options'),
  detail: (id) => http.get(`/assets/${id}`),
  create: (data) => http.post('/assets', data),
  update: (id, data) => http.put(`/assets/${id}`, data),
  remove: (id) => http.delete(`/assets/${id}`)
}

export const reservationApi = {
  page: (params) => http.get('/reservations', { params }),
  detail: (id) => http.get(`/reservations/${id}`),
  create: (data) => http.post('/reservations', data),
  update: (id, data) => http.put(`/reservations/${id}`, data),
  remove: (id) => http.delete(`/reservations/${id}`),
  approve: (id, remark) => http.post(`/reservations/${id}/approve`, { remark }),
  reject: (id, remark) => http.post(`/reservations/${id}/reject`, { remark }),
  complete: (id) => http.post(`/reservations/${id}/complete`),
  cancel: (id) => http.post(`/reservations/${id}/cancel`)
}

export const auditApi = {
  page: (params) => http.get('/audit-logs', { params })
}
