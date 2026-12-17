-- 在 sky_take_out 中执行，保留已有表和数据。
CREATE TABLE IF NOT EXISTS address_book (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '所属用户',
    consignee VARCHAR(50) COMMENT '收货人',
    sex VARCHAR(2),
    phone VARCHAR(11) NOT NULL,
    province_code VARCHAR(12),
    province_name VARCHAR(32),
    city_code VARCHAR(12),
    city_name VARCHAR(32),
    district_code VARCHAR(12),
    district_name VARCHAR(32),
    detail VARCHAR(200) COMMENT '详细地址',
    label VARCHAR(100),
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '0 普通地址，1 默认地址',
    KEY idx_user_default (user_id, is_default)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='地址簿';
