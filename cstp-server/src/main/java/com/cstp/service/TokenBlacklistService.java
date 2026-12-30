package com.cstp.service;

import com.cstp.entity.TokenBlacklist;
import com.cstp.mapper.TokenBlacklistMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** U04 令牌失效清单：写入作废记录、按摘要查询命中、清理已过期条目。 */
@Service
public class TokenBlacklistService {

    private final TokenBlacklistMapper mapper;

    public TokenBlacklistService(TokenBlacklistMapper mapper) {
        this.mapper = mapper;
    }

    public void add(String tokenHash, Long userId, LocalDateTime expireTime) {
        TokenBlacklist row = new TokenBlacklist();
        row.setTokenHash(tokenHash);
        row.setUserId(userId);
        row.setInvalidTime(LocalDateTime.now());
        row.setExpireTime(expireTime);
        mapper.insert(row);
    }

    public boolean contains(String tokenHash) {
        return mapper.countByHash(tokenHash) > 0;
    }

    public int cleanExpired() {
        return mapper.deleteExpired(LocalDateTime.now());
    }
}
