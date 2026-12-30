package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.common.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;

/**
 * U02 令牌服务：自研 HS256 三段式 JWT（header.payload.signature），无状态、固定 2 小时绝对有效期。
 * 验签 -> 判过期 -> 查 U04 失效清单 -> 解析身份，任一失败返回 1002。
 */
@Service
public class TokenService {

    private final String secret;
    private final long expireSeconds;
    private final TokenBlacklistService blacklist;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TokenService(
            @Value("${cstp.jwt.secret:}") String secret,
            @Value("${cstp.jwt.expire-hours:2}") long expireHours,
            TokenBlacklistService blacklist) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT 密钥缺失（cstp.jwt.secret），拒绝启动");
        }
        this.secret = secret;
        this.expireSeconds = expireHours * 3600;
        this.blacklist = blacklist;
    }

    /** 解析结果：身份与原到期时间（供退出写清单）。 */
    public record Claims(Long userId, Integer role, long expEpoch) {}

    /** 签发 2 小时令牌。 */
    public String create(Long userId, Integer role) {
        long exp = Instant.now().getEpochSecond() + expireSeconds;
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"uid\":" + userId + ",\"role\":" + role + ",\"exp\":" + exp + "}");
        String signingInput = header + "." + payload;
        String signature = hmacSha256(signingInput);
        return signingInput + "." + signature;
    }

    /** 校验令牌并返回身份；失败抛 1002。 */
    public Claims verify(String token) {
        if (token == null || token.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "未登录，请先登录");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        String header = parts[0], payload = parts[1], signature = parts[2];
        // ② 以配置密钥 HMAC 重算签名，恒定时间比较
        String expected = hmacSha256(header + "." + payload);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        // 解码 payload 并取字段
        JsonNode node;
        try {
            String json = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
            node = objectMapper.readTree(json);
        } catch (Exception e) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        long exp = node.path("exp").asLong(0);
        // ③ 判过期
        if (Instant.now().getEpochSecond() >= exp) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }
        // ④ 完整令牌 SHA-256 摘要查失效清单，命中即拒
        if (blacklist.contains(sha256Hex(token))) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        return new Claims(node.path("uid").asLong(), node.path("role").asInt(), exp);
    }

    /** 完整令牌的 SHA-256 十六进制摘要，作为清单入库键。 */
    public String digest(String token) {
        return sha256Hex(token);
    }

    public LocalDateTime expToLocalDateTime(long expEpoch) {
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(expEpoch), ZoneId.systemDefault());
    }

    private String hmacSha256(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
            return base64Url(raw);
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名计算失败", e);
        }
    }

    private static String base64Url(String text) {
        return base64Url(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String base64Url(byte[] raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] raw = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : raw) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("摘要计算失败", e);
        }
    }
}
