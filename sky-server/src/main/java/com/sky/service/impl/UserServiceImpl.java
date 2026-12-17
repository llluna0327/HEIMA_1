package com.sky.service.impl;

import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.exception.BaseException;
import com.sky.mapper.UserMapper;
import com.sky.service.UserService;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@Profile("dev")
public class UserServiceImpl implements UserService {
    // 本地模拟微信身份，所有请求共用一个测试账号。
    private static final String DEV_OPENID = "dev_test_user";
    private final UserMapper userMapper;

    public UserServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public User login(UserLoginDTO userLoginDTO) {
        if (userLoginDTO == null || !StringUtils.hasText(userLoginDTO.getCode())) {
            throw new BaseException("登录凭证不能为空");
        }

        // 接入微信后应由服务端用 code 换取 openid。
        User user = userMapper.getByOpenid(DEV_OPENID);
        if (user != null) {
            return user;
        }

        user = User.builder()
                .openid(DEV_OPENID)
                .createTime(LocalDateTime.now())
                .build();
        try {
            // UserMapper 的 @Options 会把自增主键回填到 user.id。
            userMapper.insert(user);
            return user;
        } catch (DuplicateKeyException ex) {
            // 两次首次登录可能同时查不到用户。唯一索引阻止重复注册后，复用已注册的账号。
            User existing = userMapper.getByOpenid(DEV_OPENID);
            if (existing == null) {
                throw ex;
            }
            return existing;
        }
    }
}
