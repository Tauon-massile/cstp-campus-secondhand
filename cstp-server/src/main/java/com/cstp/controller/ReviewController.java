package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.CreditService;
import com.cstp.service.ReviewService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** I25 提交评价、I26 评价列表。均须登录。 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final CreditService creditService;

    public ReviewController(ReviewService reviewService, CreditService creditService) {
        this.reviewService = reviewService;
        this.creditService = creditService;
    }

    private Long currentUserId() {
        Long userId = UserContext.userId();
        if (userId == null) throw new BizException(1002, "未登录或令牌失效");
        return userId;
    }

    /** I25 提交评价。body: orderId, rating(1-5), content?。写入成功后触发 U20 重算（不同事务，不阻断）。 */
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long userId = currentUserId();
        Long orderId = body.get("orderId") == null ? null : Long.valueOf(String.valueOf(body.get("orderId")));
        Integer rating = body.get("rating") == null ? null : Integer.valueOf(String.valueOf(body.get("rating")));
        String content = body.get("content") == null ? null : String.valueOf(body.get("content"));

        Map<String, Object> result = reviewService.submit(userId, orderId, rating, content);
        // 评价事务提交后再触发信用分重算；重算失败不回滚评价。
        Object revieweeId = result.get("revieweeId");
        if (revieweeId != null) {
            creditService.recalc(Long.valueOf(String.valueOf(revieweeId)));
        }
        return R.ok(result);
    }

    /** I26 评价列表。query: revieweeId, page。 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam Long revieweeId,
                                       @RequestParam(required = false) Integer page) {
        currentUserId();
        return R.ok(reviewService.list(revieweeId, page));
    }
}
