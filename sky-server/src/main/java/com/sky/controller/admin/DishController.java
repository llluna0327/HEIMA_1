package com.sky.controller.admin;


import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/dish")
public class DishController {
    private final DishService dishService;

    public DishController(DishService dishService) {
        this.dishService = dishService;
    }

    // 新增菜品及对应口味
    @PostMapping
    public Result<Void> save(@RequestBody DishDTO dishDTO) {
        dishService.saveWithFlavor(dishDTO);
        return Result.success();
    }

    // 分页及筛选
    @GetMapping("/page")
    public Result<PageResult> page(DishPageQueryDTO dto) {
        return Result.success(dishService.pageQuery(dto));
    }

    // 起售或停售一份菜品，状态来自路径，菜品 ID 来自查询参数
    @PostMapping("/status/{status}")
    public Result<Void> startOrStop(@PathVariable("status") Integer status,
                                    @RequestParam("id") Long id) {
        dishService.startOrStop(status, id);
        return Result.success();
    }

    // 供套餐编辑页选菜，分类参数可选
    @GetMapping("/list")
    public Result<List<Dish>> list(@RequestParam(value = "categoryId", required = false) Long categoryId) {
        return Result.success(dishService.list(categoryId));
    }

    // 根据路径中的菜品 ID 查询编辑页数据
    @GetMapping("/{id}")
    public Result<DishVO> getById(@PathVariable("id") Long id) {
        DishVO dishVO = dishService.getByIdWithFlavor(id);
        return Result.success(dishVO);
    }

    // 保存编辑页提交的菜品及口味
    @PutMapping
    public Result<Void> update(@RequestBody DishDTO dishDTO) {
        dishService.updateWithFlavor(dishDTO);
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> delete(@RequestParam("ids") List<Long> ids) {
        dishService.deleteBatch(ids);
        return Result.success();
    }

}
