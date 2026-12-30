package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.OrderConst;
import com.cstp.constant.ReviewConst;
import com.cstp.entity.Order;
import com.cstp.entity.Review;
import com.cstp.mapper.OrderMapper;
import com.cstp.mapper.ReviewMapper;
import com.cstp.util.ContactMask;
import com.cstp.util.SensitiveWords;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U19 评价服务（UC13）：交易互评写入。
 * 校验顺序固定：身份 → 已完成状态 → 7 天窗口 → 唯一性 → 评分与内容校验，最后写入 t_review。
 * 评价写入与 U20 信用分重算不在同一事务；写入成功后由接口层触发重算，不等待其完成。
 * 评价不可修改：唯一索引 (订单, 被评人) 插入即锁死组合。
 */
@Service
public class ReviewService {

    private final OrderMapper orderMapper;
    private final ReviewMapper reviewMapper;

    public ReviewService(OrderMapper orderMapper, ReviewMapper reviewMapper) {
        this.orderMapper = orderMapper;
        this.reviewMapper = reviewMapper;
    }

    /** I25 提交评价。返回评价编号与提示；被评人为交易另一方。 */
    @Transactional
    public Map<String, Object> submit(Long userId, Long orderId, Integer rating, String content) {
        if (orderId == null) throw BizException.field("orderId", "订单号不能为空");
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BizException(1001, "订单不存在");

        // 身份：仅买卖双方可评价。
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) throw new BizException(1003, "无权评价该订单");

        // ① 仅已完成订单可评价。
        if (order.getStatus() != OrderConst.ST_COMPLETED) {
            throw new BizException(1004, "仅已完成的订单可评价");
        }

        // ② 完成后 7 天窗口内，超期拒绝。
        LocalDateTime finishedAt = order.getFinishedAt();
        LocalDateTime deadline = finishedAt == null ? null : finishedAt.plusDays(ReviewConst.WINDOW_DAYS);
        if (deadline == null || LocalDateTime.now().isAfter(deadline)) {
            throw new BizException(1004, "评价已超过 " + ReviewConst.WINDOW_DAYS + " 天窗口");
        }

        // 被评人 = 交易另一方。
        Long revieweeId = isBuyer ? order.getSellerId() : order.getBuyerId();

        // ③ 唯一性：订单加被评人，每单每方一次（唯一索引兜底）。
        if (reviewMapper.selectByOrderAndReviewee(orderId, revieweeId) != null) {
            throw new BizException(1004, "您已评价过该交易方，不可重复评价");
        }

        // ④ 评分 1 至 5 整数；内容长度与敏感词校验。
        if (rating == null || rating < ReviewConst.RATING_MIN || rating > ReviewConst.RATING_MAX) {
            throw BizException.field("rating", "评分须为 1 至 5 的整数");
        }
        String text = content == null ? "" : content.trim();
        if (text.length() > ReviewConst.CONTENT_MAX_LEN) {
            throw BizException.field("content", "评价内容至多" + ReviewConst.CONTENT_MAX_LEN + "字");
        }
        if (SensitiveWords.contains(text)) {
            throw BizException.field("content", "评价内容包含违规词汇，请修改后提交");
        }
        // 联系方式入库前屏蔽。
        text = ContactMask.mask(text).text();

        Review review = new Review();
        review.setOrderId(orderId);
        review.setReviewerId(userId);
        review.setRevieweeId(revieweeId);
        review.setRating(rating);
        review.setContent(text);
        reviewMapper.insert(review);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reviewId", review.getReviewId());
        result.put("revieweeId", revieweeId);
        result.put("message", "评价提交成功");
        return result;
    }

    /** I26 评价列表：按被评人与时间倒序分页；无评价返回空列表，不显示 0 分。 */
    public Map<String, Object> list(Long revieweeId, Integer page) {
        if (revieweeId == null) throw BizException.field("revieweeId", "被评人不能为空");
        int pageNo = page == null || page < 1 ? 1 : page;
        int offset = (pageNo - 1) * ReviewConst.PAGE_SIZE;

        List<Map<String, Object>> rows = reviewMapper.listByReviewee(revieweeId, offset, ReviewConst.PAGE_SIZE);
        long total = reviewMapper.countByReviewee(revieweeId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", rows);
        result.put("total", total);
        result.put("page", pageNo);
        result.put("totalPages", (int) Math.ceil(total * 1.0 / ReviewConst.PAGE_SIZE));
        return result;
    }

    /** 供前端判断当前用户对某订单另一方是否已评价（评价入口置灰）。 */
    public boolean hasReviewed(Long orderId, Long revieweeId) {
        return reviewMapper.selectByOrderAndReviewee(orderId, revieweeId) != null;
    }
}
