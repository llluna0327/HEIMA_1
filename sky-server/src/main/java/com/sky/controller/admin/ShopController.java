package com.sky.controller.admin;


import com.sky.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

@RestController("adminShopController")
@RequestMapping("/admin/shop")
public class ShopController {
    //redis存营业状态的键
    public static final String KEY="SHOP_STATUS";

    @Autowired
    private RedisTemplate<String,Object>redisTemplate;

//    设置店铺运营状态
    @PutMapping("/{status}")
    public Result<Void>setStatus(@PathVariable Integer status){
        //营业状态写进redis
        //opsforvalue 获取操作 Redis String 类型的对象
        redisTemplate.opsForValue().set(KEY,status);
        if (status != 0 && status != 1) {
            return Result.error("营业状态只能为0或1");
        }
        return Result.success();
    }

    @GetMapping("/status")
    public Result<Integer> getStatus(){
        // 从Redis中获取营业状态
        Integer status=(Integer) redisTemplate.opsForValue().get(KEY);
        if(status==null){
            status=0;
        }
        return Result.success(status);
    }

}
