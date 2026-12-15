package com.sky.controller.admin;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.SetmealService;
import com.sky.vo.SetmealVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/setmeal")
public class SetmealController {
    private final SetmealService service;

    public SetmealController(SetmealService service) {
        this.service = service;
    }

    @PostMapping
    public Result<Void> save(@RequestBody SetmealDTO dto) {
        service.saveWithDish(dto);
        return Result.success();
    }

    @GetMapping("/page")
    public Result<PageResult> page(SetmealPageQueryDTO query) {
        return Result.success(service.pageQuery(query));
    }

    @GetMapping("/{id}")
    public Result<SetmealVO> getById(@PathVariable("id") Long id) {
        return Result.success(service.getByIdWithDish(id));
    }

    @PutMapping
    public Result<Void> update(@RequestBody SetmealDTO dto) {
        service.updateWithDish(dto);
        return Result.success();
    }

    @PostMapping("/status/{status}")
    public Result<Void> startOrStop(@PathVariable("status") Integer status,
                                    @RequestParam("id") Long id) {
        service.startOrStop(status, id);
        return Result.success();
    }

    // 单个删除与批量删除共用接口，例如 ?ids=1,2,3
    @DeleteMapping
    public Result<Void> delete(@RequestParam("ids") List<Long> ids) {
        service.deleteBatch(ids);
        return Result.success();
    }
}
