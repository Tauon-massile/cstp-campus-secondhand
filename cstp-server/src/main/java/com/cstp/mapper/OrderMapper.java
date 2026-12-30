package com.cstp.mapper;

import com.cstp.entity.Order;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO t_order (buyer_id, seller_id, goods_id, meet_date, slot_seq, landmark, " +
            "status, remark, change_count, created_at) " +
            "VALUES (#{buyerId}, #{sellerId}, #{goodsId}, #{meetDate}, #{slotSeq}, #{landmark}, " +
            "#{status}, #{remark}, #{changeCount}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "orderId")
    int insert(Order order);

    @Select("SELECT * FROM t_order WHERE order_id=#{id} LIMIT 1")
    Order selectById(Long id);

    /** 该买家对该商品的未完结订单计数（非终态）。 */
    @Select("SELECT COUNT(*) FROM t_order WHERE buyer_id=#{buyerId} AND goods_id=#{goodsId} AND status IN (0,1,2)")
    long countActiveByBuyerGoods(@Param("buyerId") Long buyerId, @Param("goodsId") Long goodsId);

    /** 该买家对该商品的最近一笔未完结订单（供 2006 跳转）。 */
    @Select("SELECT * FROM t_order WHERE buyer_id=#{buyerId} AND goods_id=#{goodsId} AND status IN (0,1,2) ORDER BY order_id DESC LIMIT 1")
    Order findActiveByBuyerGoods(@Param("buyerId") Long buyerId, @Param("goodsId") Long goodsId);

    /** 某商品的未完结订单计数（删除/下架前检查用）。 */
    @Select("SELECT COUNT(*) FROM t_order WHERE goods_id=#{goodsId} AND status IN (0,1,2)")
    long countActiveByGoods(Long goodsId);

    /** 卖家已完成（成交）订单计数，用于商品详情与资料页成交次数展示。 */
    @Select("SELECT COUNT(*) FROM t_order WHERE seller_id=#{sellerId} AND status=3")
    long countCompletedBySeller(Long sellerId);

    /** 按角色（买家/卖家）与状态过滤分页；status 为空取全部。联表取商品基础信息。 */
    @Select("<script>" +
            "SELECT o.order_id AS orderId, o.buyer_id AS buyerId, o.seller_id AS sellerId, o.goods_id AS goodsId, " +
            "o.meet_date AS meetDate, o.slot_seq AS slotSeq, o.landmark, o.status, o.close_reason AS closeReason, " +
            "o.remark, o.change_count AS changeCount, o.created_at AS createdAt, " +
            "o.seller_respond_at AS sellerRespondAt, o.buyer_confirm_at AS buyerConfirmAt, " +
            "o.finished_at AS finishedAt, o.closed_at AS closedAt, " +
            "g.title, g.price, g.`condition` AS cond, g.category, g.landmark AS goodsLandmark, g.status AS goodsStatus " +
            "FROM t_order o JOIN t_goods g ON o.goods_id = g.goods_id " +
            "WHERE o.${roleColumn}=#{userId} " +
            "<if test='status != null'> AND o.status=#{status}</if>" +
            " ORDER BY o.created_at DESC LIMIT #{offset}, #{size}" +
            "</script>")
    List<Map<String, Object>> listByUser(@Param("userId") Long userId, @Param("roleColumn") String roleColumn,
                                         @Param("status") Integer status, @Param("offset") int offset, @Param("size") int size);

    @Select("<script>" +
            "SELECT COUNT(*) FROM t_order o WHERE o.${roleColumn}=#{userId} " +
            "<if test='status != null'> AND o.status=#{status}</if>" +
            "</script>")
    long countByUser(@Param("userId") Long userId, @Param("roleColumn") String roleColumn, @Param("status") Integer status);

    /** 状态机条件更新：WHERE 含当前状态，影响行数 0 即已被对方并发处置。 */
    @Update("UPDATE t_order SET status=#{order.status}, close_reason=#{order.closeReason}, " +
            "meet_date=#{order.meetDate}, slot_seq=#{order.slotSeq}, " +
            "seller_respond_at=#{order.sellerRespondAt}, buyer_confirm_at=#{order.buyerConfirmAt}, " +
            "finished_at=#{order.finishedAt}, closed_at=#{order.closedAt}, change_count=#{order.changeCount} " +
            "WHERE order_id=#{order.orderId} AND status=#{fromStatus}")
    int transition(@Param("order") Order order, @Param("fromStatus") int fromStatus);

    /** 某商品的未完结订单列表（管理员处置下架时逐笔关闭）。 */
    @Select("SELECT * FROM t_order WHERE goods_id=#{goodsId} AND status IN (0,1,2) ORDER BY order_id")
    List<Order> listActiveByGoods(Long goodsId);

    /** 指定时间以来已完成成交订单计数（U22 成交量统计，只读）。 */
    @Select("SELECT COUNT(*) FROM t_order WHERE status=3 AND finished_at >= #{since}")
    long countCompletedSince(LocalDateTime since);

    /** 待确认超 24 小时（卖家未响应）。 */
    @Select("SELECT * FROM t_order WHERE status=0 AND created_at < #{threshold}")
    List<Order> listTimeoutPendingConfirm(LocalDateTime threshold);

    /** 待买家确认超 24 小时（买家未响应；进入该态时间取卖家响应时间）。 */
    @Select("SELECT * FROM t_order WHERE status=1 AND seller_respond_at < #{threshold}")
    List<Order> listTimeoutPendingBuyer(LocalDateTime threshold);

    /** 待面交满 7 天（面交未达成；进入该态时间取买家确认时间）。 */
    @Select("SELECT * FROM t_order WHERE status=2 AND buyer_confirm_at < #{threshold}")
    List<Order> listTimeoutReadyMeet(LocalDateTime threshold);
}
