import request from './request'

// 字典在一次会话内基本不变，做内存缓存，避免多个页面重复请求
const cache = new Map()

/** 公开只读字典；type = category/condition/landmark/report_reason/close_reason。 */
export async function getDict(type) {
  if (cache.has(type)) return { code: 0, data: cache.get(type) }
  const res = await request.get('/dict', { params: { type } })
  cache.set(type, res.data)
  return res
}

/** 清除字典缓存（字典在后台被改动后可调用）。 */
export function clearDictCache() {
  cache.clear()
}
