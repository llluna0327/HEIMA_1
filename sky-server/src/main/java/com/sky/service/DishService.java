package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.vo.DishVO;
import java.util.List;

public interface DishService {

    //新增菜品和对应的口味
    void saveWithFlavor(DishDTO dishDTO);

    //分页查询
    PageResult pageQuery(DishPageQueryDTO dto);

    //批量删除
    void deleteBatch(List<Long> ids);

    // 查询编辑页需要的菜品信息和口味列表
    DishVO getByIdWithFlavor(Long id);

    // 保存编辑页提交的菜品及口味
    void updateWithFlavor(DishDTO dishDTO);

    // 菜品停售时同步停售关联套餐
    void startOrStop(Integer status, Long id);

    // 按分类查询在售菜品
    List<Dish> list(Long categoryId);

    // 用户端按分类查询在售菜品及对应口味
    List<DishVO> listWithFlavor(Long categoryId);
}
