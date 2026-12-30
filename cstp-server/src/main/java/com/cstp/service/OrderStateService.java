package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.GoodsConst;
import com.cstp.constant.OrderConst;
import com.cstp.entity.Goods;
import com.cstp.entity.Order;
import com.cstp.entity.OrderMeetLog;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.OrderMapper;
import com.cstp.mapper.OrderMeetLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U16 订单状态机（UC12）：改订单状态的唯一出口。
 * 校验身份与状态-动作匹配，以订单号加当前状态为条件做原子更新；影响行数 0 视为已被对方并发处置，不覆盖。
 * 进入终态或关闭时联动商品状态；关闭原因与状态分字段存储。
 */
@Service
public class OrderStateService {

    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final OrderMeetLogMapper meetLogMapper;

    public OrderStateService(OrderMapper orderMapper, GoodsMapper goodsMapper, OrderMeetLogMapper meetLogMapper) {
        this.orderMapper = orderMapper;
        this.goodsMapper = goodsMapper;
        this.meetLogMapper = meetLogMapper;
    }

    /** I22 卖家响应：accept 接受 / reject 拒绝。改约动作由 U17 入口处理。 */
    @Transactional
    public Map<String, Object> respond(Long orderId, Long userId, String action) {
        Order o = mustBelong(orderId, userId);
        if (!o.getSellerId().equals(userId)) {
            throw new BizException(1003, "仅卖家可响应该订单");
        }
        if (o.getStatus() != OrderConst.ST_PENDING_CONFIRM) {
            throw illegalAction(o, "seller");
        }
        LocalDateTime now = LocalDateTime.now();
        switch (action) {
            case OrderConst.ACT_SELLER_ACCEPT -> {
                o.setStatus(OrderConst.ST_PENDING_BUYER);
                o.setSellerRespondAt(now);
                doTransition(o, OrderConst.ST_PENDING_CONFIRM);
                // 卖家接受即视为该商品占用给本单：同商品其余未完结订单一并置已失效，原因记商品已被他人预订。
                invalidateOthers(o.getGoodsId(), o.getOrderId());
            }
            case OrderConst.ACT_SELLER_REJECT -> {
                o.setStatus(OrderConst.ST_CLOSED);
                o.setCloseReason(OrderConst.REASON_SELLER_REJECT);
                o.setClosedAt(now);
                doTransition(o, OrderConst.ST_PENDING_CONFIRM);
                unlockGoods(o.getGoodsId());
                writeLog(o, OrderConst.LOG_CLOSE, "待确认", "卖家拒绝");
            }
            default -> throw illegalAction(o, "seller");
        }
        return afterRead(o, "seller");
    }

    /** I23 买家动作：confirm 确认约定 / rejectChange 拒绝改约 / cancel 取消订单。 */
    @Transactional
    public Map<String, Object> confirm(Long orderId, Long userId, String action) {
        Order o = mustBelong(orderId, userId);
        if (!o.getBuyerId().equals(userId)) {
            throw new BizException(1003, "仅买家可执行该操作");
        }
        int status = o.getStatus();
        LocalDateTime now = LocalDateTime.now();
        switch (action) {
            case OrderConst.ACT_BUYER_CONFIRM -> {
                if (status != OrderConst.ST_PENDING_BUYER) throw illegalAction(o, "buyer");
                o.setStatus(OrderConst.ST_READY_MEET);
                o.setBuyerConfirmAt(now);
                doTransition(o, OrderConst.ST_PENDING_BUYER);
            }
            case OrderConst.ACT_BUYER_REJECT_CHANGE -> {
                if (status != OrderConst.ST_PENDING_BUYER) throw illegalAction(o, "buyer");
                o.setStatus(OrderConst.ST_PENDING_CONFIRM);
                doTransition(o, OrderConst.ST_PENDING_BUYER);
                writeLog(o, OrderConst.LOG_CHANGE, "待买家确认", "买家拒绝改约，回到待确认");
            }
            case OrderConst.ACT_BUYER_CANCEL -> {
                if (status != OrderConst.ST_PENDING_CONFIRM && status != OrderConst.ST_PENDING_BUYER) {
                    throw illegalAction(o, "buyer");
                }
                o.setStatus(OrderConst.ST_CANCELLED);
                o.setCloseReason(OrderConst.REASON_BUYER_CANCEL);
                o.setClosedAt(now);
                doTransition(o, status);
                unlockGoods(o.getGoodsId());
                writeLog(o, OrderConst.LOG_CLOSE, OrderConst.STATUS_NAMES.get(status), "买家取消");
            }
            default -> throw illegalAction(o, "buyer");
        }
        return afterRead(o, "buyer");
    }

