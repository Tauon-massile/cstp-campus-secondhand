package com.cstp.service;

import com.cstp.entity.BlockDate;
import com.cstp.entity.Goods;
import com.cstp.entity.MeetSlot;
import com.cstp.mapper.BlockDateMapper;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.MeetSlotMapper;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * U11 候选日期服务：服务端按四步计算可预约日期集合，匿名可调，不依赖登录态。
 * ①截窗口 [当日, min(当日+13, 上架日+14)]；②星期类型过滤；③剔除排除日期；④两小时余量裁剪。
 * 日期判定一律以服务器时间为准，不采信前端时钟。
 */
@Service
public class CandidateDateService {

    private final GoodsMapper goodsMapper;
    private final MeetSlotMapper slotMapper;
    private final BlockDateMapper blockDateMapper;

    public CandidateDateService(GoodsMapper goodsMapper, MeetSlotMapper slotMapper,
                                BlockDateMapper blockDateMapper) {
        this.goodsMapper = goodsMapper;
        this.slotMapper = slotMapper;
        this.blockDateMapper = blockDateMapper;
    }

    /** 计算某商品的候选日期集合；商品不存在或无时段时返回空集合，不报错。 */
    public List<Map<String, Object>> candidates(Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) return List.of();
        List<MeetSlot> slots = slotMapper.listByGoods(goodsId);
        if (slots.isEmpty()) return List.of();

        Set<LocalDate> blockSet = blockDateMapper.listByGoods(goodsId).stream()
                .map(BlockDate::getBlockDate).collect(Collectors.toSet());

        LocalDate today = LocalDate.now();
        LocalDate upper = today.plusDays(13);
        if (goods.getBookDeadline() != null) {
            LocalDate deadline = goods.getBookDeadline().toLocalDate();
            if (deadline.isBefore(upper)) upper = deadline;
        }

        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> result = new ArrayList<>();

        for (LocalDate d = today; !d.isAfter(upper); d = d.plusDays(1)) {
            final LocalDate day = d;
            if (blockSet.contains(day)) continue;
            List<MeetSlot> matched = slots.stream()
                    .filter(s -> weekdayMatch(s.getWeekdayType(), day))
                    .collect(Collectors.toList());
            if (matched.isEmpty()) continue;
            // ④两小时余量：当天须有任一时段开始距当前不少于2小时；未来日期默认满足。
            List<MeetSlot> usable = matched.stream()
                    .filter(s -> slotStartable(day, s, now))
                    .collect(Collectors.toList());
            if (usable.isEmpty()) continue;

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("date", day.toString());
            List<Map<String, Object>> slotList = usable.stream().map(s -> {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("weekdayType", s.getWeekdayType());
                m.put("startTime", s.getStartTime());
                m.put("endTime", s.getEndTime());
                m.put("seq", s.getSeq());
                return m;
            }).collect(Collectors.toList());
            entry.put("slots", slotList);
            result.add(entry);
        }
        return result;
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

    private boolean slotStartable(LocalDate d, MeetSlot slot, LocalDateTime now) {
        LocalDateTime start = LocalDateTime.of(d, LocalTime.parse(slot.getStartTime()));
        if (d.isAfter(LocalDate.now())) return true;
        return !start.isBefore(now.plusHours(2));
    }
}
