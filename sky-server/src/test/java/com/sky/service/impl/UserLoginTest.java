package com.sky.service.impl;

import com.sky.constant.JwtClaimsConstant;
import com.sky.controller.user.UserController;
import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.exception.BaseException;
import com.sky.mapper.UserMapper;
import com.sky.properties.JwtProperties;
import com.sky.utils.JwtUtil;
import com.sky.vo.UserLoginVO;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserLoginTest {
    private final UserMapper mapper = mock(UserMapper.class);
    private final UserServiceImpl service = new UserServiceImpl(mapper);
    private final JwtProperties jwt = new JwtProperties();
    private final UserController controller = new UserController(service, jwt);

    private UserLoginDTO request() {
        UserLoginDTO dto = new UserLoginDTO();
        dto.setCode("test");
        return dto;
    }

    @Test
    void firstLoginSignsTokenWithGeneratedId() {
        jwt.setUserSecretKey(UUID.randomUUID().toString());
        jwt.setUserTtl(7200000L);
        // 模拟 MyBatis 回填主键，验证令牌里的用户 ID 来自数据库。
        doAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(42L);
            return null;
        }).when(mapper).insert(any(User.class));
        UserLoginVO vo = controller.login(request()).getData();
        assertEquals(42L, vo.getId());
        Object id = JwtUtil.parseJWT(jwt.getUserSecretKey(), vo.getToken()).get(JwtClaimsConstant.USER_ID);
        assertEquals(42L, ((Number) id).longValue());
    }

    @Test
    void existingUserIsNotRegisteredAgain() {
        User existing = User.builder().id(42L).build();
        when(mapper.getByOpenid("dev_test_user")).thenReturn(existing);
        assertSame(existing, service.login(request()));
        verify(mapper, never()).insert(any());
    }

    @Test
    void concurrentRegistrationReusesExistingUser() {
        User existing = User.builder().id(42L).build();
        when(mapper.getByOpenid("dev_test_user")).thenReturn(null, existing);
        doThrow(new DuplicateKeyException("uk_openid")).when(mapper).insert(any());
        assertSame(existing, service.login(request()));
    }

    @Test
    void rejectsBlankCodeAndUnresolvedSecretBeforeDatabaseAccess() {
        assertThrows(BaseException.class, () -> service.login(new UserLoginDTO()));
        jwt.setUserSecretKey("${SKY_USER_JWT_SECRET}");
        assertThrows(BaseException.class, () -> controller.login(request()));
        verifyNoInteractions(mapper);
    }
}
