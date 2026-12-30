package com.cstp.controller;

import com.cstp.common.R;
import com.cstp.task.GoodsExpireTask;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * U08 过期扫描手动触发入口（定时任务之外的补跑）。
 * 鉴权要求已由过滤器统一处理；管理员角色限制留待 M7 后台接入。
 */
@RestController
@RequestMapping("/api/goods/expire")
public class ExpireController {

    private final GoodsExpireTask task;

    public ExpireController(GoodsExpireTask task) {
        this.task = task;
    }

    @PostMapping("/scan")
    public R<Map<String, Object>> scan() {
        int count = task.scanExpired();
        return R.ok(Map.of("expiredCount", count));
    }
}
