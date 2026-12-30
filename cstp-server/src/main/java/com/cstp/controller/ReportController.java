package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.ReportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** I18 POST /api/reports 提交举报（须登录）。 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** body: targetType(1商品2用户), targetId, reason(1-6), note(可选)。 */
    @PostMapping
    public R<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        Long reporterId = UserContext.userId();
        if (reporterId == null) throw new BizException(1002, "未登录或令牌失效");
        Integer targetType = body.get("targetType") == null ? null : Integer.valueOf(String.valueOf(body.get("targetType")));
        Long targetId = body.get("targetId") == null ? null : Long.valueOf(String.valueOf(body.get("targetId")));
        Integer reason = body.get("reason") == null ? null : Integer.valueOf(String.valueOf(body.get("reason")));
        String note = body.get("note") == null ? null : String.valueOf(body.get("note"));
        return R.ok(reportService.submit(reporterId, targetType, targetId, reason, note));
    }
}
