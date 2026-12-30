package com.cstp.task;

import com.cstp.constant.GoodsConst;
import com.cstp.entity.Goods;
import com.cstp.mapper.GoodsMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * U08 过期扫描：每日 02:00 将在售且已过可预约截止（book_deadline）的商品置为已过期。
 * 商品状态仅由本任务与 U05 服务出口修改。
 */
@Component
public class GoodsExpireTask {

    private static final Logger log = LoggerFactory.getLogger(GoodsExpireTask.class);

    private final GoodsMapper goodsMapper;

    public GoodsExpireTask(GoodsMapper goodsMapper) {
        this.goodsMapper = goodsMapper;
    }

    /** 每日 02:00 执行；返回本次置为已过期的数量。 */
    @Scheduled(cron = "0 0 2 * * *")
    public int scanExpired() {
        LocalDateTime now = LocalDateTime.now();
        List<Goods> expired = goodsMapper.listExpired(now);
        int count = 0;
        for (Goods g : expired) {
            goodsMapper.updateStatus(g.getGoodsId(), GoodsConst.STATUS_EXPIRED);
            count++;
        }
        if (count > 0) log.info("U08 过期扫描：将 {} 件在售商品置为已过期", count);
        return count;
    }
}
