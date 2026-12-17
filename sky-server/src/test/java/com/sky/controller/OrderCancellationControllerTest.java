package com.sky.controller;

import com.sky.context.BaseContext;
import com.sky.handler.GlobalExceptionHandler;
import com.sky.mapper.OrderCancellationMapper;
import com.sky.service.OrderCancellationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

// 使用真实 Controller 和 Service，模拟数据库返回的行数，不启动 HTTP 服务。
class OrderCancellationControllerTest {
    private final OrderCancellationMapper mapper = mock(OrderCancellationMapper.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new OrderCancellationController(new OrderCancellationService(mapper)))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @AfterEach
    void cleanup() {
        BaseContext.removeCurrentId();
    }

    @Test
    void cancelUsesCurrentUserAndReportsStateConflict() throws Exception {
        BaseContext.setCurrentId(7L);
        when(mapper.cancelOwned(9L, 7L)).thenReturn(1, 0);
        mvc.perform(put("/user/order/cancel/9").param("userId", "88"))
                .andExpect(jsonPath("$.code").value(1));
        mvc.perform(put("/user/order/cancel/9")).andExpect(jsonPath("$.code").value(0));
        verify(mapper, times(2)).cancelOwned(9L, 7L);
    }

    @Test
    void rejectAndCancelUseDifferentReasons() throws Exception {
        when(mapper.reject(9L, "售罄")).thenReturn(1);
        when(mapper.cancelAccepted(10L, "设备故障")).thenReturn(1);
        mvc.perform(put("/admin/order/rejection").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":9,\"rejectionReason\":\" 售罄 \"}"))
                .andExpect(jsonPath("$.code").value(1));
        mvc.perform(put("/admin/order/cancel").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":10,\"cancelReason\":\"设备故障\"}"))
                .andExpect(jsonPath("$.code").value(1));
    }

    @Test
    void blankReasonNeverReachesDatabase() throws Exception {
        mvc.perform(put("/admin/order/rejection").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":9,\"rejectionReason\":\" \"}"))
                .andExpect(jsonPath("$.code").value(0));
        verifyNoInteractions(mapper);
    }
}
