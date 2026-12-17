package com.sky.controller.user;

import com.sky.result.Result;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.TimeUnit;

// 管理端也有 DishController，显式命名避免 Spring 注册同名 Bean。
@RestController("userDishController")
@RequestMapping("/user/dish")
public class DishController {
    private final DishService dishService;
    private final RedisTemplate<String, Object> redisTemplate;

    public DishController(DishService dishService,
                          RedisTemplate<String, Object> redisTemplate) {
        this.dishService = dishService;
        this.redisTemplate = redisTemplate;
    }

    // 用户选中分类后，返回该分类下的在售菜品和口味。
    //categoryid是分类id，下面有很多菜
    @GetMapping("/list")
    @SuppressWarnings("unchecked")
    public Result<List<DishVO>> list(@RequestParam("categoryId") Long categoryId) {
        String key="dish_"+categoryId;

        List<DishVO>dishes=(List<DishVO>) redisTemplate.opsForValue().get(key);

        if(dishes!=null)return Result.success(dishes);

        dishes=dishService.listWithFlavor(categoryId);

        redisTemplate.opsForValue().set(key,dishes,30, TimeUnit.MINUTES);

        return Result.success(dishes);

    }
}
