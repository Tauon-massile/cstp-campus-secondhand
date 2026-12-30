package com.cstp.security;

import com.cstp.common.BizException;
import com.cstp.common.ErrorCode;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.constant.AdminConst;
import com.cstp.entity.User;
import com.cstp.mapper.UserMapper;
import com.cstp.service.TokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * 鉴权过滤器：解析 Authorization Bearer 令牌，经 U02 验签/过期/黑名单，
 * 通过后校验账号状态（封禁/注销拒绝访问），再把身份写入 UserContext；失败返回 1002。
 * 注册、登录、健康检查与静态资源放行。
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    private static final Set<String> WHITELIST = Set.of(
            "/api/auth/register", "/api/auth/login", "/api/health"
    );

    private final TokenService tokenService;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthFilter(TokenService tokenService, UserMapper userMapper) {
        this.tokenService = tokenService;
        this.userMapper = userMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        if (WHITELIST.contains(path) || path.startsWith("/upload/")) {
            chain.doFilter(req, resp);
            return;
        }
        // M3 浏览检索为只读接口，未登录访客可调用；写操作仍须令牌。
        // 放行前若携带有效令牌，仍解析身份写入上下文，供详情回显收藏态等个性化数据；
        // 无令牌或令牌无效一律按匿名访客处理，不阻断浏览。
        // /api/dict 为公开只读字典，同样允许匿名访问。
        if ("GET".equalsIgnoreCase(req.getMethod())
                && (path.startsWith("/api/goods") || path.startsWith("/api/dict"))) {
            String h = req.getHeader("Authorization");
            if (h != null && h.startsWith("Bearer ")) {
                try {
                    UserContext.set(resolve(h.substring(7)));
                } catch (BizException ignore) {
                    // 令牌无效/过期：保持匿名上下文。
                }
            }
            try {
                chain.doFilter(req, resp);
            } finally {
                UserContext.clear();
            }
            return;
        }
        String header = req.getHeader("Authorization");
        String token = null;
        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7);
        }
        try {
            UserContext.set(resolve(token));
            chain.doFilter(req, resp);
        } catch (BizException e) {
            writeError(resp, e);
        } finally {
            UserContext.clear();
        }
    }

    /** 验签通过后校验账号状态：封禁/注销拒绝访问。 */
    private UserContext.LoginUser resolve(String token) {
        TokenService.Claims claims = tokenService.verify(token);
        User user = userMapper.selectById(claims.userId());
        if (user == null || user.getStatus() == null || user.getStatus() != AdminConst.USER_NORMAL) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被封禁或注销，请联系管理员");
        }
        return new UserContext.LoginUser(claims.userId(), claims.role());
    }

    private void writeError(HttpServletResponse resp, BizException e) throws IOException {
        resp.setStatus(ErrorCode.httpStatus(e.getCode()));
        resp.setContentType("application/json;charset=UTF-8");
        R<Object> body = R.fail(e.getCode(), e.getMessage());
        resp.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
