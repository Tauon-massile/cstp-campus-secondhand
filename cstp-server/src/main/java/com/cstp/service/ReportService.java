package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.InteractionConst;
import com.cstp.entity.Goods;
import com.cstp.entity.Report;
import com.cstp.entity.User;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.ReportMapper;
import com.cstp.mapper.UserMapper;
import com.cstp.util.ContactMask;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * U14 举报服务（UC10）：举报受理与 24 小时去重，只写待处理记录，处置动作由 U21 完成。
 * 被举报对象以类型加编号弱引用，不设外键，存在性与非本人由服务层校验。
 */
@Service
public class ReportService {

    private final ReportMapper reportMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;

    public ReportService(ReportMapper reportMapper, GoodsMapper goodsMapper, UserMapper userMapper) {
        this.reportMapper = reportMapper;
        this.goodsMapper = goodsMapper;
        this.userMapper = userMapper;
    }

    /** 提交举报。24 小时内同一对象重复提交返回已有受理编号，不新建记录。 */
    public Map<String, Object> submit(Long reporterId, Integer targetType, Long targetId, Integer reason, String note) {
        if (targetType == null || !InteractionConst.TARGET_TYPES.contains(targetType)) {
            throw BizException.field("targetType", "举报对象类型非法");
        }
        if (reason == null || !InteractionConst.REPORT_REASONS.contains(reason)) {
            throw BizException.field("reason", "举报原因须为字典内编码");
        }
        if (targetId == null) throw BizException.field("targetId", "举报对象编号不能为空");

        // 对象存在性与非本人校验。
        if (targetType == InteractionConst.TARGET_GOODS) {
            Goods goods = goodsMapper.selectById(targetId);
            if (goods == null) throw new BizException(1001, "被举报商品不存在");
            if (goods.getSeller().equals(reporterId)) {
                throw new BizException(1004, "不能举报本人发布的商品");
            }
        } else {
            User user = userMapper.selectById(targetId);
            if (user == null) throw new BizException(1001, "被举报用户不存在");
            if (targetId.equals(reporterId)) {
                throw new BizException(1004, "不能举报本人");
            }
        }

        String cleanedNote = note == null ? "" : note.trim();
        if (cleanedNote.length() > InteractionConst.REPORT_NOTE_MAX_LEN) {
            throw BizException.field("note", "举报说明至多200字");
        }
        cleanedNote = ContactMask.mask(cleanedNote).text();

        // 24 小时去重：命中重复直接返回旧编号，不进入写入。
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        Report existing = reportMapper.findRecent(reporterId, targetType, targetId, since);
        if (existing != null) {
            throw new BizException(3001, "同一对象24小时内已举报",
                    Map.of("reportId", existing.getReportId(), "message", "您已举报过该对象，我们将在24小时内处置"));
        }

        Report report = new Report();
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReporterId(reporterId);
        report.setReason(reason);
        report.setNote(cleanedNote);
        report.setStatus(InteractionConst.REPORT_PENDING);
        reportMapper.insert(report);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reportId", report.getReportId());
        result.put("message", "举报已受理，将于24小时内处置");
        return result;
    }
}
