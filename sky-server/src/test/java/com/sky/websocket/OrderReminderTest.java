package com.sky.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sky.constant.JwtClaimsConstant;
import com.sky.context.BaseContext;
import com.sky.controller.user.OrderReminderController;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.properties.JwtProperties;
import com.sky.utils.JwtUtil;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 使用模拟的商家连接，实际执行 JWT 解析、消息组装和发送计数。
class OrderReminderTest {
    private final OrderMapper orders = mock(OrderMapper.class);
    private final JwtProperties jwt = new JwtProperties();
    private final ReminderSocket socket = new ReminderSocket(jwt);
    @SuppressWarnings("unchecked")
    private final RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, Object> values = mock(ValueOperations.class);
    private final OrderReminderController controller = new OrderReminderController(orders, socket, redis);
    private final WebSocketSession session = mock(WebSocketSession.class);
    private final Orders order = Orders.builder().id(9L).number("A009")
            .status(Orders.CONFIRMED).payStatus(Orders.PAID).build();

    @BeforeEach
    void login() {
        BaseContext.setCurrentId(7L);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent("order:reminder:7:9", 1, 60, TimeUnit.SECONDS)).thenReturn(true, false, true);
        when(orders.getOwned(9L, 7L)).thenReturn(order);
    }

    @AfterEach
    void cleanup() {
        BaseContext.removeCurrentId();
    }

    private void connect() throws Exception {
        jwt.setAdminSecretKey(UUID.randomUUID().toString());
        HashMap<String, Object> claims = new HashMap<>();
        claims.put(JwtClaimsConstant.EMP_ID, 1L);
        String token = JwtUtil.createJWT(jwt.getAdminSecretKey(), 60000L, claims);
        when(session.isOpen()).thenReturn(true);
        socket.handleTextMessage(session, new TextMessage(token));
    }

    @Test
    void authenticatedMerchantReceivesReminder() throws Exception {
        connect();
        assertEquals(1, controller.reminder(9L).getCode());
        ArgumentCaptor<TextMessage> message = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(message.capture());
        JSONObject body = JSON.parseObject(message.getValue().getPayload());
        assertEquals(2, body.getIntValue("type"));
        assertEquals(9L, body.getLongValue("orderId"));
        assertTrue(body.getString("content").contains("A009"));
    }

    @Test
    void offlineMerchantDoesNotReportSuccess() {
        assertTrue(controller.reminder(9L).getMsg().contains("离线"));
        assertTrue(controller.reminder(9L).getMsg().contains("频繁"));
    }

    @Test
    void sameOrderCanSendAgainAfterExpiry() throws Exception {
        connect();
        assertEquals(1, controller.reminder(9L).getCode());
        assertTrue(controller.reminder(9L).getMsg().contains("频繁"));
        verify(session, times(1)).sendMessage(any());
        // 模拟 Redis 的 Key 到期后，下一次 SET NX 重新成功。
        assertEquals(1, controller.reminder(9L).getCode());
        verify(session, times(2)).sendMessage(any());
    }

    @Test
    void differentOrdersHaveIndependentLimits() throws Exception {
        connect();
        when(orders.getOwned(10L, 7L)).thenReturn(Orders.builder().id(10L).number("A010")
                .status(Orders.TO_BE_CONFIRMED).payStatus(Orders.PAID).build());
        when(values.setIfAbsent("order:reminder:7:10", 1, 60, TimeUnit.SECONDS)).thenReturn(true);
        assertEquals(1, controller.reminder(9L).getCode());
        assertEquals(1, controller.reminder(10L).getCode());
        verify(session, times(2)).sendMessage(any());
    }

    @Test
    void foreignUnpaidAndCompletedOrdersAreNotSent() throws Exception {
        connect();
        assertEquals(0, controller.reminder(8L).getCode());
        order.setPayStatus(Orders.UN_PAID);
        assertEquals(0, controller.reminder(9L).getCode());
        order.setPayStatus(Orders.PAID);
        order.setStatus(Orders.COMPLETED);
        assertEquals(0, controller.reminder(9L).getCode());
        verify(session, never()).sendMessage(any());
        verifyNoInteractions(values);
    }
}
