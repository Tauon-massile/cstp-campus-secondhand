-- M1 用户与认证：t_user、t_token_blacklist
-- 引擎 InnoDB，字符集 utf8mb4；可重复执行

CREATE TABLE IF NOT EXISTS t_user (
  user_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  student_no    CHAR(10)     NOT NULL COMMENT '学号，定长10位，首位2，2-5位年级',
  email          VARCHAR(64)  NOT NULL COMMENT '校园邮箱，全局唯一',
  nickname       VARCHAR(20)  NOT NULL COMMENT '昵称2-12字',
  password_hash CHAR(60)     NOT NULL COMMENT 'BCrypt口令哈希，定长60，不落明文',
  phone_hash     CHAR(64)     NULL COMMENT '手机号SHA-256摘要，不存明文',
  avatar         VARCHAR(120) NULL COMMENT '头像相对路径',
  land_mark      CHAR(3)      NULL COMMENT '默认面交地标编码 P01-P08',
  credit         DECIMAL(5,2) NOT NULL DEFAULT 60.00 COMMENT '信用分，无评价保持60.00',
  role           TINYINT      NOT NULL DEFAULT 0 COMMENT '角色 0学生 1管理员',
  status         TINYINT      NOT NULL DEFAULT 0 COMMENT '账号状态 0正常 1封禁',
  register_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  last_login_time DATETIME    NULL COMMENT '最近登录时间',
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_student_no (student_no),
  UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS t_token_blacklist (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  token_hash   CHAR(64)    NOT NULL COMMENT '完整令牌SHA-256十六进制摘要，唯一',
  user_id      BIGINT      NOT NULL COMMENT '作废归属用户',
  invalid_time DATETIME    NOT NULL COMMENT '写入（失效）时刻',
  expire_time  DATETIME    NOT NULL COMMENT '令牌原到期时间，作为清理依据',
  PRIMARY KEY (id),
  UNIQUE KEY uk_token_hash (token_hash),
  KEY idx_expire (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='令牌失效清单';
