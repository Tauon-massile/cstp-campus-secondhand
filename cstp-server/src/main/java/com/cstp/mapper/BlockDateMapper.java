package com.cstp.mapper;

import com.cstp.entity.BlockDate;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface BlockDateMapper {

    @Insert("INSERT IGNORE INTO t_block_date (goods_id, block_date) VALUES (#{goodsId}, #{blockDate})")
    int insert(BlockDate blockDate);

    @Select("SELECT * FROM t_block_date WHERE goods_id=#{goodsId} ORDER BY block_date")
    List<BlockDate> listByGoods(Long goodsId);

    @Delete("DELETE FROM t_block_date WHERE goods_id=#{goodsId}")
    int deleteByGoods(Long goodsId);
}
