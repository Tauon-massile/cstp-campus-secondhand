package com.cstp.util;

import java.util.List;
import java.util.Locale;

/** 内置敏感词占位表，后续可接词表文件。 */
public final class SensitiveWords {
    private static final List<String> WORDS = List.of("傻逼", "fuck", "违禁", "诈骗", "毒品", "枪支");

    private SensitiveWords() {}

    public static boolean contains(String text) {
        if (text == null) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        return WORDS.stream().anyMatch(w -> lower.contains(w.toLowerCase(Locale.ROOT)));
    }
}
