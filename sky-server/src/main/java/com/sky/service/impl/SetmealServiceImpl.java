package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.BaseException;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.exception.SetmealEnableFailedException;
import com.sky.mapper.CategoryMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetmealService;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

@Service
public class SetmealServiceImpl implements SetmealService {
    private final SetmealMapper setmeals;
    private final SetmealDishMapper details;
    private final DishMapper dishes;
    private final CategoryMapper categories;

    public SetmealServiceImpl(SetmealMapper setmeals, SetmealDishMapper details,
                              DishMapper dishes, CategoryMapper categories) {
        this.setmeals = setmeals;
        this.details = details;
        this.dishes = dishes;
        this.categories = categories;
    }

    // 每个分类缓存一份列表，命中时 Spring 直接返回缓存，未命中时才执行查询。
    @Override
    @Cacheable(cacheNames = "setmealCache", key = "#categoryId")
    public List<Setmeal> listOnSale(Long categoryId) {
        return setmeals.listOnSale(categoryId);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "setmealCache", key = "#dto.categoryId")
    public void saveWithDish(SetmealDTO dto) {
        Setmeal meal = prepareMeal(dto);
        List<SetmealDish> items = dto.getSetmealDishes();
        checkDishes(items, true);
        // 新套餐默认停售，起售统一走状态接口
        meal.setStatus(StatusConstant.DISABLE);
        setmeals.insert(meal);
        // 主键由 MyBatis 回填，不能信任客户端传入的套餐 ID
        insertItems(meal.getId(), items);
    }

    @Override
    public PageResult pageQuery(SetmealPageQueryDTO query) {
        if (query.getPage() < 1 || query.getPageSize() < 1) {
            throw new BaseException("页码和每页条数必须大于0");
        }
        PageHelper.startPage(query.getPage(), query.getPageSize());
        Page<SetmealVO> page = setmeals.pageQuery(query);
        return new PageResult(page.getTotal(), page.getResult());
    }

    @Override
    @Transactional(readOnly = true)
    public SetmealVO getByIdWithDish(Long id) {
        Setmeal meal = setmeals.getById(id);
        if (meal == null) {
            throw new BaseException("套餐不存在");
        }
        SetmealVO vo = new SetmealVO();
        BeanUtils.copyProperties(meal, vo);
        vo.setSetmealDishes(details.listBySetmealId(id));
        return vo;
    }

    @Override
    @Transactional
    // 套餐可能从一个分类移到另一个分类，清理所有分类以免旧分类残留。
    @CacheEvict(cacheNames = "setmealCache", allEntries = true)
    public void updateWithDish(SetmealDTO dto) {
        Long id = dto.getId();
        if (id == null) {
            throw new BaseException("套餐ID不能为空");
        }
        Setmeal meal = prepareMeal(dto);
        List<SetmealDish> items = dto.getSetmealDishes();
        checkDishes(items, true);
        lockMeals(Collections.singletonList(id));
        meal.setId(id);
        setmeals.update(meal);

        // 编辑提交完整菜品列表。只替换关联记录，不删除 dish 表中的菜品
        details.deleteBySetmealIds(Collections.singletonList(id));
        insertItems(id, items);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "setmealCache", allEntries = true)
    public void startOrStop(Integer status, Long id) {

        // 1. 校验状态是否合法
        if (!StatusConstant.ENABLE.equals(status)
                && !StatusConstant.DISABLE.equals(status)) {
            throw new BaseException("套餐状态只能为0或1");
        }

        if (id == null) {
            throw new BaseException("套餐ID不能为空");
        }

        // 2. 起售套餐
        if (StatusConstant.ENABLE.equals(status)) {

            // 首先查询套餐包含的菜品
            List<SetmealDish> items = details.listBySetmealId(id);

            // 锁定菜品并检查起售状态
            checkDishes(items, false);

            // 再锁定套餐，统一加锁顺序
            lockMeals(Collections.singletonList(id));

            // 获取最新的套餐明细，防止查询期间套餐组成发生变化
            List<SetmealDish> latest = details.lockBySetmealId(id);

            // 如果套餐组成发生变化，终止本次起售
            if (!items.equals(latest)) {
                throw new BaseException("套餐内容已发生变化，请刷新后重试");
            }

        } else {

            // 停售套餐无需检查菜品状态
            lockMeals(Collections.singletonList(id));
        }

        // 3. 更新套餐状态
        Setmeal meal = Setmeal.builder()
                .id(id)
                .status(status)
                .build();

        setmeals.update(meal);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "setmealCache", allEntries = true)
    public void deleteBatch(List<Long> ids) {
        for (Setmeal meal : lockMeals(ids)) {
            if (StatusConstant.ENABLE.equals(meal.getStatus())) {
                throw new DeletionNotAllowedException(MessageConstant.SETMEAL_ON_SALE);
            }
        }
        details.deleteBySetmealIds(ids);
        if (setmeals.deleteByIds(ids) != ids.size()) {
            throw new DeletionNotAllowedException("套餐删除数量异常");
        }
    }