    /** I24 待面交阶段：finish 任一方确认完成 / unreach 标记未达成。 */
    @Transactional
    public Map<String, Object> finish(Long orderId, Long userId, String action) {
        Order o = mustBelong(orderId, userId);
        if (o.getStatus() != OrderConst.ST_READY_MEET) {
            throw illegalAction(o, bothRole(o, userId));
        }
        LocalDateTime now = LocalDateTime.now();
        switch (action) {
            case OrderConst.ACT_FINISH -> {
                o.setStatus(OrderConst.ST_COMPLETED);
                o.setFinishedAt(now);
                doTransition(o, OrderConst.ST_READY_MEET);
                goodsMapper.updateStatus(o.getGoodsId(), GoodsConst.STATUS_SOLD);
                writeLog(o, OrderConst.LOG_CLOSE, "待面交", "交易完成");
            }
            case OrderConst.ACT_UNREACHED -> {
                o.setStatus(OrderConst.ST_CLOSED);
                o.setCloseReason(OrderConst.REASON_MEET_UNREACHED);
                o.setClosedAt(now);
                doTransition(o, OrderConst.ST_READY_MEET);
                unlockGoods(o.getGoodsId());
                writeLog(o, OrderConst.LOG_CLOSE, "待面交", "面交未达成");
            }
            default -> throw illegalAction(o, bothRole(o, userId));
        }
        return afterRead(o, bothRole(o, userId));
    }

    /** U17/U18 复用：把订单从指定状态迁移到目标状态（订单对象已携带目标状态与节点时间）。 */
    public void doTransition(Order o, int fromStatus) {
        int rows = orderMapper.transition(o, fromStatus);
        if (rows == 0) {
            Order latest = orderMapper.selectById(o.getOrderId());
            throw new BizException(1004, "订单状态已被对方更新，请刷新后重试",
                    latest == null ? null : Map.of("status", latest.getStatus(),
                            "statusName", OrderConst.STATUS_NAMES.get(latest.getStatus())));
        }
    }

    /** 超时关闭（U18 委托）：目标已失效/已关闭，写关闭原因并联动商品，不经前端动作校验。 */
    @Transactional
    public void closeByTimeout(Order o, int targetStatus, int closeReason, String reasonName) {
        int from = o.getStatus();
        o.setStatus(targetStatus);
        o.setCloseReason(closeReason);
        o.setClosedAt(LocalDateTime.now());
        doTransition(o, from);
        unlockGoods(o.getGoodsId());
        writeLog(o, OrderConst.LOG_CLOSE, OrderConst.STATUS_NAMES.get(from), reasonName);
    }

    /** 管理员处置下架：关闭该商品全部未完结订单，原因记管理员处置；不联动恢复商品在售。 */
    @Transactional
    public void adminCloseActiveOrders(Long goodsId) {
        List<Order> active = orderMapper.listActiveByGoods(goodsId);
        LocalDateTime now = LocalDateTime.now();
        for (Order o : active) {
            int from = o.getStatus();
            o.setStatus(OrderConst.ST_CLOSED);
            o.setCloseReason(OrderConst.REASON_ADMIN);
            o.setClosedAt(now);
            doTransition(o, from);
            writeLog(o, OrderConst.LOG_CLOSE, OrderConst.STATUS_NAMES.get(from), "管理员处置，订单关闭");
        }
    }

