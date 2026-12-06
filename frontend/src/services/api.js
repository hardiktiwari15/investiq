import axios from 'axios'

const TOKEN_KEY = 'investiq_token'
export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (t) => (t ? localStorage.setItem(TOKEN_KEY, t) : localStorage.removeItem(TOKEN_KEY))

const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080', timeout: 30000 })

api.interceptors.request.use((cfg) => {
  const t = getToken()
  if (t) cfg.headers.Authorization = `Bearer ${t}`
  return cfg
})

let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => (onUnauthorized = fn)

api.interceptors.response.use(
  (r) => r,
  (err) => {
    const url = err.config?.url || ''
    if (err.response?.status === 401 && !url.includes('/api/auth/login')) onUnauthorized()
    return Promise.reject(err)
  },
)

export const AuthApi = {
  register: (d) => api.post('/api/auth/register', d).then((r) => r.data),
  login: (d) => api.post('/api/auth/login', d).then((r) => r.data),
  me: () => api.get('/api/auth/me').then((r) => r.data),
  update: (d) => api.put('/api/auth/me', d).then((r) => r.data),
}
export const PortfolioApi = {
  summary: () => api.get('/api/portfolio/summary').then((r) => r.data),
  add: (d) => api.post('/api/holdings', d).then((r) => r.data),
  update: (id, d) => api.put(`/api/holdings/${id}`, d).then((r) => r.data),
  remove: (id) => api.delete(`/api/holdings/${id}`),
  preview: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return api.post('/api/portfolio/import/preview', fd).then((r) => r.data)
  },
  confirm: (rows) => api.post('/api/portfolio/import/confirm', { rows }).then((r) => r.data),
  report: () => api.get('/api/portfolio/report.csv', { responseType: 'blob' }).then((r) => r.data),
}
export const MarketApi = {
  search: (q) => api.get('/api/market/search', { params: { q } }).then((r) => r.data),
  quote: (symbol) => api.get(`/api/market/quote/${encodeURIComponent(symbol)}`).then((r) => r.data),
}
export const AnalyticsApi = {
  dashboard: () => api.get('/api/dashboard').then((r) => r.data),
  risk: () => api.get('/api/risk').then((r) => r.data),
  sentiment: (params) => api.get('/api/sentiment', { params }).then((r) => r.data),
  outlook: () => api.get('/api/outlook').then((r) => r.data),
  scan: (body) => api.post('/api/scanner', body).then((r) => r.data),
  history: (symbol) => api.get(`/api/market/history/${encodeURIComponent(symbol)}`).then((r) => r.data),
}
export const WatchApi = {
  list: () => api.get('/api/watchlist').then((r) => r.data),
  add: (d) => api.post('/api/watchlist', d).then((r) => r.data),
  setTarget: (id, targetPrice) => api.put(`/api/watchlist/${id}/target`, { targetPrice }).then((r) => r.data),
  remove: (id) => api.delete(`/api/watchlist/${id}`),
}
export const AlertApi = {
  list: () => api.get('/api/alerts').then((r) => r.data),
  create: (d) => api.post('/api/alerts', d).then((r) => r.data),
  remove: (id) => api.delete(`/api/alerts/${id}`),
  evaluate: () => api.post('/api/alerts/evaluate').then((r) => r.data),
  notifications: () => api.get('/api/notifications').then((r) => r.data),
  markRead: (id) => api.post(`/api/notifications/${id}/read`),
  markAllRead: () => api.post('/api/notifications/read-all'),
}
export default api
