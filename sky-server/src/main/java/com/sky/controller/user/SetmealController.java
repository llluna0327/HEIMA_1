package com.sky.controller.user;

import com.sky.entity.Setmeal;
import com.sky.result.Result;
import com.sky.service.SetmealService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 管理端也有 SetmealController，显式指定 Bean 名称避免冲突。
@RestController("userSetmealController")
@RequestMapping("/user/setmeal")
public class SetmealController {
    private final SetmealService setmealService;

    public SetmealController(SetmealService setmealService) {
        this.setmealService = setmealService;
    }

    @GetMapping("/list")
    public Result<List<Setmeal>> list(@RequestParam("categoryId") Long categoryId) {
        return Result.success(setmealService.listOnSale(categoryId));
    }
}
