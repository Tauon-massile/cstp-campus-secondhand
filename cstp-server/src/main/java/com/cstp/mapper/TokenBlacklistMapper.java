package com.cstp.mapper;

import com.cstp.entity.TokenBlacklist;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;

@Mapper
public interface TokenBlacklistMapper {

    @Insert("INSERT INTO t_token_blacklist (token_hash, user_id, invalid_time, expire_time) " +
            "VALUES (#{tokenHash}, #{userId}, #{invalidTime}, #{expireTime})")
    int insert(TokenBlacklist row);

    @Select("SELECT COUNT(*) FROM t_token_blacklist WHERE token_hash = #{hash}")
    int countByHash(String hash);

    @Delete("DELETE FROM t_token_blacklist WHERE expire_time < #{now}")
    int deleteExpired(LocalDateTime now);
}
