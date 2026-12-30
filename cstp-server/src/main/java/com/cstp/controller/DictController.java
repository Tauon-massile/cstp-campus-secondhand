package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.service.DictLogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 公开只读字典接口：分类/成色/地标/举报原因/关闭原因，未登录访客可读，供页面下拉与名称回显。
 * 字典内容启动时由 U23 载入内存副本，本接口不逐请求查表。
 */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    private final DictLogService dictLogService;

    public DictController(DictLogService dictLogService) {
        this.dictLogService = dictLogService;
    }

    @GetMapping
    public R<List<Map<String, Object>>> list(@RequestParam String type) {
        if (type == null || type.isBlank()) throw new BizException(1001, "字典类型不能为空");
        return R.ok(dictLogService.listByType(type));
    }
}
