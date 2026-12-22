import axios from 'axios'

function resolveApiBaseUrl() {
  if (import.meta.env.VITE_API_BASE_URL) {
    return import.meta.env.VITE_API_BASE_URL
  }

  const hostname = window.location.hostname
  if (hostname === 'localhost' || hostname === '127.0.0.1') {
    return 'http://localhost:8080/api'
  }
  if (hostname.includes('-5173.') && hostname.includes('.app.github.dev')) {
    return `${window.location.protocol}//${hostname.replace('-5173.', '-8080.')}/api`
  }
  return '/api'
}

const api = axios.create({
  baseURL: resolveApiBaseUrl(),
  timeout: 70000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('chitchat_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('chitchat_token')
      localStorage.removeItem('chitchat_user')
      window.dispatchEvent(new Event('chitchat:unauthorized'))
    }
    return Promise.reject(error)
  },
)

export default api
