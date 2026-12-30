package com.cstp.service;

import com.cstp.common.UserContext;
import com.cstp.constant.AdminConst;
import com.cstp.constant.GoodsConst;
import com.cstp.entity.BlockDate;
import com.cstp.entity.Goods;
import com.cstp.entity.GoodsImage;
import com.cstp.entity.MeetSlot;
import com.cstp.entity.User;
import com.cstp.mapper.BlockDateMapper;
import com.cstp.mapper.FavoriteMapper;
import com.cstp.mapper.GoodsImageMapper;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.MeetSlotMapper;
import com.cstp.mapper.MessageMapper;
import com.cstp.mapper.OrderMapper;
import com.cstp.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * U10 详情聚合服务：UC07 商品详情查看，把商品本体、卖家信用、留言数与候选日期聚合为一次响应。
 * 未登录访客与登录用户共用；状态决定下单入口是否禁用，以前端展示为准、服务端数据为准。
 */
@Service
public class DetailService {

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper imageMapper;
    private final MeetSlotMapper slotMapper;
    private final BlockDateMapper blockDateMapper;
    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final FavoriteMapper favoriteMapper;
    private final CandidateDateService candidateDateService;
    private final OrderMapper orderMapper;
    private final DictLogService dictLogService;

    public DetailService(GoodsMapper goodsMapper, GoodsImageMapper imageMapper, MeetSlotMapper slotMapper,
                         BlockDateMapper blockDateMapper, UserMapper userMapper, MessageMapper messageMapper,
                         FavoriteMapper favoriteMapper, CandidateDateService candidateDateService,
                         OrderMapper orderMapper, DictLogService dictLogService) {
        this.goodsMapper = goodsMapper;
        this.imageMapper = imageMapper;
        this.slotMapper = slotMapper;
        this.blockDateMapper = blockDateMapper;
        this.userMapper = userMapper;
        this.messageMapper = messageMapper;
        this.favoriteMapper = favoriteMapper;
        this.candidateDateService = candidateDateService;
        this.orderMapper = orderMapper;
        this.dictLogService = dictLogService;
    }

    public Map<String, Object> detail(Long goodsId) {
        Goods g = goodsMapper.selectById(goodsId);
        Map<String, Object> result = new LinkedHashMap<>();
        if (g == null) {
            result.put("goods", null);
            result.put("message", "商品不存在或已被删除");
            result.put("orderDisabled", true);
            return result;
        }

        // 状态分支：在售正常展示；其余四态给出提示并禁用下单入口。
        Long currentUserId = UserContext.userId();
        boolean isOwner = currentUserId != null && currentUserId.equals(g.getSeller());
        String statusText;
        boolean orderDisabled;
        switch (g.getStatus()) {
            case GoodsConst.STATUS_SOLD -> { statusText = "商品已售出"; orderDisabled = true; }
            case GoodsConst.STATUS_OFF_SHELF -> { statusText = "商品已下架"; orderDisabled = true; }
            case GoodsConst.STATUS_EXPIRED -> { statusText = "该商品已超过可预约期"; orderDisabled = true; }
            case GoodsConst.STATUS_LOCKED -> { statusText = "商品已被预订，暂不可下单"; orderDisabled = true; }
            default -> { statusText = null; orderDisabled = false; }
        }

        Map<String, Object> goods = new LinkedHashMap<>();
        goods.put("goodsId", g.getGoodsId());
        goods.put("title", g.getTitle());
        goods.put("description", g.getDescription());
        goods.put("price", g.getPrice());
        goods.put("condition", g.getCondition());
        goods.put("conditionName", dictLogService.nameOf(AdminConst.DICT_CONDITION, String.valueOf(g.getCondition())));
        goods.put("category", g.getCategory());
        goods.put("categoryName", dictLogService.nameOf(AdminConst.DICT_CATEGORY, String.valueOf(g.getCategory())));
        goods.put("landmark", g.getLandmark());
        goods.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, g.getLandmark()));
        goods.put("status", g.getStatus());
        goods.put("listedAt", g.getListedAt());
        goods.put("bookDeadline", g.getBookDeadline());

        List<String> images = imageMapper.listByGoods(goodsId).stream()
                .map(GoodsImage::getPath).collect(Collectors.toList());
        List<MeetSlot> slots = slotMapper.listByGoods(goodsId);
        List<LocalDate> blockDates = blockDateMapper.listByGoods(goodsId).stream()
                .map(BlockDate::getBlockDate).collect(Collectors.toList());

        // 卖家信用：信用分读自 t_user；成交次数待 M5/M6 落地后由订单与评价统计，本轮置 0。
        User seller = userMapper.selectById(g.getSeller());
        Map<String, Object> sellerInfo = new LinkedHashMap<>();
        sellerInfo.put("userId", seller == null ? null : seller.getUserId());
        sellerInfo.put("nickname", seller == null ? "匿名用户" : seller.getNickname());
        sellerInfo.put("credit", seller == null ? null : seller.getCredit());
        sellerInfo.put("dealCount", seller == null ? 0 : orderMapper.countCompletedBySeller(seller.getUserId()));

        result.put("goods", goods);
        result.put("seller", sellerInfo);
        // 留言数：按商品实时统计 t_message。
        result.put("messageCount", messageMapper.countByGoods(goodsId));
        result.put("images", images);
        result.put("slots", slots);
        result.put("blockDates", blockDates);
        result.put("candidates", candidateDateService.candidates(goodsId));
        result.put("statusText", statusText);
        // 本人发布的商品不可自己预约，前端据此禁用入口并改文案。
        result.put("isOwner", isOwner);
        result.put("orderDisabled", orderDisabled || isOwner);
        // 当前登录用户对该商品的收藏态，匿名访客一律 false。
        result.put("favorited", currentUserId != null && favoriteMapper.select(currentUserId, goodsId) != null);
        return result;
    }
}
