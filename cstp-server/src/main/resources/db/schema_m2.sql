-- M2 商品管理：t_goods、t_goods_image、t_meet_slot、t_block_date
-- InnoDB / utf8mb4，可重复执行

CREATE TABLE IF NOT EXISTS t_goods (
  goods_id      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '商品主键',
  seller        BIGINT       NOT NULL COMMENT '卖家用户ID',
  title         VARCHAR(60)  NOT NULL COMMENT '标题，至多40字',
  description   VARCHAR(2000) NOT NULL COMMENT '描述，至多500字',
  price         DECIMAL(8,2) NOT NULL COMMENT '价格0.01-9999.00',
  `condition`   TINYINT      NOT NULL COMMENT '成色1全新2九成新3七成新4五成新5五成新以下',
  category      SMALLINT     NOT NULL COMMENT '分类1教材2电子3生活4衣物5运动6其他',
  landmark      CHAR(3)      NOT NULL COMMENT '面交地标P01-P08，发布后不可改',
  status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0在售1已售出2已下架3已过期4已预订',
  listed_at     DATETIME     NULL COMMENT '上架时间',
  book_deadline DATETIME     NULL COMMENT '可预约截止=上架+14天，写入时算定',
  version       INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  offline_source TINYINT     NOT NULL DEFAULT 0 COMMENT '下架来源 0卖家主动 1管理员强制（管理员下架不可重新上架）',
  PRIMARY KEY (goods_id),
  KEY idx_status_cat_listed (status, category, listed_at),
  KEY idx_status_deadline (status, book_deadline),
  KEY idx_price (price),
  KEY idx_seller (seller)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

CREATE TABLE IF NOT EXISTS t_goods_image (
  image_id  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '图片主键',
  goods_id  BIGINT      NOT NULL COMMENT '商品编号',
  path      VARCHAR(120) NOT NULL COMMENT '相对路径',
  seq       TINYINT     NOT NULL DEFAULT 1 COMMENT '序号1-5',
  PRIMARY KEY (image_id),
  KEY idx_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表，二进制不入库';

CREATE TABLE IF NOT EXISTS t_meet_slot (
  slot_id       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '时段主键',
  goods_id      BIGINT      NOT NULL COMMENT '商品编号',
  weekday_type  TINYINT     NOT NULL COMMENT '星期类型1工作日2周末3每天',
  start_time    VARCHAR(5)  NOT NULL COMMENT '开始HH:MM',
  end_time      VARCHAR(5)  NOT NULL COMMENT '结束HH:MM',
  seq           TINYINT     NOT NULL DEFAULT 1 COMMENT '序号1-3',
  PRIMARY KEY (slot_id),
  KEY idx_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='可面交时段，每件至多3段';

CREATE TABLE IF NOT EXISTS t_block_date (
  block_id  BIGINT     NOT NULL AUTO_INCREMENT COMMENT '排除日期主键',
  goods_id  BIGINT     NOT NULL COMMENT '商品编号',
  block_date DATE       NOT NULL COMMENT '不可面交日期',
  PRIMARY KEY (block_id),
  UNIQUE KEY uk_goods_date (goods_id, block_date),
  KEY idx_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排除日期，至多10个';
