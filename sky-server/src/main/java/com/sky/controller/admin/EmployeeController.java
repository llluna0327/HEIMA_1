package com.sky.controller.admin;

import com.sky.constant.JwtClaimsConstant;
import com.sky.dto.EmployeeLoginDTO;
import com.sky.entity.Employee;
import com.sky.properties.JwtProperties;
import com.sky.result.Result;
import com.sky.service.EmployeeService;
import com.sky.utils.JwtUtil;
import com.sky.vo.EmployeeLoginVO;
import org.springframework.web.bind.annotation.*;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.result.PageResult;

import java.util.HashMap;
import java.util.Map;
import com.sky.dto.EmployeeDTO;

@RestController
@RequestMapping("/admin/employee")
public class EmployeeController {
    // TODO 04 添加 @RestController、路由和登录方法，签发令牌并返回 VO。
    private final EmployeeService employeeService;
    private final JwtProperties jwtProperties;

    //构造器注入业务对象和jwt配置对象
    public EmployeeController(EmployeeService employeeService, JwtProperties jwtProperties) {
        this.employeeService = employeeService;
        this.jwtProperties = jwtProperties;
    }

    @PostMapping("/login")
    //Result<EmployeeLoginVO>（返回值类型） VO对象也就是数据对象 放在json的data里的东西
    //@requestbody 调用底层json工具包解析前端传来的json数据
    public Result <EmployeeLoginVO>login(@RequestBody EmployeeLoginDTO employeeLoginDTO) {
        //调用service完成校验
        Employee employee = employeeService.login(employeeLoginDTO);

        //员工id放入jwt的载荷
        Map<String,Object>claims=new HashMap<>();
        claims.put(JwtClaimsConstant.EMP_ID, employee.getId());

        //根据密钥，有效期，载荷生成jwt令牌
        String token= JwtUtil.createJWT(
                jwtProperties.getAdminSecretKey(),
                jwtProperties.getAdminTtl(),
                claims
        );

        //构建返回给前端的数据
        EmployeeLoginVO employeeLoginVO= EmployeeLoginVO.builder()
                .id(employee.getId())
                .userName(employee.getUsername())
                .name(employee.getName())
                .token(token)
                .build();

        return Result.success(employeeLoginVO);

    }

//    员工分页查询
    @GetMapping("/page")
    public Result<PageResult>page(EmployeePageQueryDTO employeePageQueryDTO) {
        PageResult pageResult=employeeService.pageQuery(employeePageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 新增员工
     */
    @PostMapping
    public Result<Void> save(@RequestBody EmployeeDTO employeeDTO) {

        // 调用业务层新增员工
        employeeService.save(employeeDTO);

        // 新增成功，无需返回具体数据
        return Result.success();
    }

    /**
     * 启用或禁用员工账号
     */
    @PostMapping("/status/{status}")
    public Result<Void> startOrStop(
            @PathVariable("status") Integer status,
            @RequestParam("id") Long id) {

        // 调用业务层修改员工状态
        employeeService.startOrStop(status, id);

        return Result.success();
    }


    /**
     * 根据 ID 查询员工信息，用于编辑页面回显
     */
    @GetMapping("/{id}")
    public Result<EmployeeDTO> getById(@PathVariable("id") Long id) {

        EmployeeDTO employeeDTO = employeeService.getById(id);

        return Result.success(employeeDTO);
    }

    /**
     * 编辑员工信息
     */
    @PutMapping
    public Result<Void> update(@RequestBody EmployeeDTO employeeDTO) {

        employeeService.update(employeeDTO);

        return Result.success();
    }


}