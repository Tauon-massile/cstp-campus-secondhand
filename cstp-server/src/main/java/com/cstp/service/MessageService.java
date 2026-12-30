package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.constant.InteractionConst;
import com.cstp.entity.Goods;
import com.cstp.entity.Message;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.MessageMapper;
import com.cstp.util.ContactMask;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U13 留言服务（UC09）：站内留言发表与列表。联系方式在入库前正则屏蔽为星号，
 * 同用户同商品每分钟至多 3 条；parent_id 自引用表达回复关系；列表按时间正序分页。
 */
@Service
public class MessageService {

    private final MessageMapper messageMapper;
    private final GoodsMapper goodsMapper;

    public MessageService(MessageMapper messageMapper, GoodsMapper goodsMapper) {
        this.messageMapper = messageMapper;
        this.goodsMapper = goodsMapper;
    }

    /** 发表留言。返回是否被联系方式过滤及提示语。 */
    public Map<String, Object> post(Long userId, Long goodsId, String content, Long parentId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BizException(1001, "商品不存在或已被删除");

        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) throw BizException.field("content", "留言内容不能为空");
        if (text.length() > InteractionConst.MESSAGE_MAX_LEN) {
            throw BizException.field("content", "留言内容至多300字");
        }

        // 频率限制：按服务端时间统计最近 1 分钟条数，不采信前端时间。
        LocalDateTime since = LocalDateTime.now().minusMinutes(1);
        if (messageMapper.countRecent(userId, goodsId, since) >= InteractionConst.MESSAGE_PER_MINUTE) {
            throw new BizException(3002, "留言过于频繁，请稍后再试");
        }

        // 回复关系：被回复留言须存在且属于同一商品。
        if (parentId != null) {
            Message parent = messageMapper.selectById(parentId);
            if (parent == null || !parent.getGoodsId().equals(goodsId)) {
                throw BizException.field("parentId", "被回复的留言不存在");
            }
        }

        // 联系方式在入库之前屏蔽，不先存原文再改。
        ContactMask.Result mask = ContactMask.mask(text);

        Message message = new Message();
        message.setGoodsId(goodsId);
        message.setUserId(userId);
        message.setContent(mask.text());
        message.setParentId(parentId);
        messageMapper.insert(message);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("msgId", message.getMsgId());
        result.put("filtered", mask.changed());
        result.put("message", mask.changed() ? "内容含联系方式，已屏蔽后发布" : null);
        return result;
    }

    /** 留言列表：时间正序分页，含留言人昵称、头像、内容与回复关系。 */
    public Map<String, Object> list(Long goodsId, Integer page) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BizException(1001, "商品不存在或已被删除");

        int pageNo = page == null || page < 1 ? 1 : page;
        int size = InteractionConst.PAGE_SIZE;
        int offset = (pageNo - 1) * size;

        List<Map<String, Object>> rows = messageMapper.listByGoods(goodsId, offset, size);
        long total = messageMapper.countByGoods(goodsId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", rows);
        result.put("total", total);
        result.put("page", pageNo);
        result.put("totalPages", (int) Math.ceil(total * 1.0 / size));
        return result;
    }
}
