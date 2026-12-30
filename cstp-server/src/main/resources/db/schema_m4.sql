-- M4 互动：t_favorite 收藏、t_message 留言、t_report 举报
-- InnoDB / utf8mb4，可重复执行

CREATE TABLE IF NOT EXISTS t_favorite (
  fav_id    BIGINT   NOT NULL AUTO_INCREMENT COMMENT '收藏主键',
  user_id   BIGINT   NOT NULL COMMENT '收藏用户ID',
  goods_id  BIGINT   NOT NULL COMMENT '商品编号',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (fav_id),
  UNIQUE KEY uk_user_goods (user_id, goods_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏关系，用户加商品联合唯一';

CREATE TABLE IF NOT EXISTS t_message (
  msg_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '留言主键',
  goods_id   BIGINT      NOT NULL COMMENT '商品编号',
  user_id    BIGINT      NOT NULL COMMENT '留言人用户ID',
  content    VARCHAR(500) NOT NULL COMMENT '屏蔽联系方式后的留言内容，至多300字',
  parent_id  BIGINT      NULL COMMENT '被回复留言编号，空为一级留言',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '留言时间',
  PRIMARY KEY (msg_id),
  KEY idx_goods_time (goods_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内留言，parent_id 自引用回复关系';

CREATE TABLE IF NOT EXISTS t_report (
  report_id    BIGINT      NOT NULL AUTO_INCREMENT COMMENT '举报受理编号',
  target_type  TINYINT     NOT NULL COMMENT '对象类型1商品2用户',
  target_id    BIGINT      NOT NULL COMMENT '对象编号，弱引用不设外键',
  reporter_id  BIGINT      NOT NULL COMMENT '举报人用户ID',
  reason       TINYINT     NOT NULL COMMENT '举报原因1-6类字典编码',
  note         VARCHAR(300) NULL COMMENT '举报说明，屏蔽联系方式，至多200字',
  status       TINYINT     NOT NULL DEFAULT 0 COMMENT '0待处理1已通过2已驳回，处置由U21完成',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '受理时间',
  PRIMARY KEY (report_id),
  KEY idx_reporter_target (reporter_id, target_type, target_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报待处置队列，不设外键';
