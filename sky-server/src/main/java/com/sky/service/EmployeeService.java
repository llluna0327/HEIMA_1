package com.sky.service;

import com.sky.dto.EmployeeLoginDTO;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.entity.Employee;
import com.sky.result.PageResult;
import com.sky.dto.EmployeeDTO;

public interface EmployeeService {
    // TODO 02 声明登录方法，明确输入和返回类型。

    Employee login(EmployeeLoginDTO employeeLoginDTO);

    //分页查询
    PageResult pageQuery(EmployeePageQueryDTO employeePageQueryDTO);

//    新增员工
    void save(EmployeeDTO employeeDTO);

//    更新员工账号状态
    void startOrStop(Integer status,Long id);

    /**
     * 根据 ID 查询员工信息
     */
    EmployeeDTO getById(Long id);

    /**
     * 编辑员工信息
     */
    void update(EmployeeDTO employeeDTO);
}