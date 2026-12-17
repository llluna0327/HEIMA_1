package com.sky.service.impl;

import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.AddressBook;
import com.sky.entity.Orders;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.ShoppingCart;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderAmountTest {
    @Mock DishMapper dishes;
    @Mock SetmealMapper meals;
    @InjectMocks OrderServiceImpl service;

    @Test
    void buildPendingOrderFromVerifiedPriceAndAddress() {
        OrdersSubmitDTO dto = new OrdersSubmitDTO();
        dto.setAmount(new BigDecimal("18.0"));
        dto.setPackAmount(99);
        dto.setPayMethod(1);
        AddressBook address = AddressBook.builder().id(4L).cityName("重庆市")
                .detail("一号楼").consignee("小王").build();
        Orders order = service.buildOrder(dto, 7L, address, new BigDecimal("18.00"));
        address.setDetail("二号楼");
        assertEquals("重庆市一号楼", order.getAddress());
        assertEquals(4L, order.getAddressBookId());
        assertEquals(7L, order.getUserId());
        assertEquals(0, order.getPackAmount());
        assertEquals(new BigDecimal("18.00"), order.getAmount());
        assertEquals(Orders.PENDING_PAYMENT, order.getStatus());
        assertEquals(Orders.UN_PAID, order.getPayStatus());
        assertEquals(32, order.getNumber().length());
    }

    @Test
    void rejectMissingOrChangedAmount() {
        OrdersSubmitDTO dto = new OrdersSubmitDTO();
        AddressBook address = new AddressBook();
        assertThrows(OrderBusinessException.class, () -> service.buildOrder(dto, 7L, address, BigDecimal.TEN));
        dto.setAmount(BigDecimal.ONE);
        assertThrows(OrderBusinessException.class, () -> service.buildOrder(dto, 7L, address, BigDecimal.TEN));
    }

    @Test
    void priceEachFlavorSeparatelyUsingCurrentPrices() {
        ShoppingCart mild = ShoppingCart.builder().dishId(1L).dishFlavor("微辣")
                .number(2).amount(BigDecimal.ONE).build();
        ShoppingCart hot = ShoppingCart.builder().dishId(1L).dishFlavor("特辣").number(1).build();
        ShoppingCart combo = ShoppingCart.builder().setmealId(1L).number(1).build();
        Dish dish = Dish.builder().id(1L).status(1).name("鸡丁").price(new BigDecimal("18.20")).build();
        Setmeal meal = Setmeal.builder().id(1L).status(1).image("meal.png").price(new BigDecimal("25.50")).build();
        when(dishes.lockByIds(Collections.singletonList(1L))).thenReturn(Collections.singletonList(dish));
        when(meals.lockByIds(Collections.singletonList(1L))).thenReturn(Collections.singletonList(meal));

        BigDecimal total = service.calculateProductAmount(Arrays.asList(mild, hot, combo));
        assertEquals(new BigDecimal("80.10"), total);
        assertEquals(dish.getPrice(), mild.getAmount());
        assertEquals("鸡丁", hot.getName());
        assertEquals("特辣", hot.getDishFlavor());
        assertEquals("meal.png", combo.getImage());
    }

    @Test
    void rejectDisabledDish() {
        Dish dish = Dish.builder().id(1L).status(0).build();
        when(dishes.lockByIds(anyList())).thenReturn(Collections.singletonList(dish));
        ShoppingCart item = ShoppingCart.builder().dishId(1L).number(1).build();
        assertThrows(OrderBusinessException.class,
                () -> service.calculateProductAmount(Collections.singletonList(item)));
        verifyNoInteractions(meals);
    }

    @Test
    void rejectMissingSetmeal() {
        ShoppingCart item = ShoppingCart.builder().setmealId(2L).number(1).build();
        assertThrows(OrderBusinessException.class,
                () -> service.calculateProductAmount(Collections.singletonList(item)));
        verifyNoInteractions(dishes);
    }
}
