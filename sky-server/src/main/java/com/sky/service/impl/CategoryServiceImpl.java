package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.CategoryDTO;
import com.sky.dto.CategoryPageQueryDTO;
import com.sky.entity.Category;
import com.sky.exception.BaseException;
import com.sky.mapper.CategoryMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.CategoryService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;

    // 构造器注入三个Mapper
    public CategoryServiceImpl(CategoryMapper categoryMapper,
                               DishMapper dishMapper,
                               SetmealMapper setmealMapper) {
        this.categoryMapper = categoryMapper;
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
    }

    /**
     * 新增分类
     */
    @Override
    public void save(CategoryDTO categoryDTO) {

        Category category = new Category();

        // 复制属性，忽略前端传入的ID
        BeanUtils.copyProperties(categoryDTO, category, "id");

        // 新增分类默认禁用
        category.setStatus(StatusConstant.DISABLE);

        // 公共字段交给AOP处理
        categoryMapper.insert(category);
    }

    /**
     * 分页查询
     */
    @Override
    public PageResult pageQuery(CategoryPageQueryDTO dto) {

        // 设置分页参数
        PageHelper.startPage(dto.getPage(), dto.getPageSize());

        // 执行查询
        Page<Category> page = categoryMapper.pageQuery(dto);

        // 封装分页结果
        return new PageResult(page.getTotal(), page.getResult());
    }

    /**
     * 修改分类
     */
    @Override
    public void update(CategoryDTO categoryDTO) {

        if (categoryDTO.getId() == null) {
            throw new BaseException("分类ID不能为空");
        }

        Category category = new Category();
        BeanUtils.copyProperties(categoryDTO, category);

        int rows = categoryMapper.update(category);

        if (rows == 0) {
            throw new BaseException("分类不存在");
        }
    }

    /**
     * 删除分类
     */
    @Override
    public void deleteById(Long id) {

        // 检查是否关联菜品
        int count = dishMapper.countByCategoryId(id);

        if (count > 0) {
            throw new BaseException(
                    MessageConstant.CATEGORY_BE_RELATED_BY_DISH
            );
        }

        // 检查是否关联套餐
        count = setmealMapper.countByCategoryId(id);

        if (count > 0) {
            throw new BaseException(
                    MessageConstant.CATEGORY_BE_RELATED_BY_SETMEAL
            );
        }

        // 没有关联数据，允许删除
        int rows = categoryMapper.deleteById(id);

        if (rows == 0) {
            throw new BaseException("分类不存在");
        }
    }

    /**
     * 启用禁用分类
     */
    @Override
    public void startOrStop(Integer status, Long id) {

        // 校验状态是否合法
        if (!StatusConstant.ENABLE.equals(status)
                && !StatusConstant.DISABLE.equals(status)) {
            throw new BaseException("分类状态不合法");
        }

        // 只设置需要修改的字段
        Category category = Category.builder()
                .id(id)
                .status(status)
                .build();

        // 复用动态更新SQL
        int rows = categoryMapper.update(category);

        if (rows == 0) {
            throw new BaseException("分类不存在");
        }
    }

    /**
     * 根据类型查询已启用分类
     */
    @Override
    public List<Category> list(Integer type) {
        return categoryMapper.list(type);
    }
}