package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.common.ErrorCode;
import com.cstp.entity.User;
import com.cstp.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * U01 认证服务：处理 I01 注册、I02 登录的业务校验；口令 BCrypt 哈希，令牌签发委托 U02。
 * 注册失败按字段返回 1001；登录失败统一 1002；封禁 1003。
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final List<String> emailDomains;

    /** 固定伪哈希，用于账号不存在时做同成本比较，避免按响应时间枚举账号。 */
    private static final String DUMMY_HASH = encoder().encode("cstp-dummy-password");

    private static BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    /** 内置敏感词（占位，后续可接词表文件）。 */
    private static final List<String> SENSITIVE = List.of("傻逼", " fuck", "违禁", "诈骗");
    private static final Pattern PHONE = Pattern.compile("1\\d{10}");

    public AuthService(UserMapper userMapper, TokenService tokenService,
                       @Value("${cstp.auth.email-domains:jxufe.edu.cn,stu.jxufe.edu.cn}") String emailDomainsCsv) {
        this.userMapper = userMapper;
        this.tokenService = tokenService;
        this.emailDomains = Arrays.stream(emailDomainsCsv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    /** I01 注册，返回 {token, profile}。 */
    public Map<String, Object> register(String studentNo, String email, String nickname,
                                        String password, String confirmPassword) {
        Map<String, String> errors = new HashMap<>();

        // ① 学号：长度10、全数字、首位2（全数字前提下第2-5位即年级数字）
        if (studentNo == null || !studentNo.matches("2\\d{9}")) {
            errors.put("studentNo", "学号应为10位数字，以2开头，第2至5位为年级");
        }
        // ② 邮箱格式 + 域名白名单
        String mail = email == null ? "" : email.trim();
        String domain = mail.contains("@") ? mail.substring(mail.indexOf('@') + 1).toLowerCase() : "";
        if (mail.isEmpty() || !mail.matches("^[\\w.+-]+@[\\w.-]+\\.[A-Za-z]+$") || !emailDomains.contains(domain)) {
            errors.put("email", "请使用校园邮箱注册");
        }
        // ③ 昵称 2-12 字、敏感词、不含联系方式
        if (nickname == null || nickname.trim().length() < 2 || nickname.trim().length() > 12
                || containsSensitive(nickname) || PHONE.matcher(nickname).find()) {
            errors.put("nickname", "昵称应为2至12字，不含敏感词与联系方式");
        }
        // ④ 口令 8-20 位、含字母与数字、两次一致
        if (password == null || !password.matches("^(?=.*[A-Za-z])(?=.*\\d).{8,20}$")) {
            errors.put("password", "口令应为8至20位，同时含字母与数字");
        } else if (!password.equals(confirmPassword)) {
            errors.put("confirmPassword", "两次输入的口令不一致");
        }
        // ⑤ 学号、邮箱分别查重（仅在前面格式通过时给出占用提示）
        if (!errors.containsKey("studentNo") && userMapper.selectByStudentNo(studentNo) != null) {
            errors.put("studentNo", "该学号已注册，可直接登录");
        }
        if (!errors.containsKey("email") && userMapper.selectByEmail(mail) != null) {
            errors.put("email", "该邮箱已被绑定");
        }
        if (!errors.isEmpty()) {
            throw new BizException(errors);
        }

        // ⑥ BCrypt 哈希，写入 t_user，状态正常、信用分60.00
        User user = new User();
        user.setStudentNo(studentNo.trim());
        user.setEmail(mail);
        user.setNickname(nickname.trim());
        user.setPasswordHash(encoder.encode(password));
        userMapper.insert(user);
        // 内存对象回填库默认值（角色0学生、信用分60.00）
        user.setRole(0);
        user.setCredit(new java.math.BigDecimal("60.00"));

        String token = tokenService.create(user.getUserId(), user.getRole());
        return authResult(token, user);
    }

    /** I02 登录，返回 {token, profile}。 */
    public Map<String, Object> login(String account, String password) {
        User user = null;
        if (account != null && !account.isBlank()) {
            // 先按学号精确查，未命中再按邮箱精确查
            user = userMapper.selectByStudentNo(account.trim());
            if (user == null) {
                user = userMapper.selectByEmail(account.trim());
            }
        }
        // 未查到：做一次同成本伪比对后统一返回 1002
        if (user == null) {
            encoder.matches(password == null ? "" : password, DUMMY_HASH);
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或口令错误");
        }
        if (!encoder.matches(password == null ? "" : password, user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或口令错误");
        }
        if (user.getStatus() != null && user.getStatus() != 0) {
            String msg = user.getStatus() == 2 ? "账号已注销，无法登录" : "账号已被封禁，请联系管理员申请解禁";
            throw new BizException(ErrorCode.FORBIDDEN, msg);
        }
        userMapper.updateLastLogin(user.getUserId(), LocalDateTime.now());
        String token = tokenService.create(user.getUserId(), user.getRole());
        return authResult(token, user);
    }

    private Map<String, Object> authResult(String token, User user) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("userId", user.getUserId());
        profile.put("nickname", user.getNickname());
        profile.put("avatar", user.getAvatar());
        profile.put("credit", user.getCredit());
        profile.put("role", user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("profile", profile);
        return result;
    }

    private boolean containsSensitive(String text) {
        if (text == null) return false;
        String lower = text.toLowerCase();
        return SENSITIVE.stream().anyMatch(s -> lower.contains(s.toLowerCase().trim()));
    }
}