    private List<Setmeal> lockMeals(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new BaseException("请提供非空且不重复的套餐ID");
        }
        List<Setmeal> meals = setmeals.lockByIds(ids);
        if (meals.size() != ids.size()) {
            throw new BaseException("套餐不存在");
        }
        return meals;
    }

    private Setmeal prepareMeal(SetmealDTO dto) {
        if (!StringUtils.hasText(dto.getName()) || dto.getName().trim().length() > 32) {
            throw new BaseException("套餐名称不能为空且不能超过32个字符");
        }
        BigDecimal price = dto.getPrice();
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 2
                || price.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new BaseException("套餐价格应在0到99999999.99之间，最多两位小数");
        }
        if (dto.getCategoryId() == null || categories.lockEnabledSetmealCategory(dto.getCategoryId()) == null) {
            throw new BaseException("请选择已启用的套餐分类");
        }
        // 状态由独立接口控制，避免编辑表单覆盖最新的起售状态
        Setmeal meal = new Setmeal();
        BeanUtils.copyProperties(dto, meal, "id", "status");
        meal.setName(dto.getName().trim());
        return meal;
    }

    private void checkDishes(List<SetmealDish> items, boolean refreshSnapshot) {
        if (items == null || items.isEmpty()) {
            throw new BaseException("套餐至少需要一道菜品");
        }
        // 对应联合唯一索引 (setmeal_id, dish_id)，多份用 copies 表示
        Map<Long, SetmealDish> byId = new LinkedHashMap<>();
        for (SetmealDish item : items) {
            if (item == null || item.getDishId() == null || item.getCopies() == null || item.getCopies() < 1) {
                throw new BaseException("请选择菜品并填写正整数份数");
            }
            if (byId.put(item.getDishId(), item) != null) {
                throw new BaseException("菜品重复，请直接修改份数");
            }
        }

        // 一次查询全部菜品，在同一事务内锁定，避免循环查询和并发停售
        List<Dish> rows = dishes.lockByIds(new ArrayList<>(byId.keySet()));
        if (rows.size() != byId.size()) {
            throw new BaseException("套餐中存在已删除的菜品");
        }
        for (Dish dish : rows) {
            if (!StatusConstant.ENABLE.equals(dish.getStatus())) {
                throw new SetmealEnableFailedException(MessageConstant.SETMEAL_ENABLE_FAILED);
            }
            if (refreshSnapshot) {
                if (dish.getPrice() == null) {
                    throw new BaseException("请先设置菜品价格");
                }
                SetmealDish item = byId.get(dish.getId());
                item.setName(dish.getName());
                item.setPrice(dish.getPrice());
            }
        }
    }

    private void insertItems(Long id, List<SetmealDish> items) {
        for (SetmealDish item : items) {
            item.setSetmealId(id);
        }
        details.insertBatch(items);
    }
}
