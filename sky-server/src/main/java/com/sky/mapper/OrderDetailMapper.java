package com.sky.mapper;

import com.sky.entity.OrderDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderDetailMapper {
    // 调用前确保明细非空，并给每条明细设置订单主键 orderId。
    int insertBatch(@Param("details") List<OrderDetail> details);

    List<OrderDetail> listByOrderIds(@Param("ids") List<Long> ids);
}
