package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.OrdersPaymentDTO;
import com.sky.entity.Orders;
import com.sky.event.OrderPaidEvent;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.OrderMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderPaymentTest {
    @Mock OrderMapper mapper;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks OrderServiceImpl service;
    private final OrdersPaymentDTO dto = new OrdersPaymentDTO();
    private final Orders pending = Orders.builder().id(9L).userId(7L).number("A001")
            .status(Orders.PENDING_PAYMENT).payStatus(Orders.UN_PAID).build();

    @BeforeEach
    void login() {
        BaseContext.setCurrentId(7L);
        dto.setOrderNumber("A001");
        dto.setPayMethod(1);
    }

    @AfterEach
    void logout() {
        BaseContext.removeCurrentId();
    }

    @Test
    void payOnceAndKeepProgressOnRetry() {
        Orders accepted = Orders.builder().status(Orders.CONFIRMED).payStatus(Orders.PAID).build();
        when(mapper.getByNumberAndUserId("A001", 7L)).thenReturn(pending, accepted);
        when(mapper.paySuccess(any())).thenReturn(1);
        service.payment(dto);
        service.payment(dto);
        verify(mapper).paySuccess(argThat(o -> o.getId() == 9L && o.getUserId() == 7L
                && Orders.TO_BE_CONFIRMED.equals(o.getStatus()) && Orders.PAID.equals(o.getPayStatus())
                && o.getPayMethod() == 1 && o.getCheckoutTime() != null));
        verify(mapper, times(1)).paySuccess(any());
        // 两次请求只有首次真正更新订单，商家只应收到一次来单事件。
        verify(eventPublisher).publishEvent(argThat((OrderPaidEvent event) ->
                event.getOrderId() == 9L && "A001".equals(event.getOrderNumber())));
        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void rejectUnknownOrUnownedOrder() {
        assertThrows(OrderBusinessException.class, () -> service.payment(dto));
        verify(mapper).getByNumberAndUserId("A001", 7L);
        verify(mapper, never()).paySuccess(any());
    }

    @Test
    void rejectCancelledOrder() {
        pending.setStatus(Orders.CANCELLED);
        when(mapper.getByNumberAndUserId("A001", 7L)).thenReturn(pending);
        assertThrows(OrderBusinessException.class, () -> service.payment(dto));
        verify(mapper, never()).paySuccess(any());
    }

    @Test
    void concurrentPaymentCountsAsSuccess() {
        Orders paid = Orders.builder().status(Orders.TO_BE_CONFIRMED).payStatus(Orders.PAID).build();
        when(mapper.getByNumberAndUserId("A001", 7L)).thenReturn(pending, paid);
        when(mapper.paySuccess(any())).thenReturn(0);
        service.payment(dto);
        verify(mapper, times(2)).getByNumberAndUserId("A001", 7L);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void concurrentCancellationDoesNotCountAsPayment() {
        Orders cancelled = Orders.builder().status(Orders.CANCELLED).payStatus(Orders.UN_PAID).build();
        when(mapper.getByNumberAndUserId("A001", 7L)).thenReturn(pending, cancelled);
        when(mapper.paySuccess(any())).thenReturn(0);
        assertThrows(OrderBusinessException.class, () -> service.payment(dto));
    }

    @Test
    void rejectInvalidParametersBeforeAccessingDatabase() {
        dto.setPayMethod(3);
        assertThrows(OrderBusinessException.class, () -> service.payment(dto));
        dto.setPayMethod(1);
        dto.setOrderNumber(" ");
        assertThrows(OrderBusinessException.class, () -> service.payment(dto));
        verifyNoInteractions(mapper);
    }
}
