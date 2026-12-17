package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.vo.SetmealVO;
import java.util.List;
import com.sky.entity.Setmeal;
import com.sky.enumeration.OperationType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SetmealMapper {

    // 用户端只展示指定分类下的在售套餐
    @Select("SELECT id, category_id, name, price, status, description, image " +
            "FROM setmeal WHERE category_id = #{categoryId} AND status = 1 " +
            "ORDER BY update_time DESC, id DESC")
    List<Setmeal> listOnSale(@Param("categoryId") Long categoryId);

    // 查询该分类下有多少个套餐
    @Select("SELECT COUNT(*) FROM setmeal WHERE category_id = #{categoryId}")
    int countByCategoryId(Long categoryId);

    // 切面从第一个参数填充修改时间和操作人，第二个参数用于定位关联套餐
    @AutoFill(OperationType.UPDATE)
    int disableByDishId(@Param("setmeal") Setmeal setmeal, @Param("dishId") Long dishId);

    @AutoFill(OperationType.INSERT)
    void insert(Setmeal setmeal);

    @AutoFill(OperationType.UPDATE)
    int update(Setmeal setmeal);

    Page<SetmealVO> pageQuery(SetmealPageQueryDTO query);

    @Select("SELECT * FROM setmeal WHERE id = #{id}")
    Setmeal getById(@Param("id") Long id);

    // 写操作前锁定套餐，防止检查状态后又被其他请求起售
    List<Setmeal> lockByIds(@Param("ids") List<Long> ids);

    int deleteByIds(@Param("ids") List<Long> ids);
}
