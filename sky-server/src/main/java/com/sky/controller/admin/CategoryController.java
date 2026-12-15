package com.sky.controller.admin;

import com.sky.dto.CategoryDTO;
import com.sky.dto.CategoryPageQueryDTO;
import com.sky.entity.Category;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.CategoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/category")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // 新增分类
    @PostMapping
    public Result<Void> save(@RequestBody CategoryDTO categoryDTO) {
        categoryService.save(categoryDTO);
        return Result.success();
    }

    // 分页查询
    @GetMapping("/page")
    public Result<PageResult> page(CategoryPageQueryDTO dto) {
        return Result.success(categoryService.pageQuery(dto));
    }

    // 修改分类
    @PutMapping
    public Result<Void> update(@RequestBody CategoryDTO categoryDTO) {
        categoryService.update(categoryDTO);
        return Result.success();
    }

    // 删除分类
    @DeleteMapping
    public Result<Void> deleteById(@RequestParam("id") Long id) {
        categoryService.deleteById(id);
        return Result.success();
    }

    // 启用禁用分类
    @PostMapping("/status/{status}")
    public Result<Void> startOrStop(
            @PathVariable("status") Integer status,
            @RequestParam("id") Long id) {

        categoryService.startOrStop(status, id);
        return Result.success();
    }

    // 根据分类类型查询
    @GetMapping("/list")
    public Result<List<Category>> list(
            @RequestParam(value = "type", required = false) Integer type) {

        return Result.success(categoryService.list(type));
    }
}