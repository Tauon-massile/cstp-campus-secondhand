package com.cstp.constant;

import java.util.Map;
import java.util.Set;

/** 互动模块（收藏/留言/举报）枚举与取值范围，举报原因待 M7 接 t_dict。 */
public final class InteractionConst {
    private InteractionConst() {}

    /** 举报对象类型：1商品 2用户。 */
    public static final int TARGET_GOODS = 1;
    public static final int TARGET_USER = 2;
    public static final Set<Integer> TARGET_TYPES = Set.of(TARGET_GOODS, TARGET_USER);

    /** 举报原因 1-6（字典未建前代码占位）。 */
    public static final Set<Integer> REPORT_REASONS = Set.of(1, 2, 3, 4, 5, 6);
    public static final Map<Integer, String> REASON_NAMES = Map.of(
            1, "禁售违禁物品", 2, "虚假描述或货不对板", 3, "诈骗或诱导脱离平台",
            4, "违规联系方式或广告", 5, "不良或侵权内容", 6, "其他");

    /** 举报状态：0待处理 1已通过 2已驳回，处置由 U21 完成。 */
    public static final int REPORT_PENDING = 0;
    public static final int REPORT_PASSED = 1;
    public static final int REPORT_REJECTED = 2;

    /** 留言长度上限 300 字；举报说明上限 200 字。 */
    public static final int MESSAGE_MAX_LEN = 300;
    public static final int REPORT_NOTE_MAX_LEN = 200;

    /** 同用户同商品每分钟留言上限。 */
    public static final int MESSAGE_PER_MINUTE = 3;

    /** 收藏/留言列表每页条数。 */
    public static final int PAGE_SIZE = 20;
}
