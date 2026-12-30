package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.common.ErrorCode;
import com.cstp.constant.AdminConst;
import com.cstp.constant.GoodsConst;
import com.cstp.constant.OrderConst;
import com.cstp.entity.*;
import com.cstp.mapper.*;
import com.cstp.util.ContactMask;
import com.cstp.constant.ReviewConst;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * U15 下单服务（UC11）：六项顺序校验、版本号条件锁货与建单，以及订单列表、详情查询。
 * 校验顺序固定：业务规则在前、并发控制在最后；锁货与建单在同一事务内同成同败。
 */
@Service
public class OrderCreateService {

    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final MeetSlotMapper slotMapper;
    private final BlockDateMapper blockDateMapper;
    private final UserMapper userMapper;
    private final GoodsImageMapper imageMapper;
    private final OrderMeetLogMapper meetLogMapper;
    private final CandidateDateService candidateDateService;
    private final ReviewMapper reviewMapper;
    private final DictLogService dictLogService;

    public OrderCreateService(OrderMapper orderMapper, GoodsMapper goodsMapper, MeetSlotMapper slotMapper,
                              BlockDateMapper blockDateMapper, UserMapper userMapper, GoodsImageMapper imageMapper,
                              OrderMeetLogMapper meetLogMapper, CandidateDateService candidateDateService,
                              ReviewMapper reviewMapper, DictLogService dictLogService) {
        this.orderMapper = orderMapper;
        this.goodsMapper = goodsMapper;
        this.slotMapper = slotMapper;
        this.blockDateMapper = blockDateMapper;
        this.userMapper = userMapper;
        this.imageMapper = imageMapper;
        this.meetLogMapper = meetLogMapper;
        this.candidateDateService = candidateDateService;
        this.reviewMapper = reviewMapper;
        this.dictLogService = dictLogService;
    }

