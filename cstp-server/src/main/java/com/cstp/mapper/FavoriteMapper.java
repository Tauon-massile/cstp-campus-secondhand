package com.cstp.mapper;

import com.cstp.entity.Favorite;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface FavoriteMapper {

    @Select("SELECT * FROM t_favorite WHERE user_id=#{userId} AND goods_id=#{goodsId} LIMIT 1")
    Favorite select(@Param("userId") Long userId, @Param("goodsId") Long goodsId);

    @Select("SELECT COUNT(*) FROM t_favorite WHERE goods_id=#{goodsId}")
    long countByGoods(Long goodsId);

    @Insert("INSERT INTO t_favorite (user_id, goods_id, created_at) VALUES (#{userId}, #{goodsId}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "favId")
    int insert(Favorite favorite);

    @Delete("DELETE FROM t_favorite WHERE user_id=#{userId} AND goods_id=#{goodsId}")
    int delete(@Param("userId") Long userId, @Param("goodsId") Long goodsId);

    /** 本人收藏列表：联表取商品基础信息与状态，按收藏时间倒序分页；封面由服务层批量补。 */
    @Select("SELECT f.goods_id AS goodsId, f.created_at AS favoritedAt, g.title, g.price, " +
            "g.`condition` AS cond, g.category, g.landmark, g.status, g.listed_at AS listedAt " +
            "FROM t_favorite f JOIN t_goods g ON f.goods_id = g.goods_id " +
            "WHERE f.user_id = #{userId} ORDER BY f.created_at DESC LIMIT #{offset}, #{size}")
    List<Map<String, Object>> listByUser(@Param("userId") Long userId,
                                         @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM t_favorite WHERE user_id=#{userId}")
    long countByUser(Long userId);
}
