package com.cstp.entity;

import java.time.LocalDateTime;

/** t_token_blacklist 令牌失效清单。 */
public class TokenBlacklist {
    private Long id;
    private String tokenHash;
    private Long userId;
    private LocalDateTime invalidTime;
    private LocalDateTime expireTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDateTime getInvalidTime() { return invalidTime; }
    public void setInvalidTime(LocalDateTime invalidTime) { this.invalidTime = invalidTime; }
    public LocalDateTime getExpireTime() { return expireTime; }
    public void setExpireTime(LocalDateTime expireTime) { this.expireTime = expireTime; }
}
