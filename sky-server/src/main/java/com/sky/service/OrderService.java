package com.sky.service;

import com.sky.dto.OrdersPaymentDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderVO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.vo.OrderSubmitVO;

public interface OrderService {

    // 用户提交订单
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO);

    // 开发环境模拟支付，不调用支付平台。
    void payment(OrdersPaymentDTO dto);

    PageResult history(int page, int pageSize, Integer status);
    OrderVO userDetails(Long id);
    void repetition(Long id);

    PageResult conditionSearch(OrdersPageQueryDTO query);
    OrderVO adminDetails(Long id);
    OrderStatisticsVO statistics();
    void confirm(Long id);
    void delivery(Long id);
    void complete(Long id);
}