    private Order mustBelong(Long orderId, Long userId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(1001, "订单不存在");
        if (!o.getBuyerId().equals(userId) && !o.getSellerId().equals(userId)) {
            throw new BizException(1003, "无权操作该订单");
        }
        return o;
    }

    private String bothRole(Order o, Long userId) {
        return o.getBuyerId().equals(userId) ? "buyer" : "seller";
    }

    private BizException illegalAction(Order o, String role) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", o.getStatus());
        data.put("statusName", OrderConst.STATUS_NAMES.get(o.getStatus()));
        data.put("allowedActions", allowedActions(o.getStatus(), role));
        return new BizException(1004, "当前状态不允许该操作", data);
    }

    /** 各状态下某角色允许的动作集合，供前端按状态渲染按钮。 */
    public List<String> allowedActions(int status, String role) {
        List<String> actions = new ArrayList<>();
        switch (status) {
            case OrderConst.ST_PENDING_CONFIRM -> {
                if ("seller".equals(role)) {
                    actions.add(OrderConst.ACT_SELLER_ACCEPT);
                    actions.add(OrderConst.ACT_SELLER_REJECT);
                    actions.add(OrderConst.ACT_SELLER_CHANGE);
                } else {
                    actions.add(OrderConst.ACT_BUYER_CANCEL);
                }
            }
            case OrderConst.ST_PENDING_BUYER -> {
                if ("buyer".equals(role)) {
                    actions.add(OrderConst.ACT_BUYER_CONFIRM);
                    actions.add(OrderConst.ACT_BUYER_REJECT_CHANGE);
                    actions.add(OrderConst.ACT_BUYER_CANCEL);
                }
            }
            case OrderConst.ST_READY_MEET -> {
                actions.add(OrderConst.ACT_FINISH);
                actions.add(OrderConst.ACT_UNREACHED);
            }
            default -> { }
        }
        return actions;
    }

    /** 关闭/取消/未达成/超时：仅把已预订（锁货中）的商品恢复在售；已售出、已下架、已过期保持不动。 */
    private void unlockGoods(Long goodsId) {
        goodsMapper.unlockIfLocked(goodsId);
    }

    /**
     * 卖家接受本单后，把同一商品下其余未完结订单（待确认/待买家确认/待面交）逐笔置为已失效，
     * 关闭原因记“商品已被他人预订”，并写变更日志；任一笔条件更新影响行数为 0（已被对方处置）
     * 则整个事务回滚，避免出现本单已接受而其余订单未清干净的中间态。
     * 这里不改商品状态：销售中/已售出由后续成交或关闭路径联动。
     */
    private void invalidateOthers(Long goodsId, Long acceptedOrderId) {
        for (Order other : orderMapper.listActiveByGoods(goodsId)) {
            if (other.getOrderId().equals(acceptedOrderId)) continue;
            int from = other.getStatus();
            other.setStatus(OrderConst.ST_EXPIRED);
            other.setCloseReason(OrderConst.REASON_GOODS_TAKEN);
            other.setClosedAt(LocalDateTime.now());
            doTransition(other, from);
            writeLog(other, OrderConst.LOG_CLOSE, OrderConst.STATUS_NAMES.get(from), "商品已被他人预订");
        }
    }

    private void writeLog(Order o, int type, String before, String after) {
        OrderMeetLog log = new OrderMeetLog();
        log.setOrderId(o.getOrderId());
        log.setChangeType(type);
        log.setBeforeValue(before);
        log.setAfterValue(after);
        log.setCreatedAt(LocalDateTime.now());
        meetLogMapper.insert(log);
    }

    private Map<String, Object> afterRead(Order o, String role) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", o.getOrderId());
        result.put("status", o.getStatus());
        result.put("statusName", OrderConst.STATUS_NAMES.get(o.getStatus()));
        result.put("closeReason", o.getCloseReason());
        result.put("allowedActions", allowedActions(o.getStatus(), role));
        return result;
    }
}
