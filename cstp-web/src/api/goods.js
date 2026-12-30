import request from './request'

/** I06 发布（multipart：文字字段 + 图片文件）。 */
export const publishGoods = (formData) =>
  request.post('/goods', formData, { headers: { 'Content-Type': 'multipart/form-data' } })

/** I07 编辑（仅在售，面交地点不改）。 */
export const editGoods = (id, data) => request.put(`/goods/${id}`, data)

/** I08 上下架：action = off / on。 */
export const changeGoodsStatus = (id, action) =>
  request.post(`/goods/${id}/status`, { action })

/** I09 删除。 */
export const removeGoods = (id) => request.delete(`/goods/${id}`)

/** I11 检索列表：params = { category, condition, keyword, priceMin, priceMax, sort, page, size }。 */
export const getGoodsList = (params) => request.get('/goods', { params })

/** I12 商品详情聚合。 */
export const getGoodsDetail = (id) => request.get(`/goods/${id}`)

/** I13 候选日期。 */
export const getCandidates = (id) => request.get(`/goods/${id}/candidates`)

/** 卖家自有商品列表（我的闲置）。 */
export const getMyGoods = () => request.get('/goods/mine')
