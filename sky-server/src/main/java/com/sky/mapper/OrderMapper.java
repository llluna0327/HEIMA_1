package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import com.sky.vo.OrderStatisticsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderMapper {
    // 插入后通过 orders.getId() 获取自增主键，用于关联订单明细。
    void insert(Orders orders);

    // 同时校验业务订单号和当前用户，避免查询到其他用户的订单。
    Orders getByNumberAndUserId(@Param("number") String number, @Param("userId") Long userId);

    // 返回受影响行数。若为 0，调用方需要确认订单是否已支付或已取消。
    int paySuccess(Orders orders);

    Page<Orders> pageQuery(OrdersPageQueryDTO query);

    @Select("SELECT * FROM orders WHERE id = #{id} AND user_id = #{userId}")
    Orders getOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT * FROM orders WHERE id = #{id}")
    Orders getById(@Param("id") Long id);

    OrderStatisticsVO statistics();

    // 只有订单仍处于预期状态时才允许流转。
    int advance(@Param("id") Long id, @Param("fromStatus") int fromStatus,
                @Param("toStatus") int toStatus);
}
