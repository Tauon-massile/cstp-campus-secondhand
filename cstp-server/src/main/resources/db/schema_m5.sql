-- M5 交易：t_order 订单、t_order_meet_log 约定变更/关闭日志
-- InnoDB / utf8mb4，可重复执行

CREATE TABLE IF NOT EXISTS t_order (
  order_id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '订单主键',
  buyer_id          BIGINT       NOT NULL COMMENT '买家用户ID',
  seller_id         BIGINT       NOT NULL COMMENT '卖家用户ID',
  goods_id          BIGINT       NOT NULL COMMENT '商品编号',
  meet_date         DATE         NOT NULL COMMENT '约定面交日期',
  slot_seq          TINYINT      NOT NULL COMMENT '约定时段序号，引用 t_meet_slot.seq',
  landmark          CHAR(3)      NOT NULL COMMENT '面交地标 P01-P08',
  status            TINYINT      NOT NULL DEFAULT 0 COMMENT '0待确认1待买家确认2待面交3已完成4已取消5已失效6已关闭',
  close_reason      TINYINT      NULL COMMENT '关闭原因编码，正常进行中为空',
  remark            VARCHAR(100) NULL COMMENT '买家备注，至多100字，屏蔽联系方式',
  change_count      TINYINT      NOT NULL DEFAULT 0 COMMENT '改约次数，全流程限1次',
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  seller_respond_at DATETIME     NULL COMMENT '卖家响应时间（接受/拒绝/改约）',
  buyer_confirm_at  DATETIME     NULL COMMENT '买家确认约定时间',
  finished_at       DATETIME     NULL COMMENT '完成时间',
  closed_at         DATETIME     NULL COMMENT '关闭/取消/失效时间',
  PRIMARY KEY (order_id),
  KEY idx_buyer_status (buyer_id, status),
  KEY idx_seller_status (seller_id, status),
  KEY idx_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表，状态由 U16 状态机统一迁出';

CREATE TABLE IF NOT EXISTS t_order_meet_log (
  log_id      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  order_id    BIGINT       NOT NULL COMMENT '订单编号',
  change_type TINYINT      NOT NULL COMMENT '1改约 2关闭/取消',
  before_value VARCHAR(60) NULL COMMENT '变更前值摘要',
  after_value  VARCHAR(60) NULL COMMENT '变更后值摘要',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (log_id),
  KEY idx_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单约定变更与关闭日志';
