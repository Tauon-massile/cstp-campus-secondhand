package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.AdminConst;
import com.cstp.constant.GoodsConst;
import com.cstp.entity.Goods;
import com.cstp.entity.GoodsImage;
import com.cstp.mapper.GoodsImageMapper;
import com.cstp.mapper.GoodsMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * U09 检索服务：UC06 商品浏览与检索，未登录访客与登录用户共用，只读不写、不持事务。
 * 固定在售过滤，叠加可选条件，排序后按每页 20 条分页；空结果返回放宽建议，不报错。
 */
@Service
public class SearchService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 50;
    private static final Set<String> SORTS = Set.of("publish_desc", "publish_asc", "price_asc", "price_desc");
    private static final BigDecimal PRICE_MIN = new BigDecimal("0.01");
    private static final BigDecimal PRICE_MAX = new BigDecimal("9999.00");

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper imageMapper;
    private final DictLogService dictLogService;

    public SearchService(GoodsMapper goodsMapper, GoodsImageMapper imageMapper, DictLogService dictLogService) {
        this.goodsMapper = goodsMapper;
        this.imageMapper = imageMapper;
        this.dictLogService = dictLogService;
    }

    public Map<String, Object> search(Integer category, Integer condition, String keyword,
                                       BigDecimal priceMin, BigDecimal priceMax, String sort,
                                       Integer page, Integer size) {
        Map<String, String> errors = new HashMap<>();

        if (keyword != null && keyword.length() > 20) errors.put("keyword", "关键词至多20字");
        if (category != null && !GoodsConst.CATEGORIES.contains(category)) errors.put("category", "分类枚举非法");
        if (condition != null && !GoodsConst.CONDITIONS.contains(condition)) errors.put("condition", "成色枚举非法");
        if (sort != null && !SORTS.contains(sort)) errors.put("sort", "排序方式非法");
        checkPrice(priceMin, "priceMin", errors);
        checkPrice(priceMax, "priceMax", errors);
        if (priceMin != null && priceMax != null && priceMin.compareTo(priceMax) > 0) {
            errors.put("priceMax", "价格下限不能大于上限");
        }
        if (!errors.isEmpty()) throw new BizException(errors);

        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        int offset = (pageNo - 1) * pageSize;

        String sortBy = sort == null ? "publish_desc" : sort;
        List<Goods> list = goodsMapper.search(category, condition, keyword, priceMin, priceMax, sortBy, offset, pageSize);
        long total = goodsMapper.countSearch(category, condition, keyword, priceMin, priceMax);

        Map<Long, String> coverMap = firstCovers(list);
        List<Map<String, Object>> cards = list.stream().map(g -> card(g, coverMap)).collect(Collectors.toList());

        int totalPages = (int) Math.ceil(total * 1.0 / pageSize);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", cards);
        result.put("total", total);
        result.put("page", pageNo);
        result.put("totalPages", totalPages);
        result.put("suggestion", cards.isEmpty() ? "暂无符合条件的在售商品，可尝试放宽分类、价格区间或更换关键词" : null);
        return result;
    }

    private Map<Long, String> firstCovers(List<Goods> list) {
        List<Long> ids = list.stream().map(Goods::getGoodsId).collect(Collectors.toList());
        if (ids.isEmpty()) return Map.of();
        return imageMapper.listFirstByGoodsIds(ids).stream()
                .collect(Collectors.toMap(GoodsImage::getGoodsId, GoodsImage::getPath, (a, b) -> a));
    }

    private Map<String, Object> card(Goods g, Map<Long, String> coverMap) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("goodsId", g.getGoodsId());
        m.put("title", g.getTitle());
        m.put("price", g.getPrice());
        m.put("condition", g.getCondition());
        m.put("conditionName", dictLogService.nameOf(AdminConst.DICT_CONDITION, String.valueOf(g.getCondition())));
        m.put("category", g.getCategory());
        m.put("categoryName", dictLogService.nameOf(AdminConst.DICT_CATEGORY, String.valueOf(g.getCategory())));
        m.put("landmark", g.getLandmark());
        m.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, g.getLandmark()));
        m.put("listedAt", g.getListedAt());
        m.put("cover", coverMap.get(g.getGoodsId()));
        return m;
    }

    private void checkPrice(BigDecimal price, String field, Map<String, String> errors) {
        if (price != null && (price.compareTo(PRICE_MIN) < 0 || price.compareTo(PRICE_MAX) > 0)) {
            errors.put(field, "价格须在 0.01 至 9999.00 之间");
        }
    }
}
