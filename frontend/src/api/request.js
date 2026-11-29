import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/stores/user'

export class BizError extends Error {
  constructor(code, message) {
    super(message)
    this.code = code
  }
}

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 10000
})

service.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.accessToken) {
    config.headers.Authorization = `Bearer ${userStore.accessToken}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response
    }
    const { code, message, data } = response.data
    if (code === 0) return data
    switch (code) {
      case 40101:
        useUserStore().logout()
        router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
        break
      case 40102:
        ElMessage.warning(message || '账号已锁定')
        break
      case 40301:
        router.push('/403')
        break
      case 42901:
        ElMessage.warning('操作过于频繁，请稍后重试')
        break
      default:
        ElMessage.error(message || '请求失败')
    }
    return Promise.reject(new BizError(code, message))
  },
  (error) => {
    if (error.code === 'ERR_CANCELED') return Promise.reject(error)
    ElMessage.error(error.code === 'ECONNABORTED' ? '请求超时，请重试' : '网络异常，请检查服务状态')
    return Promise.reject(error)
  }
)

export default service
