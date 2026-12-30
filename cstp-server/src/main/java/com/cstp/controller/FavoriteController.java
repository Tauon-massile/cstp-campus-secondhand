package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.FavoriteService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** I14 POST/DELETE /api/favorites/{goodsId} 收藏与取消；I15 GET /api/favorites 本人收藏列表。 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    private Long currentUser() {
        Long userId = UserContext.userId();
        if (userId == null) throw new BizException(1002, "未登录或令牌失效");
        return userId;
    }

    /** I14 收藏。 */
    @PostMapping("/{goodsId}")
    public R<Map<String, Object>> favorite(@PathVariable Long goodsId) {
        return R.ok(favoriteService.toggle(currentUser(), goodsId, true));
    }

    /** I14 取消收藏。 */
    @DeleteMapping("/{goodsId}")
    public R<Map<String, Object>> unfavorite(@PathVariable Long goodsId) {
        return R.ok(favoriteService.toggle(currentUser(), goodsId, false));
    }

    /** I15 本人收藏列表。 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(value = "page", required = false) Integer page) {
        return R.ok(favoriteService.list(currentUser(), page));
    }
}
