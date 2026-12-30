package com.cstp.controller;

import com.cstp.common.R;
import com.cstp.service.CandidateDateService;
import com.cstp.service.DetailService;
import com.cstp.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * M3 浏览与检索：I11 商品列表检索、I12 商品详情聚合、I13 候选日期。
 * 均为只读接口，未登录访客可调用（鉴权过滤器按 GET /api/goods 放行）。
 */
@RestController
@RequestMapping("/api/goods")
public class BrowseController {

    private final SearchService searchService;
    private final DetailService detailService;
    private final CandidateDateService candidateDateService;

    public BrowseController(SearchService searchService, DetailService detailService,
                            CandidateDateService candidateDateService) {
        this.searchService = searchService;
        this.detailService = detailService;
        this.candidateDateService = candidateDateService;
    }

    /** I11 列表检索：分类、关键词、价格区间、成色、排序、分页。 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(required = false) Integer category,
                                        @RequestParam(required = false) Integer condition,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) BigDecimal priceMin,
                                        @RequestParam(required = false) BigDecimal priceMax,
                                        @RequestParam(required = false) String sort,
                                        @RequestParam(required = false) Integer page,
                                        @RequestParam(required = false) Integer size) {
        return R.ok(searchService.search(category, condition, keyword, priceMin, priceMax, sort, page, size));
    }

    /** I12 详情聚合。 */
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(detailService.detail(id));
    }

    /** I13 候选日期集合。 */
    @GetMapping("/{id}/candidates")
    public R<Map<String, Object>> candidates(@PathVariable Long id) {
        return R.ok(Map.of("list", candidateDateService.candidates(id)));
    }
}
