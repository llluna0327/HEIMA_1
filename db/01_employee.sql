-- 仅供本机教学使用。新库若已存在会报错，请停止并核对，不要清空已有库。
CREATE DATABASE sky_lab_01 CHARACTER SET utf8mb4;
USE sky_lab_01;
CREATE TABLE employee (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  sex CHAR(1) NOT NULL,
  id_number VARCHAR(32) NOT NULL,
  status INT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_user BIGINT NOT NULL DEFAULT 1,
  update_user BIGINT NOT NULL DEFAULT 1
) ENGINE=InnoDB;
-- 仅匹配课程登录代码的旧摘要算法。全为虚构练习记录。
INSERT INTO employee (id,name,username,password,phone,sex,id_number,status) VALUES
(1,'管理员','admin',MD5('SkyLab01!'),'00000000001','1','LAB001',1),
(2,'林一','lin1',MD5('SkyLab01!'),'00000000002','1','LAB002',1),
(3,'林二','lin2',MD5('SkyLab01!'),'00000000003','0','LAB003',0);
SELECT id,name,username,status FROM employee ORDER BY id;
