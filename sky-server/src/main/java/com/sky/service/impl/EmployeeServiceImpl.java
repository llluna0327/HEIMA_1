package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.PasswordConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.EmployeeDTO;
import com.sky.dto.EmployeeLoginDTO;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.entity.Employee;
import com.sky.exception.AccountLockedException;
import com.sky.exception.AccountNotFoundException;
import com.sky.exception.BaseException;
import com.sky.exception.PasswordErrorException;
import com.sky.mapper.EmployeeMapper;
import com.sky.result.PageResult;
import com.sky.service.EmployeeService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

@Service
public class EmployeeServiceImpl implements EmployeeService {
    // TODO 03 添加 @Service，注入 Mapper，校验账号、密码和状态。

    //声明需要的数据库访问对象
    private final EmployeeMapper employeeMapper;

    //构造器注入，spring传入代理对象
    public EmployeeServiceImpl(EmployeeMapper employeeMapper) {
        this.employeeMapper = employeeMapper;
    }

//    登录
    @Override
    public Employee login(EmployeeLoginDTO employeeLoginDTO) {
        //获取前端用户名密码
        String username = employeeLoginDTO.getUsername();
        String password = employeeLoginDTO.getPassword();

        //查询员工信息
        Employee employee = employeeMapper.getByUsername(username);

        //检验是否存在
        if (employee == null) {
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }

        //校验密码
        if (password == null){
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        // 计算密码的 MD5 摘要，用于与数据库中的密码摘要比较
        String md5Password = DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8));

        //比较密码
        if(!md5Password.equals(employee.getPassword())){
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        //校验员工账号是否被禁用
        if(StatusConstant.DISABLE.equals(employee.getStatus())){
            throw new AccountLockedException(MessageConstant.ACCOUNT_LOCKED);
        }
        return employee;
    }

//    分页查询
    @Override
    public PageResult pageQuery(EmployeePageQueryDTO employeePageQueryDTO) {

        //设置分页参数，当前页码和每页记录数
        PageHelper.startPage(
                employeePageQueryDTO.getPage(),
                employeePageQueryDTO.getPageSize()
        );

        //调用mapper 执行查询，pagehelper自动分页
        Page<Employee>page=employeeMapper.pageQuery(employeePageQueryDTO);

        //获取总记录数和当前页数据，封装分页结果
        return new PageResult(page.getTotal(), page.getResult());
    }

//    新增
    @Override
    public void save(EmployeeDTO employeeDTO) {
        Employee employee = new Employee();
        BeanUtils.copyProperties(employeeDTO, employee,"id");
        // 3. 设置默认密码，计算 MD5 摘要
        String password = DigestUtils.md5DigestAsHex(
                PasswordConstant.DEFAULT_PASSWORD.getBytes(StandardCharsets.UTF_8)
        );
        employee.setPassword(password);

        employee.setStatus(StatusConstant.ENABLE);

//        LocalDateTime now = LocalDateTime.now();
//        employee.setCreateTime(now);
//        employee.setUpdateTime(now);
//
//
//        Long currentId = BaseContext.getCurrentId();
//        employee.setCreateUser(currentId);
//        employee.setUpdateUser(currentId);

//        调用mapper插入数据库
        employeeMapper.insert(employee);
    }

    @Override
    public void startOrStop(Integer status,Long id){
        // 1. 校验状态，只允许 0 和 1
        if (!StatusConstant.ENABLE.equals(status)
                && !StatusConstant.DISABLE.equals(status)) {
            throw new BaseException("员工状态不合法");
        }

        Long currentId = BaseContext.getCurrentId();

        if (id.equals(currentId)) {
            throw new BaseException("不能修改自己账户");
        }

        // 4. 只设置本次需要修改的属性
        Employee employee = Employee.builder()
                .id(id)
                .status(status)
//                .updateTime(LocalDateTime.now())
//                .updateUser(currentId)
                .build();

        int rows=employeeMapper.update(employee);
        if(rows==0){
            throw new BaseException("员工不存在或不允许修改");
        }

    }


    /**
     * 根据 ID 查询员工信息
     */
    @Override
    public EmployeeDTO getById(Long id) {

        // 根据主键查询员工
        EmployeeDTO employeeDTO = employeeMapper.getById(id);

        // 判断员工是否存在
        if (employeeDTO == null) {
            throw new AccountNotFoundException(
                    MessageConstant.ACCOUNT_NOT_FOUND
            );
        }

        return employeeDTO;
    }

    /**
     * 编辑员工信息
     */
    @Override
    public void update(EmployeeDTO employeeDTO) {

        // 1. 修改操作必须指定目标员工 ID
        if (employeeDTO.getId() == null) {
            throw new BaseException("员工ID不能为空");
        }

        // 2. 创建实体对象，复制表单数据
        Employee employee = new Employee();
        BeanUtils.copyProperties(employeeDTO, employee);

        // 3. 设置修改时间和修改人
//        employee.setUpdateTime(LocalDateTime.now());
//        employee.setUpdateUser(BaseContext.getCurrentId());

        // 4. 复用之前编写的动态更新 SQL
        int rows = employeeMapper.update(employee);

        // 5. 判断是否成功匹配员工
        if (rows == 0) {
            throw new BaseException("员工不存在或不允许修改");
        }
    }
}