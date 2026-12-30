import request from './request'

/** I14 收藏商品。 */
export const favoriteGoods = (goodsId) => request.post(`/favorites/${goodsId}`)

/** I14 取消收藏。 */
export const unfavoriteGoods = (goodsId) => request.delete(`/favorites/${goodsId}`)

/** I15 本人收藏列表。 */
export const getFavorites = (params) => request.get('/favorites', { params })

/** I16 商品留言列表（匿名可读）。 */
export const getMessages = (goodsId, params) => request.get(`/goods/${goodsId}/messages`, { params })

/** I17 发表留言；data = { content, parentId? }。 */
export const postMessage = (goodsId, data) => request.post(`/goods/${goodsId}/messages`, data)

/** I18 提交举报；data = { targetType, targetId, reason, note? }。 */
export const report = (data) => request.post('/reports', data)
