package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.AdminConst;
import com.cstp.constant.GoodsConst;
import com.cstp.entity.BlockDate;
import com.cstp.entity.Goods;
import com.cstp.entity.GoodsImage;
import com.cstp.entity.MeetSlot;
import com.cstp.mapper.GoodsImageMapper;
import com.cstp.mapper.GoodsMapper;
import com.cstp.util.SensitiveWords;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * U05 商品服务：发布、编辑、上下架、删除，是商品状态维护唯一出口。
 * 发布时商品、时段、排除日期同事务写入，任一组失败整体回滚。
 */
@Service
public class GoodsService {

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper imageMapper;
    private final SlotService slotService;
    private final ImageService imageService;
    private final ObjectMapper objectMapper;
    private final DictLogService dictLogService;

    public GoodsService(GoodsMapper goodsMapper, GoodsImageMapper imageMapper,
                        SlotService slotService, ImageService imageService, ObjectMapper objectMapper,
                        DictLogService dictLogService) {
        this.goodsMapper = goodsMapper;
        this.imageMapper = imageMapper;
        this.slotService = slotService;
        this.imageService = imageService;
        this.objectMapper = objectMapper;
        this.dictLogService = dictLogService;
    }

    /** I06 发布，返回商品编号。 */
    @Transactional
    public Long publish(Long sellerId, String title, String description, BigDecimal price,
                        Integer condition, Integer category, String landmark,
                        String slotsJson, String blockDatesJson, MultipartFile[] images) throws IOException {
        Map<String, String> errors = validateBasic(title, description, price, condition, category, landmark);
        List<MeetSlot> slots = parseSlots(slotsJson, errors);
        List<LocalDate> blockDates = parseBlockDates(blockDatesJson, errors);
        if (!errors.isEmpty()) throw new BizException(errors);

        slotService.validate(slots, blockDates);

        LocalDateTime now = LocalDateTime.now();
        Goods g = new Goods();
        g.setSeller(sellerId);
        g.setTitle(title.trim());
        g.setDescription(description.trim());
        g.setPrice(price);
        g.setCondition(condition);
        g.setCategory(category);
        g.setLandmark(landmark);
        g.setListedAt(now);
        g.setBookDeadline(now.plusDays(GoodsConst.BOOK_WINDOW_DAYS));
        goodsMapper.insert(g);

        if (images != null && images.length > 0) {
            if (images.length > GoodsConst.MAX_IMAGES) throw new BizException(Map.of("images", "商品图片至多5张"));
            int seq = 1;
            for (MultipartFile file : images) {
                if (file.isEmpty()) continue;
                String path = imageService.process(g.getGoodsId(), seq, file);
                GoodsImage img = new GoodsImage();
                img.setGoodsId(g.getGoodsId());
                img.setPath(path);
                img.setSeq(seq++);
                imageMapper.insert(img);
            }
        }
        slotService.write(g.getGoodsId(), slots, blockDates);
        return g.getGoodsId();
    }

    /** I07 编辑（仅在售、仅所有者，面交地点不改）。 */
    @Transactional
    public Goods edit(Long sellerId, Long goodsId, String title, String description,
                      BigDecimal price, Integer condition, Integer category) {
        Goods g = goodsMapper.selectById(goodsId);
        checkOwnerOnSale(g, sellerId);
        Map<String, String> errors = new HashMap<>();
        validateCommon(title, description, price, condition, category, errors);
        if (!errors.isEmpty()) throw new BizException(errors);
        g.setTitle(title.trim());
        g.setDescription(description.trim());
        g.setPrice(price);
        g.setCondition(condition);
        g.setCategory(category);
        int rows = goodsMapper.updateEditable(g);
        if (rows == 0) throw new BizException(1004, "仅在售商品可编辑");
        return goodsMapper.selectById(goodsId);
    }

    /** I08 上下架：action=off 下架 / on 重新上架。 */
    @Transactional
    public Goods changeStatus(Long sellerId, Long goodsId, String action) {
        Goods g = goodsMapper.selectById(goodsId);
        checkOwner(g, sellerId);
        int target;
        if ("off".equals(action)) {
            target = GoodsConst.STATUS_OFF_SHELF;
        } else if ("on".equals(action)) {
            if (g.getOfflineSource() != null
                    && g.getOfflineSource() == GoodsConst.OFFLINE_SOURCE_ADMIN) {
                throw new BizException(1004, "该商品被管理员强制下架，不可重新上架");
            }
            target = GoodsConst.STATUS_ON_SALE;
        } else {
            throw new BizException(1001, "上下架动作参数非法");
        }
        goodsMapper.updateStatus(goodsId, target);
        return goodsMapper.selectById(goodsId);
    }

