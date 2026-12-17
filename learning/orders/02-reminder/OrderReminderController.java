package com.sky.controller.user;

import com.sky.context.BaseContext;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.result.Result;
import com.sky.websocket.ReminderSocket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
@RequiredArgsConstructor
public class OrderReminderController {
    private final OrderMapper orders;
    private final ReminderSocket socket;

    // 沿用课程接口路径。提醒只发给当前在线的商家，不修改订单状态。
    @GetMapping("/user/order/reminder/{id}")
    public Result<Void> reminder(@PathVariable("id") Long id) {
        Orders order = orders.getOwned(id, BaseContext.getCurrentId());
        if (order == null) return Result.error("订单不存在");
        boolean active = Orders.TO_BE_CONFIRMED.equals(order.getStatus())
                || Orders.CONFIRMED.equals(order.getStatus())
                || Orders.DELIVERY_IN_PROGRESS.equals(order.getStatus());
        if (!active || !Orders.PAID.equals(order.getPayStatus())) {
            return Result.error("当前订单无法催单");
        }
        if (socket.notifyAdmins(id) == 0) return Result.error("商家暂未在线");
        return Result.success();
    }
}
