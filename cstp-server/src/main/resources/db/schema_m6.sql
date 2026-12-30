-- M6 评价：t_review 交易互评
-- InnoDB / utf8mb4，可重复执行

CREATE TABLE IF NOT EXISTS t_review (
  review_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评价主键',
  order_id     BIGINT       NOT NULL COMMENT '订单编号',
  reviewer_id  BIGINT       NOT NULL COMMENT '评价人用户ID（买家或卖家）',
  reviewee_id  BIGINT       NOT NULL COMMENT '被评人用户ID（交易另一方）',
  rating       TINYINT      NOT NULL COMMENT '评分 1 至 5 整数',
  content      VARCHAR(300) NULL COMMENT '评价内容，至多200字，屏蔽联系方式与敏感词',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (review_id),
  UNIQUE KEY uk_order_reviewee (order_id, reviewee_id),
  KEY idx_reviewee_time (reviewee_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易互评，订单加被评人联合唯一，每单每方一次、不可修改';
