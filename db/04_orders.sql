-- 在 sky_take_out 中执行。订单保留下单时的收货信息和商品快照。
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    number VARCHAR(50) NOT NULL COMMENT '订单号',
    status INT NOT NULL DEFAULT 1 COMMENT '1待付款 2待接单 3已接单 4派送中 5已完成 6已取消',
    user_id BIGINT NOT NULL COMMENT '下单用户',
    address_book_id BIGINT NOT NULL COMMENT '地址簿ID',
    order_time DATETIME NOT NULL COMMENT '下单时间',
    checkout_time DATETIME COMMENT '结账时间',
    pay_method INT NOT NULL DEFAULT 1 COMMENT '支付方式',
    pay_status TINYINT NOT NULL DEFAULT 0 COMMENT '0未支付 1已支付 2退款',
    amount DECIMAL(10,2) NOT NULL COMMENT '订单金额',
    remark VARCHAR(100),
    phone VARCHAR(11),
    address VARCHAR(512) COMMENT '下单时的完整收货地址',
    user_name VARCHAR(32),
    consignee VARCHAR(50),
    cancel_reason VARCHAR(255),
    rejection_reason VARCHAR(255),
    cancel_time DATETIME,
    estimated_delivery_time DATETIME,
    delivery_status TINYINT NOT NULL DEFAULT 1 COMMENT '1立即送出 0选择具体时间',
    delivery_time DATETIME,
    pack_amount INT DEFAULT 0 COMMENT '打包费',
    tableware_number INT DEFAULT 0 COMMENT '餐具数量',
    tableware_status TINYINT NOT NULL DEFAULT 1 COMMENT '1按餐量提供 0选择具体数量',
    UNIQUE KEY uk_order_number (number),
    KEY idx_user_time (user_id, order_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE IF NOT EXISTS order_detail (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(64) COMMENT '下单时的商品名称',
    image VARCHAR(500),
    order_id BIGINT NOT NULL COMMENT '订单主键',
    dish_id BIGINT,
    setmeal_id BIGINT,
    dish_flavor VARCHAR(255),
    number INT NOT NULL DEFAULT 1 COMMENT '数量',
    amount DECIMAL(10,2) NOT NULL COMMENT '下单时的商品单价',
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';
