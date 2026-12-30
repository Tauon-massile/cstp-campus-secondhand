package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.service.DictLogService;
import com.cstp.service.ModerationService;
import com.cstp.service.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * M7 后台管理接口：I27 举报队列、I28 处置举报、I29 强制下架、I30 封禁/注销、I31 统计、字典读取。
 * 各接口管理员校验在 U21/U22 服务内完成。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ModerationService moderationService;
    private final StatsService statsService;
    private final DictLogService dictLogService;

    public AdminController(ModerationService moderationService, StatsService statsService,
                           DictLogService dictLogService) {
        this.moderationService = moderationService;
        this.statsService = statsService;
        this.dictLogService = dictLogService;
    }

    /** I27 举报处置队列。 */
    @GetMapping("/reports")
    public R<List<Map<String, Object>>> reports() {
        return R.ok(moderationService.listReports());
    }

    /** I28 处置举报。body: result(pass/reject)。 */
    @PostMapping("/reports/{id}/handle")
    public R<Map<String, Object>> handleReport(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String result = body.get("result") == null ? null : String.valueOf(body.get("result"));
        return R.ok(moderationService.handleReport(id, result));
    }

    /** I29 强制下架。body: reason 处置理由。 */
    @PostMapping("/goods/{id}/offline")
    public R<Map<String, Object>> offlineGoods(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String reason = body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        return R.ok(moderationService.offlineGoods(id, reason));
    }

    /** I30 账号处置。body: action(ban/close)。 */
    @PostMapping("/users/{id}/status")
    public R<Map<String, Object>> handleUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String action = body.get("action") == null ? null : String.valueOf(body.get("action"));
        return R.ok(moderationService.handleUser(id, action));
    }

    /** 后台用户列表（只读）。 */
    @GetMapping("/users")
    public R<List<Map<String, Object>>> users() {
        return R.ok(moderationService.listUsers());
    }

    /** 后台商品列表（只读）。 */
    @GetMapping("/goods")
    public R<List<Map<String, Object>>> goods() {
        return R.ok(moderationService.listGoods());
    }

    /** I31 统计概览。query: period(day/week/month)。 */
    @GetMapping("/stats")
    public R<Map<String, Object>> stats(@RequestParam(required = false) String period) {
        return R.ok(statsService.overview(period));
    }

    /** 字典读取（按类型），供后台与页面下拉回显。 */
    @GetMapping("/dict")
    public R<List<Map<String, Object>>> dict(@RequestParam String type) {
        if (type == null || type.isBlank()) throw new BizException(1001, "字典类型不能为空");
        return R.ok(dictLogService.listByType(type));
    }
}
