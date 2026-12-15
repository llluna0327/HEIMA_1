package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.EmployeeDTO;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.entity.Employee;
import com.sky.enumeration.OperationType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;

@Mapper
public interface EmployeeMapper {
    // TODO 01 先按用户名查询员工。跟写时加入 @Mapper、@Select 和方法声明。
    @Select("select * from employee where username=#{username}")
    Employee getByUsername(String username);

    //员工分页查询，支持姓名模糊搜索
    Page<Employee> pageQuery(EmployeePageQueryDTO employeePageQueryDTO);


    /**
     * 新增员工
     */
    @AutoFill(OperationType.INSERT)
    @Insert("INSERT INTO employee " +
            "(name, username, password, phone, sex, id_number, status, " +
            "create_time, update_time, create_user, update_user) " +
            "VALUES " +
            "(#{name}, #{username}, #{password}, #{phone}, #{sex}, " +
            "#{idNumber}, #{status}, #{createTime}, #{updateTime}, " +
            "#{createUser}, #{updateUser})")
    void insert(Employee employee);


    /**
     * 根据员工 ID 动态更新员工信息
     * 返回受影响的记录数
     */
    @AutoFill(OperationType.UPDATE)
    int update(Employee employee);

    /**
     * 根据 ID 查询员工，供编辑页面回显
     * 只查询表单需要的字段，避免返回密码
     */
    @Select("SELECT id, username, name, phone, sex, id_number " +
            "FROM employee WHERE id = #{id}")
    EmployeeDTO getById(Long id);




}