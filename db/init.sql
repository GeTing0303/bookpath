CREATE DATABASE IF NOT EXISTS bookpath CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE bookpath;

CREATE TABLE IF NOT EXISTS account (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(32) NOT NULL UNIQUE COMMENT '用户名，忽略大小写',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 摘要',
  nickname VARCHAR(40) NOT NULL COMMENT '显示昵称',
  phone VARCHAR(11) NOT NULL DEFAULT '' COMMENT '联系手机',
  role ENUM('USER','OPERATOR','ADMIN') NOT NULL DEFAULT 'USER' COMMENT '角色'
) ENGINE=InnoDB COMMENT='账号';

CREATE TABLE IF NOT EXISTS category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '分类ID',
  parent_id BIGINT NULL COMMENT '父分类，空为根',
  name VARCHAR(40) NOT NULL UNIQUE COMMENT '分类名称',
  FOREIGN KEY (parent_id) REFERENCES category(id)
) ENGINE=InnoDB COMMENT='两级图书分类';

CREATE TABLE IF NOT EXISTS book (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '图书ID',
  category_id BIGINT NOT NULL COMMENT '所属分类',
  title VARCHAR(100) NOT NULL COMMENT '书名',
  author VARCHAR(70) NOT NULL COMMENT '作者',
  publisher VARCHAR(70) NOT NULL COMMENT '出版社',
  summary TEXT NOT NULL COMMENT '简介',
  cover VARCHAR(255) NOT NULL COMMENT '同源封面路径',
  active BOOLEAN NOT NULL COMMENT '已上架',
  featured BOOLEAN NOT NULL COMMENT '首页推荐',
  deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT '逻辑删除标志',
  INDEX ix_book_category (category_id, active, deleted, id),
  INDEX ix_book_featured (active, featured, deleted, id),
  FOREIGN KEY (category_id) REFERENCES category(id)
) ENGINE=InnoDB COMMENT='商品 SPU';

CREATE TABLE IF NOT EXISTS sku (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '规格ID',
  book_id BIGINT NOT NULL COMMENT '所属商品',
  label VARCHAR(60) NOT NULL COMMENT '装帧或版本',
  price DECIMAL(9,2) NOT NULL CHECK (price > 0) COMMENT '当前单价',
  stock INT NOT NULL CHECK (stock >= 0) COMMENT '可售数量',
  active BOOLEAN NOT NULL COMMENT '规格可见',
  INDEX ix_sku_book (book_id, active, id),
  FOREIGN KEY (book_id) REFERENCES book(id)
) ENGINE=InnoDB COMMENT='图书 SKU';

CREATE TABLE IF NOT EXISTS address (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '地址ID',
  user_id BIGINT NOT NULL COMMENT '所属账号',
  recipient VARCHAR(40) NOT NULL COMMENT '收件人',
  phone VARCHAR(11) NOT NULL COMMENT '收件电话',
  detail VARCHAR(180) NOT NULL COMMENT '详细地址',
  is_default BOOLEAN NOT NULL DEFAULT FALSE COMMENT '默认地址标志',
  default_owner BIGINT GENERATED ALWAYS AS (IF(is_default,user_id,NULL)) VIRTUAL COMMENT '默认地址时等于用户ID',
  UNIQUE KEY ux_address_default (default_owner),
  INDEX ix_address_owner (user_id, id),
  FOREIGN KEY (user_id) REFERENCES account(id)
) ENGINE=InnoDB COMMENT='收货地址';

CREATE TABLE IF NOT EXISTS cart_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '购物车行ID',
  user_id BIGINT NOT NULL COMMENT '所属账号',
  sku_id BIGINT NOT NULL COMMENT '所选规格',
  quantity INT NOT NULL CHECK (quantity BETWEEN 1 AND 99) COMMENT '数量',
  selected BOOLEAN NOT NULL DEFAULT TRUE COMMENT '已勾选',
  UNIQUE KEY ux_cart_owner_sku (user_id, sku_id),
  FOREIGN KEY (user_id) REFERENCES account(id),
  FOREIGN KEY (sku_id) REFERENCES sku(id)
) ENGINE=InnoDB COMMENT='购物车';

CREATE TABLE IF NOT EXISTS shop_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '订单主键',
  user_id BIGINT NOT NULL COMMENT '下单账号',
  order_no VARCHAR(40) NOT NULL UNIQUE COMMENT '对外订单号',
  status ENUM('PENDING','PAID','SHIPPED','COMPLETED','CANCELLED') NOT NULL COMMENT '当前状态',
  total DECIMAL(14,2) NOT NULL COMMENT '提交时应付金额',
  recipient VARCHAR(40) NOT NULL COMMENT '收件人快照',
  phone VARCHAR(11) NOT NULL COMMENT '电话快照',
  address VARCHAR(180) NOT NULL COMMENT '地址快照',
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '下单时间',
  expires_at TIMESTAMP(6) NOT NULL COMMENT '付款截止时间',
  paid_at TIMESTAMP(6) NULL COMMENT '模拟支付时间',
  shipped_at TIMESTAMP(6) NULL COMMENT '发货时间',
  completed_at TIMESTAMP(6) NULL COMMENT '确认收货时间',
  cancelled_at TIMESTAMP(6) NULL COMMENT '取消时间',
  INDEX ix_order_owner (user_id, id),
  INDEX ix_order_expiry (status, expires_at, id),
  INDEX ix_order_created (created_at),
  INDEX ix_order_paid (paid_at),
  FOREIGN KEY (user_id) REFERENCES account(id)
) ENGINE=InnoDB COMMENT='订单主表';

