package com.sky.service;

import com.sky.context.BaseContext;
import com.sky.dto.OrdersCancelDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.OrderCancellationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Profile("dev")
@RequiredArgsConstructor
public class OrderCancellationService {

    private final OrderCancellationMapper mapper;

    // 用户取消订单
    public void cancelOwned(Long id) {

        Long userId = BaseContext.getCurrentId();

        if (userId == null) {
            throw new OrderBusinessException("请先登录");
        }

        int rows = mapper.cancelOwned(id, userId);

        requireSuccess(rows);
    }

    // 商家拒单
    public void reject(OrdersRejectionDTO dto) {

        String reason = checkReason(dto.getRejectionReason());

        int rows = mapper.reject(dto.getId(), reason);

        requireSuccess(rows);
    }

    // 商家取消订单
    public void cancelAccepted(OrdersCancelDTO dto) {

        String reason = checkReason(dto.getCancelReason());

        int rows = mapper.cancelAccepted(dto.getId(), reason);

        requireSuccess(rows);
    }

    // 公共方法：校验取消或拒单原因
    private String checkReason(String text) {

        if (!StringUtils.hasText(text)
                || text.trim().length() > 255) {

            throw new OrderBusinessException(
                    "请填写1到255字的原因");
        }

        return text.trim();
    }

    // 公共方法：校验数据库更新结果
    private void requireSuccess(int rows) {

        if (rows != 1) {
            throw new OrderBusinessException(
                    "订单不存在或当前状态不允许此操作");
        }
    }
}