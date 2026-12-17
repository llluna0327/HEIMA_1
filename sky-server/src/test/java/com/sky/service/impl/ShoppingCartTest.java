package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.ShoppingCart;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.exception.UserNotLoginException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 模拟 Mapper 验证购物车业务，不连接 MySQL。
class ShoppingCartTest {
    private final ShoppingCartMapper cart = mock(ShoppingCartMapper.class);
    private final DishMapper dishes = mock(DishMapper.class);
    private final SetmealMapper meals = mock(SetmealMapper.class);
    private final ShoppingCartServiceImpl service = new ShoppingCartServiceImpl(cart, dishes, meals);
    private final ShoppingCartDTO dto = new ShoppingCartDTO();

    @BeforeEach
    void login() {
        BaseContext.setCurrentId(7L);
        when(cart.lockUser(7L)).thenReturn(7L);
        dto.setDishId(1L);
        dto.setDishFlavor("微辣");
    }

    @AfterEach
    void logout() {
        BaseContext.removeCurrentId();
    }

    @Test
    void mergeSameFlavorAndSeparateDifferentFlavor() {
        when(dishes.getById(1L)).thenReturn(Dish.builder().status(1).price(BigDecimal.TEN).build());
        when(cart.findItem(argThat(i -> "微辣".equals(i.getDishFlavor()))))
                .thenReturn(ShoppingCart.builder().id(15L).build());
        service.add(dto);
        verify(cart).increment(argThat(i -> i.getId() == 15L && i.getUserId() == 7L));
        dto.setDishFlavor("特辣");
        service.add(dto);
        verify(cart).insert(argThat(i -> "特辣".equals(i.getDishFlavor()) && BigDecimal.TEN.equals(i.getAmount())));
    }

    @Test
    void mealUsesDatabasePriceAndIgnoresFlavor() {
        dto.setDishId(null);
        dto.setSetmealId(2L);
        when(meals.getById(2L)).thenReturn(Setmeal.builder().status(1).price(BigDecimal.ONE).build());
        service.add(dto);
        verify(cart).insert(argThat(i -> i.getDishFlavor() == null && BigDecimal.ONE.equals(i.getAmount())));
    }

    @Test
    void rejectUnavailableAndAmbiguousProduct() {
        when(dishes.getById(1L)).thenReturn(Dish.builder().status(0).build());
        assertThrows(ShoppingCartBusinessException.class, () -> service.add(dto));
        dto.setSetmealId(2L);
        assertThrows(ShoppingCartBusinessException.class, () -> service.add(dto));
        verify(cart, never()).insert(any());
    }

    @Test
    void removeLastUnitEvenAfterProductIsDisabled() {
        ShoppingCart two = ShoppingCart.builder().number(2).build();
        ShoppingCart one = ShoppingCart.builder().number(1).build();
        when(cart.findItem(any())).thenReturn(two, one);
        service.sub(dto);
        service.sub(dto);
        verify(cart).decrement(two);
        verify(cart).deleteItem(one);
        verifyNoInteractions(dishes);
    }

    @Test
    void requireCurrentUser() {
        service.list();
        service.clean();
        verify(cart).listByUserId(7L);
        verify(cart).clear(7L);
        BaseContext.removeCurrentId();
        assertThrows(UserNotLoginException.class, service::clean);
    }
}
