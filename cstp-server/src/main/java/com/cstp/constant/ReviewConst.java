package com.cstp.constant;

/** 评价模块（U19/U20）枚举与取值范围。 */
public final class ReviewConst {
    private ReviewConst() {}

    /** 评分区间 1 至 5 整数，不允许半步与小数。 */
    public static final int RATING_MIN = 1;
    public static final int RATING_MAX = 5;

    /** 评价内容上限 200 字（库表余量 300）。 */
    public static final int CONTENT_MAX_LEN = 200;

    /** 评价窗口：订单完成后 7 天内。 */
    public static final int WINDOW_DAYS = 7;

    /** 列表每页条数。 */
    public static final int PAGE_SIZE = 20;

    /** 无评分时信用分基线（百分制，两位小数），不折算为 0。 */
    public static final String DEFAULT_CREDIT = "60.00";
}