    /** 卖家自有商品列表，回填字典名称、状态与下架来源。 */
    public List<Map<String, Object>> listMine(Long sellerId) {
        List<Map<String, Object>> rows = goodsMapper.listBySeller(sellerId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("conditionName", dictLogService.nameOf(AdminConst.DICT_CONDITION, String.valueOf(row.get("cond"))));
            item.put("categoryName", dictLogService.nameOf(AdminConst.DICT_CATEGORY, String.valueOf(row.get("category"))));
            item.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, String.valueOf(row.get("landmark"))));
            int status = row.get("status") == null ? 0 : Integer.parseInt(String.valueOf(row.get("status")));
            item.put("statusName", statusName(status));
            int source = row.get("offlineSource") == null ? 0 : Integer.parseInt(String.valueOf(row.get("offlineSource")));
            item.put("offlineSourceName", source == GoodsConst.OFFLINE_SOURCE_ADMIN ? "管理员强制下架" : "卖家主动下架");
            result.add(item);
        }
        return result;
    }

    private String statusName(int status) {
        return switch (status) {
            case GoodsConst.STATUS_SOLD -> "已售出";
            case GoodsConst.STATUS_OFF_SHELF -> "已下架";
            case GoodsConst.STATUS_EXPIRED -> "已过期";
            case GoodsConst.STATUS_LOCKED -> "已预订";
            default -> "在售";
        };
    }

    /** I09 删除：无未完结订单时删除商品及关联记录。 */
    @Transactional
    public void remove(Long sellerId, Long goodsId) {
        Goods g = goodsMapper.selectById(goodsId);
        checkOwner(g, sellerId);
        // M5 接入后：先查待确认/待买家确认/待面交未完结订单，存在返回 1004
        imageMapper.deleteByGoods(goodsId);
        slotService.clear(goodsId);
        goodsMapper.deleteById(goodsId);
    }

    // ---- 校验 ----

    private Map<String, String> validateBasic(String title, String description, BigDecimal price,
                                               Integer condition, Integer category, String landmark) {
        Map<String, String> errors = new HashMap<>();
        validateCommon(title, description, price, condition, category, errors);
        if (landmark == null || !GoodsConst.LANDMARKS.contains(landmark)) {
            errors.put("landmark", "面交地点须为 P01-P08 地标");
        }
        return errors;
    }

    private void validateCommon(String title, String description, BigDecimal price,
                                Integer condition, Integer category, Map<String, String> errors) {
        if (title == null || title.trim().isEmpty() || title.trim().length() > 40) {
            errors.put("title", "标题为1至40字");
        } else if (SensitiveWords.contains(title)) {
            errors.put("title", "标题含敏感词");
        }
        if (description == null || description.trim().isEmpty() || description.trim().length() > 500) {
            errors.put("description", "描述为1至500字");
        } else if (SensitiveWords.contains(description)) {
            errors.put("description", "描述含敏感词");
        }
        if (price == null || price.compareTo(new BigDecimal("0.01")) < 0
                || price.compareTo(new BigDecimal("9999.00")) > 0 || price.scale() > 2) {
            errors.put("price", "价格为0.01至9999.00、两位小数");
        }
        if (condition == null || !GoodsConst.CONDITIONS.contains(condition)) {
            errors.put("condition", "成色须为五档枚举之一");
        }
        if (category == null || !GoodsConst.CATEGORIES.contains(category)) {
            errors.put("category", "分类须为六类之一");
        }
    }

    private void checkOwner(Goods g, Long sellerId) {
        if (g == null) throw new BizException(1004, "商品不存在");
        if (!g.getSeller().equals(sellerId)) throw new BizException(1003, "无权操作他人商品");
    }

    private void checkOwnerOnSale(Goods g, Long sellerId) {
        checkOwner(g, sellerId);
        if (g.getStatus() != GoodsConst.STATUS_ON_SALE) {
            throw new BizException(1004, "仅在售商品可编辑");
        }
    }

    private List<MeetSlot> parseSlots(String json, Map<String, String> errors) {
        try {
            if (json == null || json.isBlank()) return new ArrayList<>();
            return objectMapper.readValue(json, new TypeReference<List<MeetSlot>>() {});
        } catch (Exception e) {
            errors.put("slots", "时段格式错误");
            return new ArrayList<>();
        }
    }

    private List<LocalDate> parseBlockDates(String json, Map<String, String> errors) {
        try {
            if (json == null || json.isBlank()) return new ArrayList<>();
            return objectMapper.readValue(json, new TypeReference<List<LocalDate>>() {});
        } catch (Exception e) {
            errors.put("blockDates", "排除日期格式错误");
            return new ArrayList<>();
        }
    }
}
