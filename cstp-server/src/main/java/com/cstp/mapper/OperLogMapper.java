package com.cstp.mapper;

import com.cstp.entity.OperLog;
import org.apache.ibatis.annotations.*;

/** t_oper_log 后台操作日志追加写；不设对外分页查询接口。 */
@Mapper
public interface OperLogMapper {

    @Insert("INSERT INTO t_oper_log (operator_id, action, target, result, created_at) " +
            "VALUES (#{operatorId}, #{action}, #{target}, #{result}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "logId")
    int insert(OperLog log);
}
