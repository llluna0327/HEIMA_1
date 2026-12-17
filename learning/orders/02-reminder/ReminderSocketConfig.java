package com.sky.config;

import com.sky.websocket.ReminderSocket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.socket.config.annotation.*;

@Profile("dev")
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class ReminderSocketConfig implements WebSocketConfigurer {
    private final ReminderSocket socket;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 本机 Vite 的开发地址，端口变化时同步调整。
        registry.addHandler(socket, "/ws/order-reminders")
                .setAllowedOrigins("http://localhost:5173", "http://127.0.0.1:5173");
    }
}
