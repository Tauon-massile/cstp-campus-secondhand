package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.OrderMapper;
import com.cstp.mapper.ReportMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * U22 统计服务（I31）：只读聚合，不写业务表、不缓存、实时统计。
 * 成交量取周期内已完成订单数；在售量与举报处置率为全量口径。
 */
@Service
public class StatsService {

    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final ReportMapper reportMapper;

    public StatsService(OrderMapper orderMapper, GoodsMapper goodsMapper, ReportMapper reportMapper) {
        this.orderMapper = orderMapper;
        this.goodsMapper = goodsMapper;
        this.reportMapper = reportMapper;
    }

    /** period：day 今日 / week 近 7 天 / month 近 30 天。 */
    public Map<String, Object> overview(String period) {
        LocalDateTime since = switch (period == null ? "day" : period) {
            case "day" -> LocalDate.now().atStartOfDay();
            case "week" -> LocalDateTime.now().minusDays(7);
            case "month" -> LocalDateTime.now().minusDays(30);
            default -> throw new BizException(1001, "统计周期须为 day/week/month 之一");
        };

        long completed = orderMapper.countCompletedSince(since);
        long onSale = goodsMapper.countOnSale();
        long reportTotal = reportMapper.countAll();
        long reportHandled = reportMapper.countHandled();
        String handleRate = reportTotal == 0 ? "0.00" : BigDecimal.valueOf(reportHandled)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(reportTotal), 2, RoundingMode.HALF_UP)
                .toPlainString();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("period", period);
        result.put("since", since);
        result.put("completedCount", completed);
        result.put("onSaleCount", onSale);
        result.put("reportTotal", reportTotal);
        result.put("reportHandled", reportHandled);
        result.put("handleRate", handleRate);
        return result;
    }
}
