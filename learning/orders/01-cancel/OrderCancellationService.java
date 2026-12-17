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

    public void cancelOwned(Long id) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new OrderBusinessException("请先登录");
        }
        requireSuccess(mapper.cancelOwned(id, userId));
    }

    public void reject(OrdersRejectionDTO dto) {
        requireSuccess(mapper.reject(dto.getId(), reason(dto.getRejectionReason())));
    }

    public void cancelAccepted(OrdersCancelDTO dto) {
        requireSuccess(mapper.cancelAccepted(dto.getId(), reason(dto.getCancelReason())));
    }

    private String reason(String text) {
        if (!StringUtils.hasText(text) || text.trim().length() > 255) {
            throw new OrderBusinessException("请填写 1 到 255 字的原因");
        }
        return text.trim();
    }

    private void requireSuccess(int rows) {
        if (rows != 1) {
            throw new OrderBusinessException("订单不存在或当前状态不允许此操作");
        }
    }
}
