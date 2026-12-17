package com.sky.controller;

import com.sky.dto.OrdersCancelDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.result.Result;
import com.sky.service.OrderCancellationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

// 使用项目已有的两组 JWT 拦截路径，模拟退款入口仅在 dev 注册。
@Profile("dev")
@RestController
@RequiredArgsConstructor
public class OrderCancellationController {
    private final OrderCancellationService service;

    @PutMapping("/user/order/cancel/{id}")
    public Result<Void> cancelOwned(@PathVariable("id") Long id) {
        service.cancelOwned(id);
        return Result.success();
    }

    @PutMapping("/admin/order/rejection")
    public Result<Void> reject(@RequestBody OrdersRejectionDTO dto) {
        service.reject(dto);
        return Result.success();
    }

    @PutMapping("/admin/order/cancel")
    public Result<Void> cancelAccepted(@RequestBody OrdersCancelDTO dto) {
        service.cancelAccepted(dto);
        return Result.success();
    }
}
