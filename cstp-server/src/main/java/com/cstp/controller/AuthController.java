package com.cstp.controller;

import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.AuthService;
import com.cstp.service.TokenBlacklistService;
import com.cstp.service.TokenService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** I01 注册、I02 登录、I03 退出。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;
    private final TokenBlacklistService blacklist;

    public AuthController(AuthService authService, TokenService tokenService,
                          TokenBlacklistService blacklist) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.blacklist = blacklist;
    }

    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return R.ok(authService.register(
                body.get("studentNo"), body.get("email"), body.get("nickname"),
                body.get("password"), body.get("confirmPassword")));
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return R.ok(authService.login(body.get("account"), body.get("password")));
    }

    /** I03 退出：将当前令牌摘要写入失效清单。 */
    @PostMapping("/logout")
    public R<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = authHeader != null && authHeader.startsWith("Bearer ")
                ? authHeader.substring(7) : null;
        TokenService.Claims claims = tokenService.verify(token);
        blacklist.add(tokenService.digest(token), claims.userId(),
                tokenService.expToLocalDateTime(claims.expEpoch()));
        UserContext.clear();
        return R.ok(null);
    }
}
