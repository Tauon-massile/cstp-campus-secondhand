package com.cstp.common;

/** 错误码（需求表22）。 */
public final class ErrorCode {
    public static final int OK = 0;
    /** 字段校验失败 400 */
    public static final int FIELD_ERROR = 1001;
    /** 未登录或令牌失效 401 */
    public static final int UNAUTHORIZED = 1002;
    /** 越权操作 403（含封禁拒绝登录） */
    public static final int FORBIDDEN = 1003;
    /** 业务规则不允许 422 */
    public static final int BUSINESS = 1004;
    /** 同一对象重复举报 409 */
    public static final int REPORT_DUPLICATE = 3001;
    /** 留言或举报提交过于频繁 429 */
    public static final int RATE_LIMIT = 3002;
    /** 商品已被他人预订（锁货失败）409 */
    public static final int ORDER_CONFLICT = 2001;
    /** 商品已不在售或已售出 422 */
    public static final int NOT_ON_SALE = 2002;
    /** 日期不在可预约窗口内 422 */
    public static final int DATE_OUT_OF_WINDOW = 2003;
    /** 日期在卖家排除列表内 422 */
    public static final int DATE_BLOCKED = 2004;
    /** 时段与所选日期星期类型不匹配 422 */
    public static final int SLOT_MISMATCH = 2005;
    /** 买家对该商品已有未完结订单 422 */
    public static final int ACTIVE_ORDER_EXISTS = 2006;
    /** 商品已超过可预约期 422 */
    public static final int GOODS_EXPIRED = 2007;
    /** 服务器内部错误 500 */
    public static final int SERVER_ERROR = 4001;
    /** 配置缺失（如 JWT 密钥），拒绝启动 500 */
    public static final int CONFIG_MISSING = 5004;

    private ErrorCode() {}

    /** 错误码 -> HTTP 状态。 */
    public static int httpStatus(int code) {
        return switch (code) {
            case FIELD_ERROR -> 400;
            case UNAUTHORIZED -> 401;
            case FORBIDDEN -> 403;
            case BUSINESS, NOT_ON_SALE, DATE_OUT_OF_WINDOW, DATE_BLOCKED, SLOT_MISMATCH,
                 ACTIVE_ORDER_EXISTS, GOODS_EXPIRED -> 422;
            case REPORT_DUPLICATE, ORDER_CONFLICT -> 409;
            case RATE_LIMIT -> 429;
            case SERVER_ERROR, CONFIG_MISSING -> 500;
            default -> 200;
        };
    }
}
