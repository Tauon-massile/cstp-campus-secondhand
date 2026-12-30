package com.cstp.service;

import com.cstp.constant.ReviewConst;
import com.cstp.mapper.ReviewMapper;
import com.cstp.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * U20 信用分折算（UC13）：被 U19 评价写入成功后触发重算，被 U10 读取展示。
 * 收集该用户收到的全部评分做算术平均，按 平均 ÷ 5 × 100 折算百分制，保留两位小数写回 t_user.credit。
 * 与 U19 评价写入不在同一事务；重算失败不回滚评价，由下次触发补算。
 */
@Service
public class CreditService {

    private static final Logger log = LoggerFactory.getLogger(CreditService.class);

    private final ReviewMapper reviewMapper;
    private final UserMapper userMapper;

    public CreditService(ReviewMapper reviewMapper, UserMapper userMapper) {
        this.reviewMapper = reviewMapper;
        this.userMapper = userMapper;
    }

    /**
     * 重算指定用户信用分。无评分保持 60.00，不折算为 0；仅写信用分字段，不改用户状态。
     * 方法内捕获持久化异常并记录，向上抛出交由调用方决定是否阻断——评价路径上不阻断评价写入。
     */
    public void recalc(Long revieweeId) {
        if (revieweeId == null) return;
        List<Integer> ratings = reviewMapper.listRatings(revieweeId);
        BigDecimal credit;
        if (ratings == null || ratings.isEmpty()) {
            // 无评价：基线 60.00，不显示 0 分。
            credit = new BigDecimal(ReviewConst.DEFAULT_CREDIT);
        } else {
            int sum = ratings.stream().mapToInt(Integer::intValue).sum();
            BigDecimal avg = BigDecimal.valueOf(sum).divide(
                    BigDecimal.valueOf(ratings.size()), 4, RoundingMode.HALF_UP);
            // 平均 ÷ 5 × 100 = 平均 × 20。
            credit = avg.multiply(BigDecimal.valueOf(20)).setScale(2, RoundingMode.HALF_UP);
        }
        try {
            userMapper.updateCredit(revieweeId, credit);
        } catch (Exception e) {
            log.warn("信用分重算失败（userId={}），待下次触发补算：{}", revieweeId, e.getMessage());
        }
    }
}
