package com.sky.websocket;


import com.alibaba.fastjson.JSON;
import com.sky.constant.JwtClaimsConstant;
import com.sky.event.OrderPaidEvent;
import com.sky.properties.JwtProperties;
import com.sky.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
@Component
@Profile("dev")
@Slf4j
public class ReminderSocket extends TextWebSocketHandler {

    private final JwtProperties jwtProperties;

    private final Map<WebSocketSession,Long>admins=new ConcurrentHashMap<>();
    //客户端建立连接时执行
    @Override
    public void afterConnectionEstablished(
            WebSocketSession session
    ){
        log.info("建立连接，连接ID：{}", session.getId());
    }

    @Override
    protected void handleTextMessage(
            WebSocketSession session,
            TextMessage message) throws Exception {

        // 获取客户端发送的JWT
        String token = message.getPayload();

        try {
            // 校验管理员JWT
            Claims claims = JwtUtil.parseJWT(
                    jwtProperties.getAdminSecretKey(),
                    token
            );

            // 获取员工ID
            Object empId = claims.get(JwtClaimsConstant.EMP_ID);

            if (empId != null && claims.getExpiration() != null) {

                // 获取令牌过期时间
                long expiration = claims.getExpiration().getTime();

                // 保存认证成功的连接
                admins.put(session, expiration);

                log.info("商家认证成功，员工ID：{}", empId);

                return;
            }

        } catch (JwtException | IllegalArgumentException e) {
            log.warn("WebSocket身份认证失败");
        }

        // 认证失败，移除并关闭连接
        admins.remove(session);
        session.close(CloseStatus.POLICY_VIOLATION);
    }

    @Override
    public  void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ){
        admins.remove(session);
        log.info("连接关闭，连接ID：{}", session.getId());
    }

    // 返回成功发送的连接数，供催单接口判断是否有商家在线。
    public int sendToAll(String message){
        int sent = 0;
        //遍历连接
        for(WebSocketSession session : admins.keySet()){
            try{
                //防止多个线程同时向一个连接发消息
                synchronized (session){
                    Long expiration = admins.get(session);

                    //检查连接是否有效
                    if(!session.isOpen()||expiration==null||expiration<=System.currentTimeMillis()){
                        admins.remove(session);
                        if (session.isOpen()){
                            session.close(CloseStatus.POLICY_VIOLATION);
                        }
                        continue;
                    }
                    // 向客户端发送消息
                    session.sendMessage(new TextMessage(message));
                    sent++;

                    log.info("消息推送成功，连接ID：{}", session.getId());
                }
            }catch(IOException|IllegalStateException  e){
                //移除连接
                admins.remove(session);
                log.error("消息推送失败，连接ID：{}", session.getId(), e);
            }
        }
        return sent;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onOrderPaid(OrderPaidEvent event){
        //构造推送信息
        Map<String,Object>message=new HashMap<>();

        message.put("type", 1);
        message.put("orderId", event.getOrderId());
        message.put("content",
                "您有新的订单，订单号：" + event.getOrderNumber());

        // 将Map转换成JSON字符串
        String json = JSON.toJSONString(message);

        // 向在线商家推送消息
        sendToAll(json);

    }
}
