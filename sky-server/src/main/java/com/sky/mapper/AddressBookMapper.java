package com.sky.mapper;

import com.sky.entity.AddressBook;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface AddressBookMapper {
    @Select("SELECT * FROM address_book WHERE user_id = #{userId} ORDER BY is_default DESC, id DESC")
    List<AddressBook> list(@Param("userId") Long userId);

    // 地址 ID 来自请求，必须同时校验当前用户，避免跨用户操作。
    @Select("SELECT * FROM address_book WHERE user_id = #{userId} AND id = #{id}")
    AddressBook getById(@Param("userId") Long userId, @Param("id") Long id);

    @Select("SELECT * FROM address_book WHERE user_id = #{userId} AND is_default = 1")
    AddressBook getDefault(@Param("userId") Long userId);

    @Insert("INSERT INTO address_book (user_id, consignee, sex, phone, province_code, province_name, " +
            "city_code, city_name, district_code, district_name, detail, label, is_default) VALUES " +
            "(#{userId}, #{consignee}, #{sex}, #{phone}, #{provinceCode}, #{provinceName}, " +
            "#{cityCode}, #{cityName}, #{districtCode}, #{districtName}, #{detail}, #{label}, 0)")
    void insert(AddressBook address);

    // 编辑地址不改变归属和默认状态。
    @Update("UPDATE address_book SET consignee=#{consignee}, sex=#{sex}, phone=#{phone}, " +
            "province_code=#{provinceCode}, province_name=#{provinceName}, city_code=#{cityCode}, " +
            "city_name=#{cityName}, district_code=#{districtCode}, district_name=#{districtName}, " +
            "detail=#{detail}, label=#{label} WHERE user_id=#{userId} AND id=#{id}")
    int update(AddressBook address);

    @Delete("DELETE FROM address_book WHERE user_id = #{userId} AND id = #{id}")
    int delete(@Param("userId") Long userId, @Param("id") Long id);

    // 先锁定同一用户的地址，再切换默认项，避免两个请求同时设置不同的默认地址。
    @Select("SELECT id FROM address_book WHERE user_id = #{userId} ORDER BY id FOR UPDATE")
    List<Long> lockIds(@Param("userId") Long userId);

    @Update("UPDATE address_book SET is_default = CASE WHEN id = #{id} THEN 1 ELSE 0 END " +
            "WHERE user_id = #{userId} AND (is_default = 1 OR id = #{id})")
    void setDefault(@Param("userId") Long userId, @Param("id") Long id);
}
