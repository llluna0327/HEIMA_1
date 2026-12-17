package com.sky.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderCancellationMapper {

    // 用户取消自己的订单
    @Update("UPDATE orders SET " +
            "status = 6, " +
            "cancel_time = NOW(), " +
            "cancel_reason = '用户取消', " +
            "pay_status = CASE WHEN pay_status = 1 " +
            "THEN 2 ELSE 0 END " +
            "WHERE id = #{id} " +
            "AND user_id = #{userId} " +
            "AND ((status = 1 AND pay_status = 0) " +
            "OR (status = 2 AND pay_status = 1))")
    int cancelOwned(@Param("id") Long id,
                    @Param("userId") Long userId);

    // 商家拒单：只有待接单且已支付的订单允许拒单
    @Update("UPDATE orders SET " +
            "status = 6, " +
            "pay_status = 2, " +
            "cancel_time = NOW(), " +
            "rejection_reason = #{reason} " +
            "WHERE id = #{id} " +
            "AND status = 2 AND pay_status = 1")
    int reject(@Param("id") Long id,
               @Param("reason") String reason);

    // 商家取消订单：已接单但尚未派送
    @Update("UPDATE orders SET " +
            "status = 6, " +
            "pay_status = 2, " +
            "cancel_time = NOW(), " +
            "cancel_reason = #{reason} " +
            "WHERE id = #{id} " +
            "AND status = 3 AND pay_status = 1")
    int cancelAccepted(@Param("id") Long id,
                       @Param("reason") String reason);
}