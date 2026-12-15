package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.enumeration.OperationType;
import com.sky.vo.DishVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DishMapper {

    // 查询该分类下有多少道菜品
    @Select("SELECT COUNT(*) FROM dish WHERE category_id = #{categoryId}")
    int countByCategoryId(Long categoryId);


    // 新增菜品，自动填充四个公共字段
    @AutoFill(OperationType.INSERT)
    void insert(Dish dish);

    Page<DishVO> pageQuery(DishPageQueryDTO dto);

    // 统计指定菜品中处于起售状态的数量
    int countOnSaleByIds(@Param("ids") List<Long> ids);

    // 批量删除菜品
    int deleteByIds(@Param("ids") List<Long> ids);

    // 根据主键查询菜品基本信息
    @Select("SELECT * FROM dish WHERE id = #{id}")
    Dish getById(@Param("id") Long id);

    // 修改菜品时，由切面填充更新时间和操作人
    @AutoFill(OperationType.UPDATE)
    int update(Dish dish);

    // 套餐编辑页只允许选择在售菜品
    List<Dish> listOnSale(@Param("categoryId") Long categoryId);

    // 锁定套餐涉及的菜品，读取最新的售价和起售状态
    List<Dish> lockByIds(@Param("ids") List<Long> ids);
}
