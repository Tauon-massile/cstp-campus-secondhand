-- M7 后台：t_dict 字典、t_oper_log 操作日志
-- InnoDB / utf8mb4，可重复执行

CREATE TABLE IF NOT EXISTS t_dict (
  dict_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典主键',
  type     VARCHAR(20)  NOT NULL COMMENT '字典类型：category分类/condition成色/landmark地标/report_reason举报原因/close_reason关闭原因',
  code     VARCHAR(20)  NOT NULL COMMENT '字典编码',
  name     VARCHAR(30)  NOT NULL COMMENT '字典名称',
  sort     SMALLINT     NOT NULL DEFAULT 0 COMMENT '排序，小在前',
  enabled  TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用 1启用 0停用',
  PRIMARY KEY (dict_id),
  UNIQUE KEY uk_type_code (type, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='五类字典共用一表，类型加编码联合唯一';

CREATE TABLE IF NOT EXISTS t_oper_log (
  log_id       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  operator_id BIGINT      NOT NULL COMMENT '操作人用户ID（管理员）',
  action      VARCHAR(30) NOT NULL COMMENT '动作：handle_report/offline_goods/ban_user/close_user',
  target      VARCHAR(40) NOT NULL COMMENT '对象，类型加编号拼成文本，不记请求体原文',
  result      TINYINT     NOT NULL COMMENT '结果 1成功 0失败',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (log_id),
  KEY idx_operator_time (operator_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作日志，仅记元数据，不落联系方式与留言原文';

-- 五类字典初始数据（已存在则忽略）
INSERT IGNORE INTO t_dict (type, code, name, sort) VALUES
-- 分类
('category', '1', '教材书籍', 1), ('category', '2', '电子产品', 2),
('category', '3', '生活用品', 3), ('category', '4', '衣物鞋包', 4),
('category', '5', '运动户外', 5), ('category', '6', '其他', 6),
-- 成色
('condition', '1', '全新', 1), ('condition', '2', '九成新', 2),
('condition', '3', '七成新', 3), ('condition', '4', '五成新', 4),
('condition', '5', '五成新以下', 5),
-- 地标
('landmark', 'P01', '南门', 1), ('landmark', 'P02', '图书馆', 2),
('landmark', 'P03', '第一教学楼', 3), ('landmark', 'P04', '食堂', 4),
('landmark', 'P05', '体育馆', 5), ('landmark', 'P06', '宿舍区', 6),
('landmark', 'P07', '第二教学楼', 7), ('landmark', 'P08', '东门', 8),
-- 举报原因
('report_reason', '1', '禁售违禁物品', 1), ('report_reason', '2', '虚假描述或货不对板', 2),
('report_reason', '3', '诈骗或诱导脱离平台', 3), ('report_reason', '4', '违规联系方式或广告', 4),
('report_reason', '5', '不良或侵权内容', 5), ('report_reason', '6', '其他', 6),
-- 关闭原因
('close_reason', '1', '卖家未响应', 1), ('close_reason', '2', '买家未响应', 2),
('close_reason', '3', '面交未达成', 3), ('close_reason', '4', '卖家拒绝', 4),
('close_reason', '5', '买家取消', 5), ('close_reason', '6', '管理员处置', 6),
('close_reason', '7', '商品已被他人预订', 7);

-- 组长账号置为管理员（role 1 管理员 / 0 普通用户）
UPDATE t_user SET role = 1 WHERE user_id = 1;

-- 强制下架来源标记：0 卖家主动 1 管理员强制；管理员下架的商品不可由卖家重新上架
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_goods' AND COLUMN_NAME = 'offline_source');
SET @ddl := IF(@col = 0,
  'ALTER TABLE t_goods ADD COLUMN offline_source TINYINT NOT NULL DEFAULT 0 COMMENT ''下架来源 0卖家主动 1管理员强制''',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
