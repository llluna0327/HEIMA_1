package com.sky.service;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.result.PageResult;
import com.sky.vo.SetmealVO;

import java.util.List;

public interface SetmealService {
    // 按分类查询用户端在售套餐
    List<Setmeal> listOnSale(Long categoryId);

    void saveWithDish(SetmealDTO dto);
    PageResult pageQuery(SetmealPageQueryDTO query);
    SetmealVO getByIdWithDish(Long id);
    void updateWithDish(SetmealDTO dto);
    void startOrStop(Integer status, Long id);
    void deleteBatch(List<Long> ids);
}
