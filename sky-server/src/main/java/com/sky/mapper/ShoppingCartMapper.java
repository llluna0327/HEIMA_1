package com.sky.mapper;

import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ShoppingCartMapper {
    // 即使购物车为空，用户行也存在。同一用户的写操作在事务中按顺序执行。
    @Select("SELECT id FROM `user` WHERE id = #{userId} FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    // MySQL 的 <=> 可以匹配两边都为 NULL 的情况，避免无口味商品被重复插入。
    @Select("SELECT * FROM shopping_cart WHERE user_id = #{userId} " +
            "AND dish_id <=> #{dishId} AND setmeal_id <=> #{setmealId} " +
            "AND NULLIF(dish_flavor, '') <=> #{dishFlavor}")
    ShoppingCart findItem(ShoppingCart item);

    @Select("SELECT * FROM shopping_cart WHERE user_id = #{userId} ORDER BY create_time DESC, id DESC")
    List<ShoppingCart> listByUserId(@Param("userId") Long userId);

    @Insert("INSERT INTO shopping_cart (user_id, dish_id, setmeal_id, dish_flavor, name, image, amount, number, create_time) " +
            "VALUES (#{userId}, #{dishId}, #{setmealId}, #{dishFlavor}, #{name}, #{image}, #{amount}, 1, NOW())")
    void insert(ShoppingCart item);

    int insertBatch(@Param("items") List<ShoppingCart> items);

    // 再来一单时按原订单数量追加，并以当前商品信息刷新购物车。
    @Update("UPDATE shopping_cart SET number = number + #{number}, name = #{name}, image = #{image}, " +
            "amount = #{amount} WHERE user_id = #{userId} AND id = #{id}")
    int addQuantity(ShoppingCart item);

    @Update("UPDATE shopping_cart SET number = number + 1, name = #{name}, image = #{image}, amount = #{amount} " +
            "WHERE user_id = #{userId} AND id = #{id}")
    void increment(ShoppingCart item);

    @Update("UPDATE shopping_cart SET number = number - 1 WHERE user_id = #{userId} AND id = #{id} AND number > 1")
    void decrement(ShoppingCart item);

    @Delete("DELETE FROM shopping_cart WHERE user_id = #{userId} AND id = #{id}")
    void deleteItem(ShoppingCart item);

    @Delete("DELETE FROM shopping_cart WHERE user_id = #{userId}")
    int clear(@Param("userId") Long userId);
}
