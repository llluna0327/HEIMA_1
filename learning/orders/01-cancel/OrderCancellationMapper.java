package com.sky.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

// 练习环境没有外部资金流。用一次条件更新同时修改订单状态和模拟退款状态。
@Mapper
public interface OrderCancellationMapper {
    // 用户只能取消自己的待付款、待接单订单。已付款改为已退款，未付款保留 0。
    @Update("UPDATE orders SET status = 6, cancel_time = NOW(), cancel_reason = '用户取消', " +
            "pay_status = CASE WHEN pay_status = 1 THEN 2 ELSE 0 END " +
            "WHERE id = #{id} AND user_id = #{userId} " +
            "AND ((status = 1 AND pay_status = 0) OR (status = 2 AND pay_status = 1))")
    int cancelOwned(@Param("id") Long id, @Param("userId") Long userId);

    // 拒单与接单竞争同一个前置状态。谁先成功，另一个 UPDATE 就影响 0 行。
    @Update("UPDATE orders SET status = 6, pay_status = 2, cancel_time = NOW(), " +
            "rejection_reason = #{reason} WHERE id = #{id} AND status = 2 AND pay_status = 1")
    int reject(@Param("id") Long id, @Param("reason") String reason);

    // 本练习约定商家只能在接单后、派送前取消。
    @Update("UPDATE orders SET status = 6, pay_status = 2, cancel_time = NOW(), " +
            "cancel_reason = #{reason} WHERE id = #{id} AND status = 3 AND pay_status = 1")
    int cancelAccepted(@Param("id") Long id, @Param("reason") String reason);
}
