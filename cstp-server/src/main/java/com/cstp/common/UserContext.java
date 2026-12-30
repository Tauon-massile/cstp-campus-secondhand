package com.cstp.common;

/** 当前登录身份的线程上下文，由鉴权过滤器写入，请求结束清理。 */
public final class UserContext {
    public record LoginUser(Long userId, Integer role) {}

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) { HOLDER.set(user); }
    public static LoginUser get() { return HOLDER.get(); }
    public static Long userId() { return HOLDER.get() == null ? null : HOLDER.get().userId(); }
    public static void clear() { HOLDER.remove(); }

    private UserContext() {}
}
