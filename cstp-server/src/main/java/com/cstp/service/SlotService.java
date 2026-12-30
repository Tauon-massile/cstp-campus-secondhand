package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.GoodsConst;
import com.cstp.entity.BlockDate;
import com.cstp.entity.MeetSlot;
import com.cstp.mapper.BlockDateMapper;
import com.cstp.mapper.MeetSlotMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * U07 时段服务：仅被 U05 调用，校验并写入可面交时段与排除日期。
 * 时段：08:00-22:00、单段≤6小时、段间不重叠、星期类型合法、至多3段；
 * 排除日期：发布日起14天窗口内、至多10个、不重复。
 */
@Service
public class SlotService {

    private final MeetSlotMapper slotMapper;
    private final BlockDateMapper blockDateMapper;

    public SlotService(MeetSlotMapper slotMapper, BlockDateMapper blockDateMapper) {
        this.slotMapper = slotMapper;
        this.blockDateMapper = blockDateMapper;
    }

    /** 仅校验，失败抛 1001（fieldErrors）。 */
    public void validate(List<MeetSlot> slots, List<LocalDate> blockDates) {
        Map<String, String> errors = new HashMap<>();
        validateSlots(slots, errors);
        validateBlockDates(blockDates, errors);
        if (!errors.isEmpty()) throw new BizException(errors);
    }

    /** 删除商品时级联清理时段与排除日期。 */
    public void clear(Long goodsId) {
        slotMapper.deleteByGoods(goodsId);
        blockDateMapper.deleteByGoods(goodsId);
    }

    /** 校验通过后随发布事务写入；编辑时先清旧再写新。 */
    public void write(Long goodsId, List<MeetSlot> slots, List<LocalDate> blockDates) {
        slotMapper.deleteByGoods(goodsId);
        blockDateMapper.deleteByGoods(goodsId);
        int seq = 1;
        for (MeetSlot s : slots) {
            s.setGoodsId(goodsId);
            s.setSeq(seq++);
            slotMapper.insert(s);
        }
        for (LocalDate d : blockDates) {
            BlockDate b = new BlockDate();
            b.setGoodsId(goodsId);
            b.setBlockDate(d);
            blockDateMapper.insert(b);
        }
    }

    private void validateSlots(List<MeetSlot> slots, Map<String, String> errors) {
        if (slots == null || slots.isEmpty()) {
            errors.put("slots", "至少声明一段可面交时段");
            return;
        }
        if (slots.size() > GoodsConst.MAX_SLOTS) {
            errors.put("slots", "可面交时段至多3段");
            return;
        }
        // 按星期类型分组检查重叠
        Map<Integer, List<int[]>> byType = new HashMap<>();
        for (int i = 0; i < slots.size(); i++) {
            MeetSlot s = slots.get(i);
            if (s.getWeekdayType() == null || !GoodsConst.WEEKDAY_TYPES.contains(s.getWeekdayType())) {
                errors.put("slots", "星期类型须为工作日/周末/每天");
                return;
            }
            int start = toMinutes(s.getStartTime());
            int end = toMinutes(s.getEndTime());
            if (start < 0 || end < 0 || end <= start) {
                errors.put("slots", "时段起止时间格式应为 HH:MM 且结束晚于开始");
                return;
            }
            if (start < 8 * 60 || end > 22 * 60) {
                errors.put("slots", "时段须在 08:00 至 22:00 之间");
                return;
            }
            if (end - start > 6 * 60) {
                errors.put("slots", "单段时长不超过6小时");
                return;
            }
            byType.computeIfAbsent(s.getWeekdayType(), k -> new ArrayList<>()).add(new int[]{start, end});
        }
        for (List<int[]> ranges : byType.values()) {
            ranges.sort(Comparator.comparingInt(a -> a[0]));
            for (int i = 1; i < ranges.size(); i++) {
                if (ranges.get(i)[0] < ranges.get(i - 1)[1]) {
                    errors.put("slots", "同类型时段之间不得重叠");
                    return;
                }
            }
        }
    }

    private void validateBlockDates(List<LocalDate> blockDates, Map<String, String> errors) {
        if (blockDates == null || blockDates.isEmpty()) return;
        if (blockDates.size() > GoodsConst.MAX_BLOCK_DATES) {
            errors.put("blockDates", "不可面交日期至多10个");
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate max = today.plusDays(GoodsConst.BOOK_WINDOW_DAYS - 1);
        Set<LocalDate> seen = new HashSet<>();
        for (LocalDate d : blockDates) {
            if (d == null) continue;
            if (!seen.add(d)) {
                errors.put("blockDates", "不可面交日期不得重复");
                return;
            }
            if (d.isBefore(today) || d.isAfter(max)) {
                errors.put("blockDates", "排除日期须在发布日起14天内");
                return;
            }
        }
    }

    private int toMinutes(String hhmm) {
        if (hhmm == null || !hhmm.matches("\\d{2}:\\d{2}")) return -1;
        String[] p = hhmm.split(":");
        int h = Integer.parseInt(p[0]);
        int m = Integer.parseInt(p[1]);
        if (h > 23 || m > 59) return -1;
        return h * 60 + m;
    }
}
