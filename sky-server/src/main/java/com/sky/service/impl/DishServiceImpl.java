package com.sky.service.impl;


import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.entity.Setmeal;
import com.sky.exception.BaseException;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DishServiceImpl implements DishService {

    private final DishMapper dishMapper;
    private final DishFlavorMapper dishFlavorMapper;
    private final SetmealDishMapper setmealDishMapper;
    private final SetmealMapper setmealMapper;

    public DishServiceImpl(DishMapper dishMapper,
                           DishFlavorMapper dishFlavorMapper,
                           SetmealDishMapper setmealDishMapper,
                           SetmealMapper setmealMapper) {
        this.dishMapper = dishMapper;
        this.dishFlavorMapper = dishFlavorMapper;
        this.setmealDishMapper = setmealDishMapper;
        this.setmealMapper = setmealMapper;
    }

    @Override
    @Transactional
    //新增菜品和口味
    public void saveWithFlavor(DishDTO dishDTO) {
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish, "id");
        if (dish.getStatus() == null) {
            dish.setStatus(StatusConstant.ENABLE);
        }
        validateStatus(dish.getStatus());
        dishMapper.insert(dish);
        insertFlavors(dish.getId(), dishDTO.getFlavors());
    }

    // 菜品修改和口味替换共用一个事务，任一步失败都回滚
    @Override
    @Transactional
    // 编辑页也能停售菜品，关联套餐会被 SQL 同步停售。
    @CacheEvict(cacheNames = "setmealCache", allEntries = true, condition = "#dishDTO.status == 0")
    public void updateWithFlavor(DishDTO dishDTO) {
        Long dishId = dishDTO.getId();
        if (dishId == null) {
            throw new BaseException("菜品ID不能为空");
        }

        // 保留主键作为更新条件，先确认菜品存在再处理口味
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);
        updateDishAndSetmeals(dish);

        // 未提交口味时保留旧记录。提交空数组时只删除，不插入
        List<DishFlavor> flavors = dishDTO.getFlavors();
        if (flavors != null) {
            dishFlavorMapper.deleteByDishIds(Collections.singletonList(dishId));
            insertFlavors(dishId, flavors);
        }
    }

    @Override
    public List<Dish> list(Long categoryId) {
        return dishMapper.listOnSale(categoryId);
    }

    @Override
    @Transactional
    // 重新起售菜品不会自动恢复套餐，只在停售时清理套餐缓存。
    @CacheEvict(cacheNames = "setmealCache", allEntries = true, condition = "#status == 0")
    public void startOrStop(Integer status, Long id) {
        if (id == null || status == null) {
            throw new BaseException("菜品ID和状态不能为空");
        }
        // 动态 SQL 只更新状态和公共字段，不修改口味
        updateDishAndSetmeals(Dish.builder().id(id).status(status).build());
    }

    private void validateStatus(Integer status) {
        if (!StatusConstant.ENABLE.equals(status) && !StatusConstant.DISABLE.equals(status)) {
            throw new BaseException("菜品状态只能为0或1");
        }
    }

    // 两个入口都在事务中调用，避免编辑页直接修改状态时漏掉关联套餐
    private void updateDishAndSetmeals(Dish dish) {
        Integer status = dish.getStatus();
        if (status != null) {
            validateStatus(status);
        }
        // 部分连接配置下，值未变化也会返回 0，需要区分记录是否存在
        if (dishMapper.update(dish) == 0 && dishMapper.getById(dish.getId()) == null) {
            throw new BaseException("菜品不存在");
        }
        // 重新起售时不恢复套餐，套餐中可能还有其他停售菜品
        if (StatusConstant.DISABLE.equals(status)) {
            setmealMapper.disableByDishId(new Setmeal(), dish.getId());
        }
    }

    // 新增和修改共用此方法，避免空集合生成不完整的 INSERT 语句
    private void insertFlavors(Long dishId, List<DishFlavor> flavors) {
        if (flavors == null || flavors.isEmpty()) {
            return;
        }
        for (DishFlavor flavor : flavors) {
            if (flavor == null || flavor.getName() == null || flavor.getValue() == null) {
                throw new BaseException("口味名称和选项不能为空");
            }
            // 使用当前菜品的主键，避免口味被关联到其他菜品
            flavor.setDishId(dishId);
        }
        dishFlavorMapper.insertBatch(flavors);
    }


    /**
     * 菜品分页查询
     */
    @Override
    public PageResult pageQuery(DishPageQueryDTO dto) {

        // 设置分页参数，对紧接着执行的查询生效
        PageHelper.startPage(dto.getPage(), dto.getPageSize());

        // 执行多表关联查询
        Page<DishVO> page = dishMapper.pageQuery(dto);

        // 封装总记录数和当前页数据
        return new PageResult(page.getTotal(), page.getResult());
    }

    // 查询菜品及其口味，用于编辑页面回显
    @Override
    public DishVO getByIdWithFlavor(Long id) {
        // 菜品可能已被删除，先确认存在再查询口味
        Dish dish = dishMapper.getById(id);
        if (dish == null) {
            throw new BaseException("菜品不存在");
        }

        // Dish 只包含菜品表的字段，口味集合需要单独查询并组装到 VO
        List<DishFlavor> flavors = dishFlavorMapper.getByDishId(id);
        DishVO dishVO = new DishVO();
        BeanUtils.copyProperties(dish, dishVO);
        dishVO.setFlavors(flavors);
        return dishVO;
    }

    // 批量删除菜品和口味
    @Override
    @Transactional
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new DeletionNotAllowedException("请选择要删除的菜品");
        }
        
        // 与套餐选菜共用菜品行锁，避免校验关联后又有新套餐引用该菜品
        if (dishMapper.lockByIds(ids).size() != ids.size()) {
            throw new DeletionNotAllowedException("菜品不存在或ID重复");
        }
        // 1. 检查是否存在起售中的菜品
        int count = dishMapper.countOnSaleByIds(ids);

        if (count > 0) {
            throw new DeletionNotAllowedException(
                    MessageConstant.DISH_ON_SALE
            );
        }

        // 2. 检查是否存在被套餐引用的菜品
        count = setmealDishMapper.countByDishIds(ids);

        if (count > 0) {
            throw new DeletionNotAllowedException(
                    MessageConstant.DISH_BE_RELATED_BY_SETMEAL
            );
        }


        dishFlavorMapper.deleteByDishIds(ids);
        int rows = dishMapper.deleteByIds(ids);
        // 删除数量不一致时抛出异常，回滚整个事务
        if (rows != ids.size()) {
            throw new DeletionNotAllowedException("菜品不存在或ID重复");
        }
    }


    @Override
    public List<DishVO> listWithFlavor(Long categoryId) {

        // 1. 查询该分类下所有在售菜品
        List<Dish> dishes = dishMapper.listOnSale(categoryId);

        // 2. 没有菜品直接返回空集合
        if (dishes.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 提取所有菜品ID
        List<Long> ids = dishes.stream()
                .map(Dish::getId)
                .collect(Collectors.toList());

        // 4. 批量查询所有菜品对应的口味
        List<DishFlavor> flavors = dishFlavorMapper.getByDishIds(ids);

        // 5. 按照菜品ID对口味进行分组
        Map<Long, List<DishFlavor>> flavorMap = flavors.stream()
                .collect(Collectors.groupingBy(DishFlavor::getDishId));

        // 6. 组装菜品和口味数据
        List<DishVO> dishVOList = new ArrayList<>();

        for (Dish dish : dishes) {

            DishVO dishVO = new DishVO();

            // 复制菜品基本属性
            BeanUtils.copyProperties(dish, dishVO);

            // 根据菜品ID获取对应口味，没有口味则使用空集合
            dishVO.setFlavors(
                    flavorMap.getOrDefault(dish.getId(), Collections.emptyList())
            );

            dishVOList.add(dishVO);
        }

        return dishVOList;
    }

}
