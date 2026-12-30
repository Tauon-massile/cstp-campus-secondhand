package com.cstp.mapper;

import com.cstp.entity.Review;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReviewMapper {

    @Insert("INSERT INTO t_review (order_id, reviewer_id, reviewee_id, rating, content, created_at) " +
            "VALUES (#{orderId}, #{reviewerId}, #{revieweeId}, #{rating}, #{content}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "reviewId")
    int insert(Review review);

    /** 订单加被评人：唯一性兜底，每单每方一次。 */
    @Select("SELECT * FROM t_review WHERE order_id=#{orderId} AND reviewee_id=#{revieweeId} LIMIT 1")
    Review selectByOrderAndReviewee(@Param("orderId") Long orderId, @Param("revieweeId") Long revieweeId);

    /** 评价列表：按被评人、时间倒序分页，联表取评价人昵称与头像。 */
    @Select("SELECT r.review_id AS reviewId, r.order_id AS orderId, r.reviewer_id AS reviewerId, " +
            "r.reviewee_id AS revieweeId, r.rating, r.content, r.created_at AS createdAt, " +
            "u.nickname, u.avatar " +
            "FROM t_review r LEFT JOIN t_user u ON r.reviewer_id = u.user_id " +
            "WHERE r.reviewee_id=#{revieweeId} ORDER BY r.created_at DESC, r.review_id DESC " +
            "LIMIT #{offset}, #{size}")
    List<Map<String, Object>> listByReviewee(@Param("revieweeId") Long revieweeId,
                                             @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM t_review WHERE reviewee_id=#{revieweeId}")
    long countByReviewee(Long revieweeId);

    /** 取被评人收到的全部评分，供 U20 算术平均。 */
    @Select("SELECT rating FROM t_review WHERE reviewee_id=#{revieweeId}")
    List<Integer> listRatings(Long revieweeId);
}
