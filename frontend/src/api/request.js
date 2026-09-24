import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

// Token 存取（M0 存 localStorage；后续可迁移内存 + 持久化策略）
const ACCESS_KEY = 'cc_access_token'
const REFRESH_KEY = 'cc_refresh_token'

export function getAccessToken() {
  return localStorage.getItem(ACCESS_KEY)
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_KEY)
}

export function setTokens(accessToken, refreshToken) {
  localStorage.setItem(ACCESS_KEY, accessToken)
  localStorage.setItem(REFRESH_KEY, refreshToken)
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
}

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截：注入 Access Token
service.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 刷新令牌队列：并发 401 只触发一次刷新
let refreshing = null

async function refreshToken() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    throw new Error('no refresh token')
  }
  const { data } = await axios.post('/api/auth/refresh', { refreshToken })
  setTokens(data.data.accessToken, data.data.refreshToken)
  return data.data.accessToken
}

function toLogin() {
  clearTokens()
  router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
}

// 响应拦截：统一错误处理 + 401 自动刷新
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 200) {
      return res
    }
    if (res.code === 401) {
      // 尝试刷新
      if (!refreshing) {
        refreshing = refreshToken()
          .then(() => {
            refreshing = null
          })
          .catch(() => {
            refreshing = null
            toLogin()
            throw new Error('refresh failed')
          })
      }
      return refreshing.then(() => {
        // 重放原请求
        const config = response.config
        config.headers.Authorization = `Bearer ${getAccessToken()}`
        return service(config)
      })
    }
    ElMessage.error(res.msg || '请求失败')
    return Promise.reject(new Error(res.msg))
  },
  (error) => {
    if (error.response?.status === 401) {
      // 刷新流程外的 401（如 refresh 自身失败）
      if (!getRefreshToken()) {
        toLogin()
      }
    } else {
      ElMessage.error(error.response?.data?.msg || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default service
