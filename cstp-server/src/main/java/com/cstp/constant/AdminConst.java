package com.cstp.constant;

/** 后台管理模块（U21/U22/U23）枚举与取值范围。 */
public final class AdminConst {
    private AdminConst() {}

    /** 角色：0 普通用户 1 管理员。 */
    public static final int ROLE_USER = 0;
    public static final int ROLE_ADMIN = 1;

    /** 账号状态：0 正常 1 封禁 2 注销。 */
    public static final int USER_NORMAL = 0;
    public static final int USER_BANNED = 1;
    public static final int USER_CLOSED = 2;

    /** 举报处置结果：pass 成立通过 / reject 驳回。 */
    public static final String RESULT_PASS = "pass";
    public static final String RESULT_REJECT = "reject";

    /** 用户处置动作：ban 封禁 / close 注销。 */
    public static final String ACT_BAN = "ban";
    public static final String ACT_CLOSE = "close";

    /** 操作日志结果：1 成功 0 失败。 */
    public static final int LOG_SUCCESS = 1;
    public static final int LOG_FAIL = 0;

    /** 字典类型。 */
    public static final String DICT_CATEGORY = "category";
    public static final String DICT_CONDITION = "condition";
    public static final String DICT_LANDMARK = "landmark";
    public static final String DICT_REPORT_REASON = "report_reason";
    public static final String DICT_CLOSE_REASON = "close_reason";
}
