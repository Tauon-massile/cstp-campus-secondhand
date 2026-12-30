import request from './request'

/** I27 举报处置队列。 */
export const getReports = () => request.get('/admin/reports')

/** I28 处置举报；result = pass 通过 / reject 驳回。 */
export const handleReport = (id, result) => request.post(`/admin/reports/${id}/handle`, { result })

/** I29 强制下架；reason 处置理由。 */
export const offlineGoods = (id, reason) => request.post(`/admin/goods/${id}/offline`, { reason })

/** I30 账号处置；action = ban 封禁 / close 注销。 */
export const handleUser = (id, action) => request.post(`/admin/users/${id}/status`, { action })

/** 后台用户列表（只读）。 */
export const getUsers = () => request.get('/admin/users')

/** 后台商品列表（只读）。 */
export const getAdminGoods = () => request.get('/admin/goods')

/** I31 统计概览；period = day / week / month。 */
export const getStats = (period) => request.get('/admin/stats', { params: { period } })

/** 字典读取；type = category/condition/landmark/report_reason/close_reason。 */
export const getDict = (type) => request.get('/admin/dict', { params: { type } })
