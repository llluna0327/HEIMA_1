package com.sky.mapper;

import com.sky.annotation.AutoFill;
import com.sky.entity.Setmeal;
import com.sky.enumeration.OperationType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SetmealMapper {

    // 查询该分类下有多少个套餐
    @Select("SELECT COUNT(*) FROM setmeal WHERE category_id = #{categoryId}")
    int countByCategoryId(Long categoryId);

    // 切面从第一个参数填充修改时间和操作人，第二个参数用于定位关联套餐
    @AutoFill(OperationType.UPDATE)
    int disableByDishId(@Param("setmeal") Setmeal setmeal, @Param("dishId") Long dishId);
}
