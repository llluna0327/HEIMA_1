package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.CategoryPageQueryDTO;
import com.sky.entity.Category;
import com.sky.enumeration.OperationType;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CategoryMapper {

    // 新增分类，自动填充四个公共字段
    @AutoFill(OperationType.INSERT)
    @Insert("INSERT INTO category " +
            "(type, name, sort, status, create_time, update_time, create_user, update_user) " +
            "VALUES " +
            "(#{type}, #{name}, #{sort}, #{status}, #{createTime}, #{updateTime}, #{createUser}, #{updateUser})")
    void insert(Category category);

    // 分页查询
    Page<Category> pageQuery(CategoryPageQueryDTO dto);

    // 动态修改分类，同时复用到启用禁用功能
    @AutoFill(OperationType.UPDATE)
    int update(Category category);

    // 根据ID删除分类
    @Delete("DELETE FROM category WHERE id = #{id}")
    int deleteById(Long id);

    // 根据类型查询已启用的分类
    List<Category> list(@Param("type") Integer type);

    // 保存套餐时确认分类有效，避免选入菜品分类
    @Select("SELECT id FROM category WHERE id = #{id} AND type = 2 AND status = 1 FOR UPDATE")
    Long lockEnabledSetmealCategory(@Param("id") Long id);
}
