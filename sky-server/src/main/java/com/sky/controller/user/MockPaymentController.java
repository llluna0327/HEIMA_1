package com.sky.controller.user;

import com.sky.dto.OrdersPaymentDTO;
import com.sky.result.Result;
import com.sky.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

// 只在开发环境注册模拟支付入口，沿用 /user/** 的 JWT 校验。
@Profile("dev")
@RestController
@RequestMapping("/user/order")
@RequiredArgsConstructor
public class MockPaymentController {
    private final OrderService orderService;

    @PutMapping("/payment")
    public Result<Void> payment(@RequestBody OrdersPaymentDTO dto) {
        orderService.payment(dto);
        return Result.success();
    }
}
