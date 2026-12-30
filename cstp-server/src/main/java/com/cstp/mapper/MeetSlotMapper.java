package com.cstp.mapper;

import com.cstp.entity.MeetSlot;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MeetSlotMapper {

    @Insert("INSERT INTO t_meet_slot (goods_id, weekday_type, start_time, end_time, seq) " +
            "VALUES (#{goodsId}, #{weekdayType}, #{startTime}, #{endTime}, #{seq})")
    int insert(MeetSlot slot);

    @Select("SELECT * FROM t_meet_slot WHERE goods_id=#{goodsId} ORDER BY seq")
    List<MeetSlot> listByGoods(Long goodsId);

    @Delete("DELETE FROM t_meet_slot WHERE goods_id=#{goodsId}")
    int deleteByGoods(Long goodsId);
}
