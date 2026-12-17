package com.sky.controller.user;

import com.sky.dto.OrdersSubmitDTO;
import com.sky.result.PageResult;
import com.sky.vo.OrderVO;
import com.sky.result.Result;
import com.sky.service.OrderService;
import com.sky.vo.OrderSubmitVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController("userOrderController")
@RequestMapping("/user/order")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @GetMapping("/historyOrders")
    public Result<PageResult> history(@RequestParam("page") int page,
                                      @RequestParam("pageSize") int pageSize,
                                      @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(orderService.history(page, pageSize, status));
    }

    @GetMapping("/orderDetail/{id}")
    public Result<OrderVO> details(@PathVariable("id") Long id) {
        return Result.success(orderService.userDetails(id));
    }

    // 再来一单只将商品放回购物车，提交前仍需用户确认。
    @PostMapping("/repetition/{id}")
    public Result<Void> repetition(@PathVariable("id") Long id) {
        orderService.repetition(id);
        return Result.success();
    }

    // 用户身份由 JWT 拦截器提供，订单金额由 Service 重新计算。
    @PostMapping("/submit")
    public Result<OrderSubmitVO> submit(@RequestBody OrdersSubmitDTO dto) {
        return Result.success(orderService.submitOrder(dto));
    }
}