    /** I19 下单：入参商品编号、候选日期、时段序号、备注。返回订单号与待确认状态。 */
    @Transactional
    public Map<String, Object> create(Long buyerId, Long goodsId, LocalDate meetDate, Integer slotSeq, String remark) {
        if (goodsId == null) throw BizException.field("goodsId", "商品编号不能为空");
        if (meetDate == null) throw BizException.field("meetDate", "请选择面交日期");
        if (slotSeq == null) throw BizException.field("slotSeq", "请选择面交时段");

        Goods g = goodsMapper.selectById(goodsId);
        if (g == null) throw new BizException(1001, "商品不存在或已被删除");

        // 卖家不得预约自己发布的商品：否则买卖双方同一人，可自行确认、自行完成并自评。
        if (buyerId.equals(g.getSeller())) {
            throw new BizException(ErrorCode.BUSINESS, "不能预约自己发布的商品");
        }

        // ① 商品在售：已过期先判 2007，已被预订判 2001 冲突，其余不在售/已售出判 2002，命中即停。
        if (g.getStatus() == GoodsConst.STATUS_EXPIRED) {
            throw new BizException(ErrorCode.GOODS_EXPIRED, "商品已超过可预约期，请联系卖家重新上架");
        }
        if (g.getStatus() == GoodsConst.STATUS_LOCKED) {
            throw new BizException(ErrorCode.ORDER_CONFLICT, "商品已被他人预订，请刷新后重试");
        }
        if (g.getStatus() != GoodsConst.STATUS_ON_SALE) {
            throw new BizException(ErrorCode.NOT_ON_SALE, "商品已不在售或已售出");
        }

        // ② 该买家对该商品无未完结订单，否则 2006 并回传已有订单号供跳转。
        Order active = orderMapper.findActiveByBuyerGoods(buyerId, goodsId);
        if (active != null) {
            throw new BizException(ErrorCode.ACTIVE_ORDER_EXISTS, "您对该商品已有未完结订单",
                    Map.of("orderId", active.getOrderId()));
        }

        // ③④⑤ 候选集合复核：排除日期、窗口/星期、时段匹配。
        Set<LocalDate> blockSet = blockDateMapper.listByGoods(goodsId).stream()
                .map(BlockDate::getBlockDate).collect(Collectors.toSet());
        if (blockSet.contains(meetDate)) {
            throw new BizException(ErrorCode.DATE_BLOCKED, "该日期在卖家排除列表内，不可预约");
        }
        List<Map<String, Object>> cands = candidateDateService.candidates(goodsId);
        boolean dateInCandidates = cands.stream()
                .anyMatch(c -> meetDate.toString().equals(String.valueOf(c.get("date"))));
        if (!dateInCandidates) {
            throw new BizException(ErrorCode.DATE_OUT_OF_WINDOW, "日期不在可预约窗口内，请重新选择");
        }
        List<MeetSlot> matched = slotMapper.listByGoods(goodsId).stream()
                .filter(s -> weekdayMatch(s.getWeekdayType(), meetDate))
                .collect(Collectors.toList());
        MeetSlot chosen = matched.stream()
                .filter(s -> slotSeq.equals(s.getSeq())).findFirst().orElse(null);
        if (chosen == null) {
            throw new BizException(ErrorCode.SLOT_MISMATCH, "所选时段与该日期不匹配");
        }

        // ⑥ 锁货：以商品编号、在售状态与当前版本号为条件，把商品置为已预订并递增版本号；影响行数 0 即并发冲突。
        int rows = goodsMapper.claimByVersion(goodsId, g.getVersion() == null ? 0 : g.getVersion());
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_CONFLICT, "商品刚被他人预订，请刷新后重试");
        }

        String cleanedRemark = remark == null ? "" : remark.trim();
        if (cleanedRemark.length() > OrderConst.REMARK_MAX_LEN) {
            throw BizException.field("remark", "备注至多100字");
        }
        cleanedRemark = ContactMask.mask(cleanedRemark).text();

        Order order = new Order();
        order.setBuyerId(buyerId);
        order.setSellerId(g.getSeller());
        order.setGoodsId(goodsId);
        order.setMeetDate(meetDate);
        order.setSlotSeq(slotSeq);
        order.setLandmark(g.getLandmark());
        order.setStatus(OrderConst.ST_PENDING_CONFIRM);
        order.setRemark(cleanedRemark);
        order.setChangeCount(0);
        order.setCreatedAt(LocalDateTime.now());
        orderMapper.insert(order);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getOrderId());
        result.put("status", order.getStatus());
        result.put("statusName", OrderConst.STATUS_NAMES.get(order.getStatus()));
        result.put("message", "下单成功，等待卖家确认");
        return result;
    }

    /** I20 订单列表：按角色（buyer/seller）与状态过滤分页。 */
    public Map<String, Object> list(Long userId, String role, Integer status, int page) {
        String roleColumn = "seller".equals(role) ? "seller_id" : "buyer_id";
        int offset = Math.max(0, page - 1) * OrderConst.PAGE_SIZE;
        List<Map<String, Object>> list = orderMapper.listByUser(userId, roleColumn, status, offset, OrderConst.PAGE_SIZE);
        long total = orderMapper.countByUser(userId, roleColumn, status);
        list.forEach(this::decorateListItem);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("page", page);
        result.put("totalPages", (total + OrderConst.PAGE_SIZE - 1) / OrderConst.PAGE_SIZE);
        return result;
    }

    /** I21 订单详情：仅买卖双方可见；联系方式仅在待面交状态返回给双方。 */
    public Map<String, Object> detail(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BizException(1001, "订单不存在");
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) throw new BizException(1003, "无权查看该订单");

        Goods g = goodsMapper.selectById(order.getGoodsId());
        User counterparty = userMapper.selectById(isBuyer ? order.getSellerId() : order.getBuyerId());
        MeetSlot slot = slotMapper.listByGoods(order.getGoodsId()).stream()
                .filter(s -> order.getSlotSeq().equals(s.getSeq())).findFirst().orElse(null);

        Map<String, Object> d = new LinkedHashMap<>();
        d.put("orderId", order.getOrderId());
        d.put("goodsId", order.getGoodsId());
        d.put("buyerId", order.getBuyerId());
        d.put("sellerId", order.getSellerId());
        d.put("meetDate", order.getMeetDate().toString());
        d.put("slotSeq", order.getSlotSeq());
        d.put("landmark", order.getLandmark());
        d.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, order.getLandmark()));
        d.put("status", order.getStatus());
        d.put("statusName", OrderConst.STATUS_NAMES.get(order.getStatus()));
        d.put("closeReason", order.getCloseReason());
        d.put("closeReasonName", order.getCloseReason() == null ? null : OrderConst.CLOSE_REASON_NAMES.get(order.getCloseReason()));
        d.put("remark", order.getRemark());
        d.put("changeCount", order.getChangeCount());
        d.put("createdAt", order.getCreatedAt());
        d.put("sellerRespondAt", order.getSellerRespondAt());
        d.put("buyerConfirmAt", order.getBuyerConfirmAt());
        d.put("finishedAt", order.getFinishedAt());
        d.put("closedAt", order.getClosedAt());
        d.put("role", isBuyer ? "buyer" : "seller");

        if (g != null) {
            d.put("title", g.getTitle());
            d.put("price", g.getPrice());
            d.put("conditionName", GoodsConst.CONDITION_NAMES.get(g.getCondition()));
            d.put("categoryName", GoodsConst.CATEGORY_NAMES.get(g.getCategory()));
            d.put("goodsStatus", g.getStatus());
            List<String> images = imageMapper.listByGoods(g.getGoodsId()).stream()
                    .map(GoodsImage::getPath).collect(Collectors.toList());
            d.put("images", images);
        }
        if (slot != null) {
            d.put("startTime", slot.getStartTime());
            d.put("endTime", slot.getEndTime());
        }
        // 对方信息：联系方式仅待面交状态解锁。
        Map<String, Object> party = new LinkedHashMap<>();
        if (counterparty != null) {
            party.put("userId", counterparty.getUserId());
            party.put("nickname", counterparty.getNickname());
            party.put("avatar", counterparty.getAvatar());
            boolean contactOpen = order.getStatus() == OrderConst.ST_READY_MEET;
            party.put("email", contactOpen ? counterparty.getEmail() : null);
        }
        d.put("counterparty", party);

        List<Map<String, Object>> logs = meetLogMapper.listByOrder(orderId).stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("changeType", l.getChangeType());
            m.put("beforeValue", l.getBeforeValue());
            m.put("afterValue", l.getAfterValue());
            m.put("createdAt", l.getCreatedAt());
            return m;
        }).collect(Collectors.toList());
        d.put("logs", logs);

        // 评价入口：被评人为交易另一方；已完成且 7 天窗口内、本人尚未评价时可评价。
        Long revieweeId = isBuyer ? order.getSellerId() : order.getBuyerId();
        boolean reviewed = reviewMapper.selectByOrderAndReviewee(orderId, revieweeId) != null;
        boolean inWindow = order.getFinishedAt() != null
                && !LocalDateTime.now().isAfter(order.getFinishedAt().plusDays(ReviewConst.WINDOW_DAYS));
        d.put("revieweeId", revieweeId);
        d.put("reviewed", reviewed);
        d.put("reviewable", order.getStatus() == OrderConst.ST_COMPLETED && inWindow && !reviewed);
        return d;
    }

    private void decorateListItem(Map<String, Object> item) {
        item.put("conditionName", GoodsConst.CONDITION_NAMES.get(item.get("cond")));
        item.put("categoryName", GoodsConst.CATEGORY_NAMES.get(item.get("category")));
        item.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, String.valueOf(item.get("landmark"))));
        item.put("statusName", OrderConst.STATUS_NAMES.get(item.get("status")));
        item.remove("cond");
    }

    private boolean weekdayMatch(Integer weekdayType, LocalDate d) {
        if (weekdayType == null) return false;
        DayOfWeek w = d.getDayOfWeek();
        boolean weekend = w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY;
        return switch (weekdayType) {
            case 1 -> !weekend;
            case 2 -> weekend;
            case 3 -> true;
            default -> false;
        };
    }
}
