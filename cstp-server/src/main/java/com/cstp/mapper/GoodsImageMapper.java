package com.cstp.mapper;

import com.cstp.entity.GoodsImage;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface GoodsImageMapper {

    @Insert("INSERT INTO t_goods_image (goods_id, path, seq) VALUES (#{goodsId}, #{path}, #{seq})")
    int insert(GoodsImage image);

    @Select("SELECT * FROM t_goods_image WHERE goods_id=#{goodsId} ORDER BY seq")
    List<GoodsImage> listByGoods(Long goodsId);

    /** 批量取各商品首图（seq=1），供列表卡片填充，避免 N+1。 */
    @Select("<script>SELECT goods_id, path FROM t_goods_image WHERE seq=1 AND goods_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<GoodsImage> listFirstByGoodsIds(@Param("ids") List<Long> ids);

    @Delete("DELETE FROM t_goods_image WHERE goods_id=#{goodsId}")
    int deleteByGoods(Long goodsId);
}
