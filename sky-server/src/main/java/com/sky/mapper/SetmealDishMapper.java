package com.sky.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SetmealDishMapper {

    // 查询指定菜品被套餐引用的关联记录数量
    int countByDishIds(@Param("ids") List<Long> ids);

}