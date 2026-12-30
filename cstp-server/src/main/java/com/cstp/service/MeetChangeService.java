package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.common.ErrorCode;
import com.cstp.constant.OrderConst;
import com.cstp.entity.MeetSlot;
import com.cstp.entity.Order;
import com.cstp.entity.OrderMeetLog;
import com.cstp.mapper.MeetSlotMapper;
import com.cstp.mapper.OrderMapper;
import com.cstp.mapper.OrderMeetLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * U17 约定变更（UC12）：卖家改约三项整体提交，全流程限 1 次。
 * 校验身份、次数与候选集合后，委托 U16 完成到待买家确认的迁移，并写变更记录；本单元不自行改状态。
 */
@Service
public class MeetChangeService {

    private final OrderMapper orderMapper;
    private final MeetSlotMapper slotMapper;
    private final OrderMeetLogMapper meetLogMapper;
    private final OrderStateService stateService;
    private final CandidateDateService candidateDateService;

    public MeetChangeService(OrderMapper orderMapper, MeetSlotMapper slotMapper, OrderMeetLogMapper meetLogMapper,
                             OrderStateService stateService, CandidateDateService candidateDateService) {
        this.orderMapper = orderMapper;
        this.slotMapper = slotMapper;
        this.meetLogMapper = meetLogMapper;
        this.stateService = stateService;
        this.candidateDateService = candidateDateService;
    }

    @Transactional
    public Map<String, Object> change(Long orderId, Long userId, LocalDate newDate, Integer newSlotSeq) {
        Order o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(1001, "订单不存在");
        if (!o.getSellerId().equals(userId)) throw new BizException(1003, "仅卖家可发起改约");
        if (o.getStatus() != OrderConst.ST_PENDING_CONFIRM) {
            throw new BizException(1004, "当前状态不可改约");
        }
        if (o.getChangeCount() != null && o.getChangeCount() >= OrderConst.MAX_CHANGE_TIMES) {
            throw new BizException(1004, "改约次数已用尽，仅可接受或拒绝");
        }
        if (newDate == null || newSlotSeq == null) {
            throw BizException.field("meetDate", "新日期与新时段须整体提交");
        }

        // 新日期须落在买家侧候选集合内。
        List<Map<String, Object>> cands = candidateDateService.candidates(o.getGoodsId());
        boolean dateOk = cands.stream().anyMatch(c -> newDate.toString().equals(String.valueOf(c.get("date"))));
        if (!dateOk) throw new BizException(ErrorCode.DATE_OUT_OF_WINDOW, "新日期不在可预约窗口内");

        List<MeetSlot> matched = slotMapper.listByGoods(o.getGoodsId()).stream()
                .filter(s -> weekdayMatch(s.getWeekdayType(), newDate)).collect(Collectors.toList());
        MeetSlot chosen = matched.stream().filter(s -> newSlotSeq.equals(s.getSeq())).findFirst().orElse(null);
        if (chosen == null) throw new BizException(ErrorCode.SLOT_MISMATCH, "新时段与所选日期不匹配");

        String before = o.getMeetDate() + " 时段" + o.getSlotSeq();
        String after = newDate + " 时段" + newSlotSeq;

        o.setMeetDate(newDate);
        o.setSlotSeq(newSlotSeq);
        o.setStatus(OrderConst.ST_PENDING_BUYER);
        o.setSellerRespondAt(LocalDateTime.now());
        o.setChangeCount((o.getChangeCount() == null ? 0 : o.getChangeCount()) + 1);
        stateService.doTransition(o, OrderConst.ST_PENDING_CONFIRM);

        OrderMeetLog log = new OrderMeetLog();
        log.setOrderId(orderId);
        log.setChangeType(OrderConst.LOG_CHANGE);
        log.setBeforeValue(before);
        log.setAfterValue(after);
        log.setCreatedAt(LocalDateTime.now());
        meetLogMapper.insert(log);

        return Map.of("orderId", o.getOrderId(), "status", o.getStatus(),
                "statusName", OrderConst.STATUS_NAMES.get(o.getStatus()), "message", "改约已提交，等待买家确认");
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
