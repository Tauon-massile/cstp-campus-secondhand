package com.cstp.mapper;

import com.cstp.entity.OrderMeetLog;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OrderMeetLogMapper {

    @Insert("INSERT INTO t_order_meet_log (order_id, change_type, before_value, after_value, created_at) " +
            "VALUES (#{orderId}, #{changeType}, #{beforeValue}, #{afterValue}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "logId")
    int insert(OrderMeetLog log);

    @Select("SELECT * FROM t_order_meet_log WHERE order_id=#{orderId} ORDER BY created_at ASC")
    List<OrderMeetLog> listByOrder(Long orderId);
}
