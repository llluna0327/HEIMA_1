package com.sky.mapper;

import com.sky.entity.User;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper {

    // 根据openid查询用户是否已经注册
    @Select("select * from `user` where openid = #{openid}")
    User getByOpenid(String openid);

    // 新用户自动注册
    @Insert("insert into `user` (openid, create_time) " +
            "values (#{openid}, #{createTime})")
    //启动主键回填，获取数据库自增主键，然后把这个值按在“id”身上
    //作用是注册后，后端获取id来生成jwt鉴权
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(User user);
}