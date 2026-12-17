package com.sky.service.impl;

import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.ShoppingCart;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.exception.UserNotLoginException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.service.ShoppingCartService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.util.List;

@Service
public class ShoppingCartServiceImpl implements ShoppingCartService {
    private final ShoppingCartMapper cart;
    private final DishMapper dishes;
    private final SetmealMapper setmeals;

    public ShoppingCartServiceImpl(ShoppingCartMapper cart, DishMapper dishes, SetmealMapper setmeals) {
        this.cart = cart;
        this.dishes = dishes;
        this.setmeals = setmeals;
    }

    @Override
    @Transactional
    public void add(ShoppingCartDTO dto) {
        ShoppingCart item = buildItem(dto);
        // 每次加购都检查在售状态，并从数据库获取最新单价。
        loadProduct(item);
        ShoppingCart existing = cart.findItem(item);
        if (existing == null) {
            cart.insert(item);
        } else {
            item.setId(existing.getId());
            cart.increment(item);
        }
    }

    @Override
    public List<ShoppingCart> list() {
        return cart.listByUserId(currentUserId());
    }

    @Override
    @Transactional
    public void sub(ShoppingCartDTO dto) {
        // 商品停售后，用户仍然可以把它移出购物车。
        ShoppingCart existing = cart.findItem(buildItem(dto));
        if (existing == null) {
            throw new ShoppingCartBusinessException("购物车中没有该商品");
        }
        if (existing.getNumber() == 1) {
            cart.deleteItem(existing);
        } else {
            cart.decrement(existing);
        }
    }

    @Override
    @Transactional
    public void clean() {
        cart.clear(lockCurrentUser());
    }

    private Long currentUserId() {
        // 只使用 JWT 拦截器写入的用户 ID。
        Long id = BaseContext.getCurrentId();
        if (id == null) {
            throw new UserNotLoginException("请先登录");
        }
        return id;
    }

    private Long lockCurrentUser() {
        Long id = currentUserId();
        if (cart.lockUser(id) == null) {
            throw new UserNotLoginException("用户不存在，请重新登录");
        }
        return id;
    }

    private ShoppingCart buildItem(ShoppingCartDTO dto) {
        // 两个 ID 都为空或都有值时，无法确定商品类型。
        if (dto == null || (dto.getDishId() == null) == (dto.getSetmealId() == null)) {
            throw new ShoppingCartBusinessException("请选择一种菜品或套餐");
        }
        // 套餐不区分口味，菜品未选口味时统一存 NULL。
        String flavor = dto.getDishId() != null && StringUtils.hasText(dto.getDishFlavor())
                ? dto.getDishFlavor().trim() : null;
        return ShoppingCart.builder()
                .userId(lockCurrentUser())
                .dishId(dto.getDishId())
                .setmealId(dto.getSetmealId())
                .dishFlavor(flavor)
                .build();
    }

    private void loadProduct(ShoppingCart item) {
        if (item.getDishId() != null) {
            Dish dish = dishes.getById(item.getDishId());
            if (dish == null || !StatusConstant.ENABLE.equals(dish.getStatus())) {
                throw new ShoppingCartBusinessException("菜品不存在或已停售");
            }
            item.setName(dish.getName());
            item.setImage(dish.getImage());
            item.setAmount(dish.getPrice());
        } else {
            Setmeal meal = setmeals.getById(item.getSetmealId());
            if (meal == null || !StatusConstant.ENABLE.equals(meal.getStatus())) {
                throw new ShoppingCartBusinessException("套餐不存在或已停售");
            }
            item.setName(meal.getName());
            item.setImage(meal.getImage());
            item.setAmount(meal.getPrice());
        }
    }
}
