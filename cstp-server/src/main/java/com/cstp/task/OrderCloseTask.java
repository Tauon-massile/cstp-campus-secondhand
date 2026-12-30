package com.cstp.task;

import com.cstp.constant.OrderConst;
import com.cstp.entity.Order;
import com.cstp.mapper.OrderMapper;
import com.cstp.service.OrderStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.List;

/**
 * U18 超时关闭调度：每 10 分钟扫描三类超时订单，逐单委托 U16 关闭，自身不改状态。
 * ①待确认超 24h 卖家未响应；②待买家确认超 24h 买家未响应；③待面交满 7 天面交未达成。
 * 单条失败不中断整批；启动时补跑一次，兜底停机错过的执行窗口。
 */
@Component
public class OrderCloseTask {

    private static final Logger log = LoggerFactory.getLogger(OrderCloseTask.class);

    private final OrderMapper orderMapper;
    private final OrderStateService stateService;

    public OrderCloseTask(OrderMapper orderMapper, OrderStateService stateService) {
        this.orderMapper = orderMapper;
        this.stateService = stateService;
    }

    @Scheduled(cron = "0 */10 * * * ?")
    public int scanTimeout() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime timeout24h = now.minusHours(OrderConst.RESPONSE_TIMEOUT_HOURS);
        LocalDateTime timeout7d = now.minusDays(OrderConst.MEET_TIMEOUT_DAYS);
        int closed = 0;

        closed += closeList(orderMapper.listTimeoutPendingConfirm(timeout24h),
                OrderConst.ST_EXPIRED, OrderConst.REASON_SELLER_NO_RESPONSE, "卖家未响应");
        closed += closeList(orderMapper.listTimeoutPendingBuyer(timeout24h),
                OrderConst.ST_EXPIRED, OrderConst.REASON_BUYER_NO_RESPONSE, "买家未响应");
        closed += closeList(orderMapper.listTimeoutReadyMeet(timeout7d),
                OrderConst.ST_CLOSED, OrderConst.REASON_MEET_UNREACHED, "面交未达成");

        if (closed > 0) log.info("U18 超时关闭：本轮关闭 {} 笔订单", closed);
        return closed;
    }

    private int closeList(List<Order> orders, int targetStatus, int reason, String reasonName) {
        int count = 0;
        for (Order o : orders) {
            try {
                stateService.closeByTimeout(o, targetStatus, reason, reasonName);
                count++;
            } catch (Exception e) {
                log.warn("订单 {} 超时关闭失败：{}", o.getOrderId(), e.getMessage());
            }
        }
        return count;
    }

    /** 启动补跑：停机期间错过的窗口在启动后一次性补扫。 */
    @PostConstruct
    public void runOnStartup() {
        try {
            scanTimeout();
        } catch (Exception e) {
            log.warn("启动补跑订单超时关闭失败：{}", e.getMessage());
        }
    }
}
