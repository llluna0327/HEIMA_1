package com.sky.service.impl;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.BaseException;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.exception.SetmealEnableFailedException;
import com.sky.mapper.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 只测组合规则和 MyBatis SQL 生成，不启动 Spring 或连接数据库
class SetmealRulesTest {
    private final SetmealMapper meals = mock(SetmealMapper.class);
    private final SetmealDishMapper links = mock(SetmealDishMapper.class);
    private final DishMapper dishes = mock(DishMapper.class);
    private final CategoryMapper categories = mock(CategoryMapper.class);
    private final SetmealServiceImpl service = new SetmealServiceImpl(meals, links, dishes, categories);
    private final List<Long> ids = Collections.singletonList(3L);

    private SetmealDTO draft() {
        SetmealDTO dto = new SetmealDTO();
        dto.setName("午餐");
        dto.setPrice(BigDecimal.TEN);
        dto.setStatus(1);
        dto.setCategoryId(2L);
        dto.getSetmealDishes().add(SetmealDish.builder().name("前端名称").copies(2).dishId(7L).build());
        when(categories.lockEnabledSetmealCategory(2L)).thenReturn(2L);
        return dto;
    }

    @Test
    void generatedIdAndDatabasePricesAreUsedForDetails() {
        SetmealDTO dto = draft();
        when(dishes.lockByIds(Collections.singletonList(7L))).thenReturn(Collections.singletonList(
                Dish.builder().id(7L).name("米饭").price(BigDecimal.ONE).status(1).build()));
        doAnswer(call -> {
            Setmeal meal = call.getArgument(0);
            assertEquals(Integer.valueOf(0), meal.getStatus());
            meal.setId(3L);
            return null;
        }).when(meals).insert(any());
        service.saveWithDish(dto);
        verify(links).insertBatch(dto.getSetmealDishes());
        SetmealDish row = dto.getSetmealDishes().get(0);
        assertEquals(Long.valueOf(3), row.getSetmealId());
        assertEquals("米饭", row.getName());
        assertEquals(BigDecimal.ONE, row.getPrice());
        assertEquals(Integer.valueOf(2), row.getCopies());
    }

    @Test
    void duplicateDishCannotReplaceExistingDetails() {
        SetmealDTO dto = draft();
        dto.setId(3L);
        dto.getSetmealDishes().add(dto.getSetmealDishes().get(0));
        assertThrows(BaseException.class, () -> service.updateWithDish(dto));
        verifyNoInteractions(meals, links);
    }

    @Test
    void disabledDishBlocksSale() {
        when(meals.lockByIds(ids)).thenReturn(Collections.singletonList(Setmeal.builder().id(3L).status(0).build()));
        SetmealDTO dto = draft();
        when(links.listBySetmealId(3L)).thenReturn(dto.getSetmealDishes());
        when(dishes.lockByIds(anyList())).thenReturn(Collections.singletonList(Dish.builder().id(7L).status(0).build()));
        assertThrows(SetmealEnableFailedException.class, () -> service.startOrStop(1, 3L));
        verify(meals, never()).update(any());
    }

    @Test
    void onSaleBlocksWholeBatch() {
        List<Long> batch = Arrays.asList(3L, 4L);
        when(meals.lockByIds(batch)).thenReturn(Arrays.asList(
                Setmeal.builder().status(0).build(), Setmeal.builder().status(1).build()));
        assertThrows(DeletionNotAllowedException.class, () -> service.deleteBatch(batch));
        verifyNoInteractions(links);
        verify(meals, never()).deleteByIds(anyList());
    }

    @Test
    void mybatisBuildsStatusZeroFilterAndBatchBindings() throws Exception {
        Configuration config = new Configuration();
        for (String mapper : Arrays.asList("SetmealMapper", "SetmealDishMapper", "DishMapper")) {
            String path = "mapper/" + mapper + ".xml";
            try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
                new XMLMapperBuilder(stream, config, path, config.getSqlFragments()).parse();
            }
        }
        SetmealPageQueryDTO query = new SetmealPageQueryDTO();
        query.setStatus(0);
        assertTrue(config.getMappedStatement("com.sky.mapper.SetmealMapper.pageQuery")
                .getBoundSql(query).getSql().contains("s.status = ?"));
        assertEquals(10, config.getMappedStatement("com.sky.mapper.SetmealDishMapper.insertBatch")
                .getBoundSql(Collections.singletonMap("items", Arrays.asList(new SetmealDish(), new SetmealDish())))
                .getParameterMappings().size());
    }
}
