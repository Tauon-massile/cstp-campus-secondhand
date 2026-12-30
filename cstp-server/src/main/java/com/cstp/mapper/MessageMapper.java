package com.cstp.mapper;

import com.cstp.entity.Message;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface MessageMapper {

    @Insert("INSERT INTO t_message (goods_id, user_id, content, parent_id, created_at) " +
            "VALUES (#{goodsId}, #{userId}, #{content}, #{parentId}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "msgId")
    int insert(Message message);

    @Select("SELECT * FROM t_message WHERE msg_id=#{msgId} LIMIT 1")
    Message selectById(Long msgId);

    /** 列表联表取留言人昵称与头像，按时间正序分页。 */
    @Select("SELECT m.msg_id AS msgId, m.goods_id AS goodsId, m.user_id AS userId, m.content, " +
            "m.parent_id AS parentId, m.created_at AS createdAt, u.nickname, u.avatar " +
            "FROM t_message m LEFT JOIN t_user u ON m.user_id = u.user_id " +
            "WHERE m.goods_id=#{goodsId} ORDER BY m.created_at ASC LIMIT #{offset}, #{size}")
    List<Map<String, Object>> listByGoods(@Param("goodsId") Long goodsId,
                                          @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM t_message WHERE goods_id=#{goodsId}")
    long countByGoods(Long goodsId);

    /** 频率计数：同用户同商品在 since 之后的留言条数。 */
    @Select("SELECT COUNT(*) FROM t_message WHERE goods_id=#{goodsId} AND user_id=#{userId} AND created_at >= #{since}")
    long countRecent(@Param("userId") Long userId, @Param("goodsId") Long goodsId, @Param("since") LocalDateTime since);
}
