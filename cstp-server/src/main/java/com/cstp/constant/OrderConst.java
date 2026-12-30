package com.cstp.constant;

import java.util.Map;
import java.util.Set;

/** 交易模块（订单）枚举与取值范围。状态机为订单状态唯一出口，动作与状态映射集中在此。 */
public final class OrderConst {
    private OrderConst() {}

    /** 订单状态：0待确认 1待买家确认 2待面交 3已完成 4已取消 5已失效 6已关闭。 */
    public static final int ST_PENDING_CONFIRM = 0;
    public static final int ST_PENDING_BUYER = 1;
    public static final int ST_READY_MEET = 2;
    public static final int ST_COMPLETED = 3;
    public static final int ST_CANCELLED = 4;
    public static final int ST_EXPIRED = 5;
    public static final int ST_CLOSED = 6;

    /** 终态：不再迁出。 */
    public static final Set<Integer> TERMINAL = Set.of(ST_COMPLETED, ST_CANCELLED, ST_EXPIRED, ST_CLOSED);

    public static final Map<Integer, String> STATUS_NAMES = Map.of(
            ST_PENDING_CONFIRM, "待确认", ST_PENDING_BUYER, "待买家确认", ST_READY_MEET, "待面交",
            ST_COMPLETED, "已完成", ST_CANCELLED, "已取消", ST_EXPIRED, "已失效", ST_CLOSED, "已关闭");

    /** 关闭原因：1卖家未响应 2买家未响应 3面交未达成 4卖家拒绝 5买家取消 6管理员处置 7商品已被他人预订。 */
    public static final int REASON_SELLER_NO_RESPONSE = 1;
    public static final int REASON_BUYER_NO_RESPONSE = 2;
    public static final int REASON_MEET_UNREACHED = 3;
    public static final int REASON_SELLER_REJECT = 4;
    public static final int REASON_BUYER_CANCEL = 5;
    public static final int REASON_ADMIN = 6;
    public static final int REASON_GOODS_TAKEN = 7;

    public static final Map<Integer, String> CLOSE_REASON_NAMES = Map.of(
            REASON_SELLER_NO_RESPONSE, "卖家未响应", REASON_BUYER_NO_RESPONSE, "买家未响应",
            REASON_MEET_UNREACHED, "面交未达成", REASON_SELLER_REJECT, "卖家拒绝",
            REASON_BUYER_CANCEL, "买家取消", REASON_ADMIN, "管理员处置",
            REASON_GOODS_TAKEN, "商品已被他人预订");

    /** 订单动作。 */
    public static final String ACT_SELLER_ACCEPT = "accept";
    public static final String ACT_SELLER_REJECT = "reject";
    public static final String ACT_SELLER_CHANGE = "change";
    public static final String ACT_BUYER_CONFIRM = "confirm";
    public static final String ACT_BUYER_CANCEL = "cancel";
    public static final String ACT_BUYER_REJECT_CHANGE = "rejectChange";
    public static final String ACT_FINISH = "finish";
    public static final String ACT_UNREACHED = "unreach";

    /** 变更日志类型：1改约 2关闭/取消。 */
    public static final int LOG_CHANGE = 1;
    public static final int LOG_CLOSE = 2;

    /** 备注上限 100 字；改约全流程限 1 次。 */
    public static final int REMARK_MAX_LEN = 100;
    public static final int MAX_CHANGE_TIMES = 1;
    /** 列表每页条数。 */
    public static final int PAGE_SIZE = 20;

    /** 超时阈值：待确认/待买家确认 24 小时；待面交 7 天。 */
    public static final long RESPONSE_TIMEOUT_HOURS = 24;
    public static final long MEET_TIMEOUT_DAYS = 7;
}
