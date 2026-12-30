package com.cstp.constant;

import java.util.Map;
import java.util.Set;

/** 商品相关枚举与取值范围（字典未建前以代码常量维护，M7 后台接 t_dict）。 */
public final class GoodsConst {
    private GoodsConst() {}

    /** 商品状态：0在售 1已售出 2已下架 3已过期 4已预订（锁货中，有未完结订单）。 */
    public static final int STATUS_ON_SALE = 0;
    public static final int STATUS_SOLD = 1;
    public static final int STATUS_OFF_SHELF = 2;
    public static final int STATUS_EXPIRED = 3;
    public static final int STATUS_LOCKED = 4;

    /** 成色 1全新 2九成新 3七成新 4五成新 5五成新以下。 */
    public static final Set<Integer> CONDITIONS = Set.of(1, 2, 3, 4, 5);
    public static final Map<Integer, String> CONDITION_NAMES = Map.of(
            1, "全新", 2, "九成新", 3, "七成新", 4, "五成新", 5, "五成新以下");

    /** 分类 1教材书籍 2电子产品 3生活用品 4衣物鞋包 5运动户外 6其他。 */
    public static final Set<Integer> CATEGORIES = Set.of(1, 2, 3, 4, 5, 6);
    public static final Map<Integer, String> CATEGORY_NAMES = Map.of(
            1, "教材书籍", 2, "电子产品", 3, "生活用品", 4, "衣物鞋包", 5, "运动户外", 6, "其他");

    /** 星期类型 1工作日 2周末 3每天。 */
    public static final Set<Integer> WEEKDAY_TYPES = Set.of(1, 2, 3);

    /** 面交地标 P01-P08。 */
    public static final Set<String> LANDMARKS = Set.of(
            "P01", "P02", "P03", "P04", "P05", "P06", "P07", "P08");

    /** 下架来源：0 卖家主动 1 管理员强制（管理员下架不可重新上架）。 */
    public static final int OFFLINE_SOURCE_SELLER = 0;
    public static final int OFFLINE_SOURCE_ADMIN = 1;

    public static final int MAX_IMAGES = 5;
    public static final int MAX_SLOTS = 3;
    public static final int MAX_BLOCK_DATES = 10;
    public static final int BOOK_WINDOW_DAYS = 14;
}
