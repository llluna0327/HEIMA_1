package com.sky.mapper;

import com.sky.entity.DishFlavor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DishFlavorMapper {

    // 批量插入菜品口味
    // @Param指定集合在MyBatis XML中使用的参数名称
    void insertBatch(@Param("flavors") List<DishFlavor> flavors);


    //// 根据菜品ID批量删除关联口味
    int deleteByDishIds(@Param("ids") List<Long> ids);

    // 一个菜品可以有多种口味，按口味记录 ID 排序以保持回显顺序稳定
    @Select("SELECT * FROM dish_flavor WHERE dish_id = #{dishId} ORDER BY id")
    List<DishFlavor> getByDishId(@Param("dishId") Long dishId);

    // 一次查询多道菜的口味，避免在循环中逐个查询
    List<DishFlavor> getByDishIds(@Param("ids") List<Long> ids);
}