CREATE TABLE IF NOT EXISTS order_line (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '明细主键',
  order_id BIGINT NOT NULL COMMENT '订单主表ID',
  sku_id BIGINT NOT NULL COMMENT '原规格ID，供回补库存',
  title VARCHAR(100) NOT NULL COMMENT '书名快照',
  label VARCHAR(60) NOT NULL COMMENT '规格快照',
  price DECIMAL(9,2) NOT NULL COMMENT '成交单价',
  quantity INT NOT NULL CHECK (quantity > 0) COMMENT '购买册数',
  INDEX ix_line_order (order_id, id),
  FOREIGN KEY (order_id) REFERENCES shop_order(id),
  FOREIGN KEY (sku_id) REFERENCES sku(id)
) ENGINE=InnoDB COMMENT='订单明细';

INSERT IGNORE INTO category(id,parent_id,name) VALUES (1,NULL,'人文与文学'),(2,NULL,'技术与设计'),(3,NULL,'生活与自然');
INSERT IGNORE INTO category(id,parent_id,name) VALUES (4,1,'小说'),(5,1,'散文'),(6,2,'编程'),(7,2,'视觉设计'),(8,3,'自然观察'),(9,3,'生活方式');
INSERT IGNORE INTO book(id,category_id,title,author,publisher,summary,cover,active,featured) VALUES
(1,4,'海边的邮局','林南','书径出版','海风吹过旧邮局的木窗，一封始终没有寄出的信，把三代人的故事连在一起。','/covers/post.png',1,1),
(2,8,'树木观察手记','叶行','书径出版','从居民区的一棵树出发，认识叶序、树皮、冬芽和城市里熟悉的季节变化。','/covers/trees.png',1,1),
(3,6,'网页构建指南','陈舟','微光技术社','从数据与界面建立联系的第一行代码起，循序练习组件、路由与网络请求。','/covers/web.png',1,1),
(4,7,'日常的版式','杜晴','格物设计社','借助书封、票根与展签理解网格、留白、字号关系和阅读顺序。','/covers/design.png',1,1),
(5,5,'窗台来信','唐眠','书径出版','写给慢下来的人，从窗台光影、小区花园与每一顿早餐开始。','/covers/letters.png',1,0),
(6,9,'清晨的厨房','宋米','拾间工作室','把一周的常备食材和早晨的十分钟整理成可以重复使用的菜单。','/covers/kitchen.png',1,0),
(7,4,'河流之后','王北','书径出版','两个陌生人沿同一条河旅行，分别追寻一段逐渐模糊的家族记忆。','/covers/river.png',1,0),
(8,8,'沿海观鸟','许昕','拾间工作室','结合潮汐、地形和季节选取观察点，记录沿海常见鸟类。','/covers/birds.png',1,0);
INSERT IGNORE INTO sku(id,book_id,label,price,stock,active) VALUES
(1,1,'平装',39.90,32,1),(2,1,'布面精装',69.00,12,1),(3,2,'平装',45.00,24,1),(4,2,'精装',78.00,8,1),
(5,3,'第2版 平装',59.00,18,1),(6,3,'第2版 精装',89.00,10,1),(7,4,'平装',49.00,30,1),(8,5,'平装',36.00,20,1),
(9,6,'平装',42.00,25,1),(10,7,'平装',48.00,18,1),(11,8,'口袋版',32.00,24,1);

INSERT IGNORE INTO account(username,password_hash,nickname,role) VALUES
('reader','$2a$10$kHuf2MnANiZ9ZeB3MJ1kReG2XwQfoWEePR/aS0.FBHZi0ZNqj6ghO','书径读者','USER'),
('admin','$2a$10$1.7pxC5GXxmNcGPzFOajLel7omIH7NYQFwQlUUSspqxZUbM7v.13.','书径管理员','ADMIN'),
('operator','$2a$10$rpKijmUKQtRmvuCohBGSgeUQSLRqnNW9A9zts1Dhbt3M/6TU0maVC','书径运营员','OPERATOR');
INSERT INTO address(user_id,recipient,phone,detail,is_default) SELECT id,'演示读者','13800138000','江苏省南京市书径路 18 号',1 FROM account a WHERE a.username='reader' AND NOT EXISTS(SELECT 1 FROM address WHERE user_id=a.id);

