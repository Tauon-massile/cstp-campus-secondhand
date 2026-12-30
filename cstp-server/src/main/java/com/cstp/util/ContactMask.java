package com.cstp.util;

import java.util.regex.Pattern;

/**
 * 联系方式屏蔽：识别手机号、邮箱、微信号/QQ号等联系方式模式，替换为星号后入库。
 * 仅屏蔽联系方式，不做内容审核；入库内容即屏蔽后文本，不另存原文。
 */
public final class ContactMask {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.-]+");
    private static final Pattern ACCOUNT = Pattern.compile(
            "(?:微信|vx|VX|weixin|wechat|WeChat|QQ|扣扣|qQ)\\s*[:：]?\\s*[A-Za-z0-9_-]{5,20}");

    private ContactMask() {}

    /** 屏蔽结果：masked 为屏蔽后文本，changed 表示是否命中并替换过。 */
    public record Result(String text, boolean changed) {}

    public static Result mask(String raw) {
        if (raw == null || raw.isBlank()) return new Result(raw == null ? "" : raw, false);
        String text = raw;
        String before = text;
        text = EMAIL.matcher(text).replaceAll("***");
        text = ACCOUNT.matcher(text).replaceAll("***");
        text = PHONE.matcher(text).replaceAll("***");
        return new Result(text, !before.equals(text));
    }
}
