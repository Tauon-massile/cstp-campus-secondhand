package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.MessageService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** I16 GET /api/goods/{id}/messages 留言列表（匿名可读）；I17 POST 发表留言（须登录）。 */
@RestController
@RequestMapping("/api/goods/{id}/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /** I16 留言列表，时间正序分页。 */
    @GetMapping
    public R<Map<String, Object>> list(@PathVariable("id") Long goodsId,
                                       @RequestParam(value = "page", required = false) Integer page) {
        return R.ok(messageService.list(goodsId, page));
    }

    /** I17 发表留言；body: content, parentId(可选)。 */
    @PostMapping
    public R<Map<String, Object>> post(@PathVariable("id") Long goodsId, @RequestBody Map<String, Object> body) {
        Long userId = UserContext.userId();
        if (userId == null) throw new BizException(1002, "未登录或令牌失效");
        String content = body.get("content") == null ? null : String.valueOf(body.get("content"));
        Long parentId = body.get("parentId") == null ? null : Long.valueOf(String.valueOf(body.get("parentId")));
        return R.ok(messageService.post(userId, goodsId, content, parentId));
    }
}
