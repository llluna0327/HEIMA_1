package com.sky.service.impl;

import com.sky.dto.DishDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.exception.BaseException;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

// 只验证菜品与套餐的联动规则，不连接数据库或启动 Spring
class DishStatusTest {
    private final DishMapper dishes = mock(DishMapper.class);
    private final DishFlavorMapper flavors = mock(DishFlavorMapper.class);
    private final SetmealMapper setmeals = mock(SetmealMapper.class);
    private final DishServiceImpl service = new DishServiceImpl(
            dishes, flavors, mock(SetmealDishMapper.class), setmeals);

    @Test
    void stopAlsoDisablesSetmeals() {
        when(dishes.update(any())).thenReturn(1);
        service.startOrStop(0, 7L);
        verify(dishes).update(argThat(d -> d.getId() == 7L && d.getStatus() == 0));
        verify(setmeals).disableByDishId(any(Setmeal.class), eq(7L));
        verifyNoInteractions(flavors);
    }

    @Test
    void editingStatusUsesTheSameRuleAndPreservesOmittedFlavors() {
        when(dishes.update(any())).thenReturn(1);
        DishDTO dto = new DishDTO();
        dto.setId(7L);
        dto.setStatus(0);
        service.updateWithFlavor(dto);
        verify(setmeals).disableByDishId(any(Setmeal.class), eq(7L));
        verifyNoInteractions(flavors);
    }

    @Test
    void restartingDishDoesNotRestartSetmeals() {
        when(dishes.update(any())).thenReturn(1);
        service.startOrStop(1, 7L);
        verify(dishes).update(argThat(d -> d.getStatus() == 1));
        verifyNoInteractions(setmeals);
    }

    @Test
    void invalidStatusIsRejectedBeforeWriting() {
        assertThrows(BaseException.class, () -> service.startOrStop(2, 7L));
        verifyNoInteractions(dishes, setmeals);
    }

    @Test
    void missingDishDoesNotChangeSetmeals() {
        assertThrows(BaseException.class, () -> service.startOrStop(0, 7L));
        verifyNoInteractions(setmeals);
    }
}
