package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.*;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.*;
import com.sky.service.AddressBookService;
import com.sky.vo.OrderSubmitVO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderSubmitTest {
    @Mock OrderMapper orders;
    @Mock OrderDetailMapper details;
    @Mock ShoppingCartMapper carts;
    @Mock AddressBookService addresses;
    @Mock DishMapper dishes;
    @Mock SetmealMapper meals;
    @InjectMocks OrderServiceImpl service;
    @Captor ArgumentCaptor<List<OrderDetail>> saved;
    private final OrdersSubmitDTO dto = new OrdersSubmitDTO();

    @BeforeEach
    void prepare() {
        BaseContext.setCurrentId(7L);
        dto.setAddressBookId(4L);
        dto.setAmount(new BigDecimal("20.00"));
        dto.setPayMethod(1);
        when(carts.lockUser(7L)).thenReturn(7L);
        when(addresses.getById(4L)).thenReturn(AddressBook.builder().id(4L).build());
        ShoppingCart cart = ShoppingCart.builder().id(11L).dishId(5L).dishFlavor("微辣")
                .number(2).amount(BigDecimal.ONE).build();
        // 模拟首次提交时有商品，提交成功后同一用户再次请求时购物车为空。
        when(carts.listByUserId(7L)).thenReturn(Collections.singletonList(cart))
                .thenReturn(Collections.emptyList());
        Dish dish = Dish.builder().id(5L).status(1).price(BigDecimal.TEN).name("鸡丁").build();
        when(dishes.lockByIds(Collections.singletonList(5L))).thenReturn(Collections.singletonList(dish));
        doAnswer(call -> {
            Orders order = call.getArgument(0);
            order.setId(42L);
            return null;
        }).when(orders).insert(any());
    }

    @AfterEach
    void cleanup() {
        BaseContext.removeCurrentId();
    }

    @Test
    void savesSnapshotAndRejectsEmptyCartRetry() {
        when(details.insertBatch(anyList())).thenReturn(1);
        when(carts.clear(7L)).thenReturn(1);
        OrderSubmitVO result = service.submitOrder(dto);
        assertEquals(42L, result.getId());
        assertEquals(0, dto.getAmount().compareTo(result.getOrderAmount()));
        assertNotNull(result.getOrderNumber());
        assertNotNull(result.getOrderTime());
        InOrder sequence = inOrder(carts, orders, details);
        sequence.verify(carts).lockUser(7L);
        sequence.verify(carts).listByUserId(7L);
        sequence.verify(orders).insert(any());
        sequence.verify(details).insertBatch(saved.capture());
        sequence.verify(carts).clear(7L);
        OrderDetail row = saved.getValue().get(0);
        assertNull(row.getId());
        assertEquals(42L, row.getOrderId());
        assertEquals("微辣", row.getDishFlavor());
        assertEquals(BigDecimal.TEN, row.getAmount());
        assertEquals(2, row.getNumber());
        assertThrows(OrderBusinessException.class, () -> service.submitOrder(dto));
        verify(orders, times(1)).insert(any());
    }

    @Test
    void incompleteDetailsDoNotClearCart() {
        when(details.insertBatch(anyList())).thenReturn(0);
        assertThrows(OrderBusinessException.class, () -> service.submitOrder(dto));
        verify(carts, never()).clear(anyLong());
    }

    @Test
    void rejectUnexpectedDeleteCount() {
        when(details.insertBatch(anyList())).thenReturn(1);
        when(carts.clear(7L)).thenReturn(0);
        assertThrows(OrderBusinessException.class, () -> service.submitOrder(dto));
        verify(carts).clear(7L);
    }
}
