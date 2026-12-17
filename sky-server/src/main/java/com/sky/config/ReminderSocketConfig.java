package com.sky.config;

import com.sky.websocket.ReminderSocket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocket
@Profile("dev")
@RequiredArgsConstructor
public class ReminderSocketConfig implements WebSocketConfigurer {

    private final ReminderSocket reminderSocket;

    @Override
    public void registerWebSocketHandlers(
            WebSocketHandlerRegistry registry) {

        // 注册WebSocket处理器和连接路径
        registry.addHandler(reminderSocket, "/ws/order-reminders")
                .setAllowedOrigins(
                        "http://localhost:5173",
                        "http://127.0.0.1:5173"
                );
    }
}