package com.sky.service.impl;

import com.sky.dto.DishDTO;
import com.sky.entity.Setmeal;
import com.sky.exception.BaseException;
import com.sky.mapper.*;
import com.sky.service.DishService;
import com.sky.service.SetmealService;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

// 通过 Spring 代理调用真实 Service，使用内存缓存和模拟 Mapper 验证注解。
class SetmealCacheTest {
    @EnableCaching
    static class CacheConfig {}

    @Test
    void invalidatesCachedListsOnSetmealAndDishChanges() {
        SetmealMapper meals = mock(SetmealMapper.class);
        DishMapper dishes = mock(DishMapper.class);
        SetmealDishMapper details = mock(SetmealDishMapper.class);
        when(dishes.update(any())).thenReturn(1);
        when(meals.lockByIds(anyList())).thenReturn(Collections.singletonList(new Setmeal()));

        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.register(CacheConfig.class);
            ctx.registerBean(ConcurrentMapCacheManager.class, () -> new ConcurrentMapCacheManager("setmealCache"));
            ctx.registerBean(SetmealServiceImpl.class, () ->
                    new SetmealServiceImpl(meals, details, dishes, mock(CategoryMapper.class)));
            ctx.registerBean(DishServiceImpl.class, () ->
                    new DishServiceImpl(dishes, mock(DishFlavorMapper.class), details, meals));
            ctx.refresh();
            SetmealService menu = ctx.getBean(SetmealService.class);
            DishService dish = ctx.getBean(DishService.class);

            // 无效操作和菜品重新起售都不应使已有缓存失效。
            menu.listOnSale(10L);
            assertThrows(BaseException.class, () -> menu.startOrStop(2, 1L));
            dish.startOrStop(1, 7L);
            menu.listOnSale(10L);
            verify(meals).listOnSale(10L);

            menu.startOrStop(0, 1L);
            menu.listOnSale(10L);
            verify(meals, times(2)).listOnSale(10L);

            dish.startOrStop(0, 7L);
            menu.listOnSale(10L);
            verify(meals, times(3)).listOnSale(10L);

            DishDTO edit = new DishDTO();
            edit.setId(7L);
            edit.setStatus(0);
            dish.updateWithFlavor(edit);
            menu.listOnSale(10L);
            verify(meals, times(4)).listOnSale(10L);
        }
    }
}
