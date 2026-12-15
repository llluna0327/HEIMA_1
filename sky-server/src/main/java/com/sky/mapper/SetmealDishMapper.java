package com.sky.mapper;

import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SetmealDishMapper {

    // 查询指定菜品被套餐引用的关联记录数量
    int countByDishIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM setmeal_dish WHERE setmeal_id = #{id} ORDER BY id")
    List<SetmealDish> listBySetmealId(@Param("id") Long id);

    void insertBatch(@Param("items") List<SetmealDish> items);

    int deleteBySetmealIds(@Param("ids") List<Long> ids);

}
