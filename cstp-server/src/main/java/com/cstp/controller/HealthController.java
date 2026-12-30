package com.cstp.controller;

import com.cstp.common.R;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/** 骨架健康检查：验证服务启动与数据库连通。 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        Map<String, Object> m = new HashMap<>();
        m.put("service", "cstp-server");
        String dbVersion = jdbcTemplate.queryForObject("SELECT VERSION()", String.class);
        m.put("db", "MySQL " + dbVersion);
        m.put("dbName", "cstp");
        return R.ok(m);
    }
}
