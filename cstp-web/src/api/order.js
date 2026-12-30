import request from './request'

/** I19 下单；data = { goodsId, meetDate, slotSeq, remark? }。 */
export const createOrder = (data) => request.post('/orders', data)

/** I20 订单列表；params = { role: buyer|seller, status?, page }。 */
export const getOrders = (params) => request.get('/orders', { params })

/** I21 订单详情。 */
export const getOrderDetail = (id) => request.get(`/orders/${id}`)

/** I22 卖家响应；data = { action: accept|reject|change, meetDate?, slotSeq? }。 */
export const respondOrder = (id, data) => request.post(`/orders/${id}/respond`, data)

/** I23 买家动作；data = { action: confirm|rejectChange|cancel }。 */
export const confirmOrder = (id, data) => request.post(`/orders/${id}/confirm`, data)

/** I24 待面交动作；data = { action: finish|unreach }。 */
export const finishOrder = (id, data) => request.post(`/orders/${id}/finish`, data)
