package com.sky.service;

import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;

public interface UserService {
    // 首次登录时自动注册，返回带数据库主键的用户
    User login(UserLoginDTO userLoginDTO);
}
