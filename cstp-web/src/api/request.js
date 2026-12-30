import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({ baseURL: '/api', timeout: 10000 })

// 后端字段名 → 中文标签，用于把 data 里的字段级校验错误翻成人话
const FIELD_LABELS = {
  title: '标题',
  description: '描述',
  price: '价格',
  condition: '成色',
  category: '分类',
  landmark: '面交地点',
  slots: '可面交时段',
  blockDates: '不可面交日期',
  images: '商品图片'
}

// code=1001 时后端返回 data:{字段:提示}，这里拼成"标题：标题为1至40字；描述：…"
function fieldDetail(body) {
  const data = body?.data
  if (!data || typeof data !== 'object' || Array.isArray(data)) return ''
  return Object.keys(data)
    .filter(k => data[k])
    .map(k => `${FIELD_LABELS[k] || k}：${data[k]}`)
    .join('；')
}

// 提示文案 = 后端 message + 括号里的字段级原因，避免用户只看到"字段校验失败"
function withDetail(body, fallback) {
  const base = body?.message || fallback
  const detail = fieldDetail(body)
  return detail ? `${base}（${detail}）` : base
}

// 请求拦截：注入 Bearer 令牌
request.interceptors.request.use(config => {
  const token = localStorage.getItem('cstp_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 响应拦截：统一解包，错误码提示，401 跳登录
request.interceptors.response.use(
  res => {
    const body = res.data
    if (body.code === 0) return body
    if (body.code === 1002) {
      localStorage.removeItem('cstp_token')
      ElMessage.error(body.message || '登录已失效，请重新登录')
      router.push('/login')
      return Promise.reject(body)
    }
    ElMessage.error(withDetail(body, '操作失败'))
    return Promise.reject(body)
  },
  err => {
    const body = err.response?.data
    const msg = withDetail(body, '网络异常，请稍后重试')
    if (err.response?.status === 401) {
      localStorage.removeItem('cstp_token')
      router.push('/login')
    }
    ElMessage.error(msg)
    return Promise.reject(body || err)
  }
)

export default request
