package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.entity.Goods;
import com.cstp.service.GoodsService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** I06 发布、I07 编辑、I08 上下架、I09 删除。 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    /** I06 发布：multipart 表单，文字字段 + 图片文件。 */
    @PostMapping
    public R<Map<String, Object>> publish(@RequestParam("title") String title,
                                          @RequestParam("description") String description,
                                          @RequestParam("price") String price,
                                          @RequestParam("condition") Integer condition,
                                          @RequestParam("category") Integer category,
                                          @RequestParam("landmark") String landmark,
                                          @RequestParam(value = "slots", required = false) String slots,
                                          @RequestParam(value = "blockDates", required = false) String blockDates,
                                          @RequestParam(value = "images", required = false) MultipartFile[] images) {
        Long seller = UserContext.userId();
        try {
            BigDecimal p = new BigDecimal(price.trim());
            Long id = goodsService.publish(seller, title, description, p, condition, category,
                    landmark, slots, blockDates, images);
            return R.ok(Map.of("goodsId", id));
        } catch (NumberFormatException e) {
            throw new BizException(Map.of("price", "价格格式非法"));
        } catch (Exception e) {
            if (e instanceof BizException b) throw b;
            throw new BizException(4001, "发布失败：" + e.getMessage());
        }
    }

    /** I07 编辑：面交地点不可改。 */
    @PutMapping("/{id}")
    public R<Goods> edit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long seller = UserContext.userId();
        BigDecimal price;
        try {
            price = new BigDecimal(String.valueOf(body.get("price")));
        } catch (Exception e) {
            throw new BizException(Map.of("price", "价格格式非法"));
        }
        Goods g = goodsService.edit(seller, id,
                (String) body.get("title"), (String) body.get("description"), price,
                body.get("condition") == null ? null : Integer.valueOf(String.valueOf(body.get("condition"))),
                body.get("category") == null ? null : Integer.valueOf(String.valueOf(body.get("category"))));
        return R.ok(g);
    }

    /** 卖家自有商品列表（只读）。 */
    @GetMapping("/mine")
    public R<List<Map<String, Object>>> mine() {
        return R.ok(goodsService.listMine(UserContext.userId()));
    }

    /** I08 上下架：action=off 下架 / on 重新上架。 */
    @PostMapping("/{id}/status")
    public R<Goods> changeStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return R.ok(goodsService.changeStatus(UserContext.userId(), id, body.get("action")));
    }

    /** I09 删除。 */
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        goodsService.remove(UserContext.userId(), id);
        return R.ok(null);
    }
}
