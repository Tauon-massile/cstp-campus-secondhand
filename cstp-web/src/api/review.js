import request from './request'

/** I25 提交评价；data = { orderId, rating(1-5), content? }。成功后触发信用分重算。 */
export const submitReview = (data) => request.post('/reviews', data)

/** I26 评价列表；params = { revieweeId, page }。返回 { list, total, page, totalPages }。 */
export const getReviews = (params) => request.get('/reviews', { params })
