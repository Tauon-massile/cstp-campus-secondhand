package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.MeetChangeService;
import com.cstp.service.OrderCreateService;
import com.cstp.service.OrderStateService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/** I19/I20/I21 订单接口；I22/I23/I24 状态迁移接口。均须登录。 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderCreateService orderCreateService;
    private final OrderStateService stateService;
    private final MeetChangeService meetChangeService;

    public OrderController(OrderCreateService orderCreateService, OrderStateService stateService,
                           MeetChangeService meetChangeService) {
        this.orderCreateService = orderCreateService;
        this.stateService = stateService;
        this.meetChangeService = meetChangeService;
    }

    private Long currentUserId() {
        Long userId = UserContext.userId();
        if (userId == null) throw new BizException(1002, "未登录或令牌失效");
        return userId;
    }

    /** I19 下单。body: goodsId, meetDate(yyyy-MM-dd), slotSeq, remark(可选)。 */
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long userId = currentUserId();
        Long goodsId = body.get("goodsId") == null ? null : Long.valueOf(String.valueOf(body.get("goodsId")));
        Integer slotSeq = body.get("slotSeq") == null ? null : Integer.valueOf(String.valueOf(body.get("slotSeq")));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        LocalDate meetDate;
        try {
            meetDate = body.get("meetDate") == null ? null : LocalDate.parse(String.valueOf(body.get("meetDate")));
        } catch (Exception e) {
            throw BizException.field("meetDate", "日期格式应为 yyyy-MM-dd");
        }
        return R.ok(orderCreateService.create(userId, goodsId, meetDate, slotSeq, remark));
    }

    /** I20 订单列表。query: role(buyer/seller), status(可选), page。 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(defaultValue = "buyer") String role,
                                       @RequestParam(required = false) Integer status,
                                       @RequestParam(defaultValue = "1") int page) {
        Long userId = currentUserId();
        return R.ok(orderCreateService.list(userId, role, status, page));
    }

    /** I21 订单详情。 */
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        Long userId = currentUserId();
        return R.ok(orderCreateService.detail(userId, id));
    }

    /** I22 卖家响应：accept 接受 / reject 拒绝 / change 改约（改约带新日期与时段）。 */
    @PostMapping("/{id}/respond")
    public R<Map<String, Object>> respond(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long userId = currentUserId();
        String action = String.valueOf(body.get("action"));
        if ("change".equals(action)) {
            LocalDate newDate;
            Integer newSlotSeq = body.get("slotSeq") == null ? null : Integer.valueOf(String.valueOf(body.get("slotSeq")));
            try {
                newDate = body.get("meetDate") == null ? null : LocalDate.parse(String.valueOf(body.get("meetDate")));
            } catch (Exception e) {
                throw BizException.field("meetDate", "日期格式应为 yyyy-MM-dd");
            }
            return R.ok(meetChangeService.change(id, userId, newDate, newSlotSeq));
        }
        return R.ok(stateService.respond(id, userId, action));
    }

    /** I23 买家动作：confirm 确认约定 / rejectChange 拒绝改约 / cancel 取消订单。 */
    @PostMapping("/{id}/confirm")
    public R<Map<String, Object>> confirm(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long userId = currentUserId();
        String action = String.valueOf(body.get("action"));
        return R.ok(stateService.confirm(id, userId, action));
    }

    /** I24 待面交：finish 确认完成 / unreach 标记未达成。 */
    @PostMapping("/{id}/finish")
    public R<Map<String, Object>> finish(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long userId = currentUserId();
        String action = String.valueOf(body.get("action"));
        return R.ok(stateService.finish(id, userId, action));
    }
}
