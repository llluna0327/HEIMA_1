package com.sky.controller.user;

import com.alibaba.fastjson.JSON;
import com.sky.context.BaseContext;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.result.Result;
import com.sky.websocket.ReminderSocket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/user/order")
@RequiredArgsConstructor
@Profile("dev")
public class OrderReminderController {
    private final OrderMapper orderMapper;
    private final ReminderSocket reminderSocket;
    private final RedisTemplate<String, Object> redisTemplate;

    @GetMapping("/reminder/{id}")
    public Result<Void> reminder(@PathVariable("id") Long id) {
        // 从登录上下文获取身份，查询时同时限制订单归属。
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        Orders order = orderMapper.getOwned(id, userId);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 只有已付款、仍在处理中的订单允许催单。
        boolean active = Orders.TO_BE_CONFIRMED.equals(order.getStatus())
                || Orders.CONFIRMED.equals(order.getStatus())
                || Orders.DELIVERY_IN_PROGRESS.equals(order.getStatus());
        if (!active || !Orders.PAID.equals(order.getPayStatus())) {
            return Result.error("当前订单无法催单");
        }

        // 先验归属和状态，再按用户与订单限流。写入和设置过期时间由 Redis 一次完成。
        // 本次请求即使遇到商家离线也占用 60 秒，避免连续点击反复触发发送。
        String key = "order:reminder:" + userId + ":" + id;
        Boolean allowed = redisTemplate.opsForValue().setIfAbsent(key, 1, 60, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(allowed)) {
            return Result.error("催单过于频繁，请稍后再试");
        }

        // 与来单提醒共用商家连接，type = 2 表示催单。
        Map<String, Object> message = new HashMap<>();
        message.put("type", 2);
        message.put("orderId", id);
        message.put("content", "用户正在催单，订单号：" + order.getNumber());

        int sent = reminderSocket.sendToAll(JSON.toJSONString(message));
        if (sent == 0) {
            return Result.error("商家暂时离线或消息发送失败，请稍后重试");
        }
        return Result.success();
    }
}
