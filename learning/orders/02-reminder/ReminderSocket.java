package com.sky.websocket;

import com.sky.constant.JwtClaimsConstant;
import com.sky.properties.JwtProperties;
import com.sky.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class ReminderSocket extends TextWebSocketHandler {
    private final JwtProperties jwt;
    // 只保存已认证的商家连接及其到期时间。此示例按单店、单实例设计。
    private final Map<WebSocketSession, Long> admins = new ConcurrentHashMap<>();

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        // 浏览器连接后第一条消息发送员工 JWT。连接建立本身不代表登录成功。
        try {
            Claims claims = JwtUtil.parseJWT(jwt.getAdminSecretKey(), message.getPayload());
            if (claims.get(JwtClaimsConstant.EMP_ID) != null && claims.getExpiration() != null) {
                admins.put(session, claims.getExpiration().getTime());
                return;
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // 无效令牌和缺少员工身份的令牌统一关闭，不打印令牌。
        }
        admins.remove(session);
        session.close(CloseStatus.POLICY_VIOLATION);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        admins.remove(session);
    }

    public int notifyAdmins(Long orderId) {
        TextMessage message = new TextMessage("{\"type\":2,\"orderId\":" + orderId + "}");
        int sent = 0;
        for (WebSocketSession session : admins.keySet()) {
            try {
                // 同一个连接不能由多个线程同时发送消息。
                synchronized (session) {
                    if (!session.isOpen() || admins.getOrDefault(session, 0L) <= System.currentTimeMillis()) {
                        admins.remove(session);
                        if (session.isOpen()) session.close(CloseStatus.POLICY_VIOLATION);
                        continue;
                    }
                    session.sendMessage(message);
                    sent++;
                }
            } catch (IOException | IllegalStateException ex) {
                admins.remove(session);
            }
        }
        return sent;
    }
}
