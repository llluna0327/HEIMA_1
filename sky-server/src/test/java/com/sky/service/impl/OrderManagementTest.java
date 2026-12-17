package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.context.BaseContext;
import com.sky.entity.*;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.vo.OrderVO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderManagementTest {
    @Mock OrderMapper orders;
    @Mock OrderDetailMapper details;
    @Mock ShoppingCartMapper cart;
    @Mock DishMapper dishes;
    @InjectMocks OrderServiceImpl service;

    @BeforeEach
    void login() {
        BaseContext.setCurrentId(7L);
    }

    @AfterEach
    void cleanup() {
        BaseContext.removeCurrentId();
        PageHelper.clearPage();
    }

    @Test
    void historyGroupsOneBatchByOrderAndKeepsTotal() {
        Page<Orders> rows = new Page<>(1, 2);
        rows.setTotal(12);
        rows.add(Orders.builder().id(9L).build());
        rows.add(Orders.builder().id(8L).build());
        when(orders.pageQuery(argThat(q -> q.getUserId() == 7L && q.getStatus() == 5))).thenReturn(rows);
        when(details.listByOrderIds(Arrays.asList(9L, 8L))).thenReturn(Arrays.asList(
                OrderDetail.builder().orderId(8L).name("茶").number(1).build(),
                OrderDetail.builder().orderId(9L).name("饭").number(2).build()));
        PageResult page = service.history(1, 2, 5);
        assertEquals(12, page.getTotal());
        assertEquals("饭 × 2", ((OrderVO) page.getRecords().get(0)).getOrderDishes());
        assertEquals("茶 × 1", ((OrderVO) page.getRecords().get(1)).getOrderDishes());
    }

    @Test
    void missingIdentityCannotReadAllOrders() {
        BaseContext.removeCurrentId();
        assertThrows(OrderBusinessException.class, () -> service.history(1, 10, null));
        verifyNoInteractions(orders);
    }

    @Test
    void foreignOrdersCannotBeReadOrReordered() {
        when(cart.lockUser(7L)).thenReturn(7L);
        assertThrows(OrderBusinessException.class, () -> service.userDetails(9L));
        assertThrows(OrderBusinessException.class, () -> service.repetition(9L));
        verify(orders, times(2)).getOwned(9L, 7L);
        verifyNoInteractions(details);
    }

    private void prepareReorder(int status) {
        when(cart.lockUser(7L)).thenReturn(7L);
        when(orders.getOwned(9L, 7L)).thenReturn(Orders.builder().id(9L).build());
        when(details.listByOrderIds(Collections.singletonList(9L))).thenReturn(Arrays.asList(
                OrderDetail.builder().orderId(9L).dishId(1L).dishFlavor("辣").number(2).build(),
                OrderDetail.builder().orderId(9L).dishId(1L).dishFlavor("不辣").number(3).build()));
        when(dishes.lockByIds(Collections.singletonList(1L))).thenReturn(Collections.singletonList(
                Dish.builder().id(1L).status(status).price(BigDecimal.TEN).build()));
    }

    @Test
    void reorderMergesOnlyMatchingFlavorAndRefreshesPrice() {
        prepareReorder(1);
        when(cart.listByUserId(7L)).thenReturn(Collections.singletonList(
                ShoppingCart.builder().id(12L).dishId(1L).dishFlavor("辣").number(1).build()));
        when(cart.addQuantity(any())).thenReturn(1);
        when(cart.insertBatch(anyList())).thenReturn(1);
        service.repetition(9L);
        verify(cart).addQuantity(argThat(i -> i.getNumber() == 2 && i.getId() == 12L && i.getUserId() == 7L));
        verify(cart).insertBatch(argThat(items -> items.size() == 1 && items.get(0).getNumber() == 3
                && "不辣".equals(items.get(0).getDishFlavor()) && BigDecimal.TEN.equals(items.get(0).getAmount())));
    }

    @Test
    void unavailableDishLeavesExistingCartAlone() {
        prepareReorder(0);
        assertThrows(OrderBusinessException.class, () -> service.repetition(9L));
        verify(cart, never()).insertBatch(anyList());
        verify(cart, never()).addQuantity(any());
    }

    @Test
    void onlyAdvanceFromExpectedStatus() {
        when(orders.advance(9L, 2, 3)).thenReturn(1, 0);
        when(orders.advance(9L, 3, 4)).thenReturn(1);
        when(orders.advance(9L, 4, 5)).thenReturn(1);
        service.confirm(9L);
        assertThrows(OrderBusinessException.class, () -> service.confirm(9L));
        service.delivery(9L);
        service.complete(9L);
    }
}
