package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.AdminConst;
import com.cstp.constant.InteractionConst;
import com.cstp.entity.Favorite;
import com.cstp.entity.Goods;
import com.cstp.entity.GoodsImage;
import com.cstp.mapper.FavoriteMapper;
import com.cstp.mapper.GoodsImageMapper;
import com.cstp.mapper.GoodsMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * U12 收藏服务（UC08）：收藏与取消收藏幂等处理，本人收藏列表按收藏时间倒序分页，
 * 附商品状态供前端对已下架/已售出条目置灰；收藏数按 t_favorite 实时统计，不维护冗余字段。
 */
@Service
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper imageMapper;
    private final DictLogService dictLogService;

    public FavoriteService(FavoriteMapper favoriteMapper, GoodsMapper goodsMapper, GoodsImageMapper imageMapper,
                           DictLogService dictLogService) {
        this.favoriteMapper = favoriteMapper;
        this.goodsMapper = goodsMapper;
        this.imageMapper = imageMapper;
        this.dictLogService = dictLogService;
    }

    /** 收藏（POST）或取消（DELETE），返回收藏状态与当前收藏数；重复收藏幂等不产生重复记录。 */
    public Map<String, Object> toggle(Long userId, Long goodsId, boolean favorite) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BizException(1001, "商品不存在或已被删除");

        Favorite existing = favoriteMapper.select(userId, goodsId);
        if (favorite) {
            // 幂等分支：已收藏不重复插入，直接返回当前状态。
            if (existing == null) {
                Favorite f = new Favorite();
                f.setUserId(userId);
                f.setGoodsId(goodsId);
                favoriteMapper.insert(f);
            }
        } else {
            // 取消：删除关系后计数回退；记录不存在也按未收藏幂等返回。
            if (existing != null) favoriteMapper.delete(userId, goodsId);
        }
        long count = favoriteMapper.countByGoods(goodsId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("favorited", favorite);
        result.put("favoriteCount", count);
        return result;
    }

    /** 本人收藏列表：收藏时间倒序分页，联表取商品状态，封面批量补齐。 */
    public Map<String, Object> list(Long userId, Integer page) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int size = InteractionConst.PAGE_SIZE;
        int offset = (pageNo - 1) * size;

        List<Map<String, Object>> rows = favoriteMapper.listByUser(userId, offset, size);
        List<Long> ids = rows.stream().map(r -> Long.valueOf(String.valueOf(r.get("goodsId")))).collect(Collectors.toList());
        Map<Long, String> coverMap = ids.isEmpty() ? Map.of()
                : imageMapper.listFirstByGoodsIds(ids).stream()
                .collect(Collectors.toMap(GoodsImage::getGoodsId, GoodsImage::getPath, (a, b) -> a));

        List<Map<String, Object>> cards = rows.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>(r);
            Long goodsId = Long.valueOf(String.valueOf(r.get("goodsId")));
            Integer condition = r.get("cond") == null ? null : Integer.valueOf(String.valueOf(r.get("cond")));
            Integer category = r.get("category") == null ? null : Integer.valueOf(String.valueOf(r.get("category")));
            m.put("conditionName", dictLogService.nameOf(AdminConst.DICT_CONDITION, condition == null ? null : String.valueOf(condition)));
            m.put("categoryName", dictLogService.nameOf(AdminConst.DICT_CATEGORY, category == null ? null : String.valueOf(category)));
            m.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, String.valueOf(r.get("landmark"))));
            m.put("cover", coverMap.get(goodsId));
            return m;
        }).collect(Collectors.toList());

        long total = favoriteMapper.countByUser(userId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", cards);
        result.put("total", total);
        result.put("page", pageNo);
        result.put("totalPages", (int) Math.ceil(total * 1.0 / size));
        return result;
    }
}
