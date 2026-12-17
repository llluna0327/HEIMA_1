package com.sky.interceptor;

import com.sky.constant.JwtClaimsConstant;
import com.sky.context.BaseContext;
import com.sky.properties.JwtProperties;
import com.sky.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class JwtTokenUserInterceptor implements HandlerInterceptor {
    private final JwtProperties jwtProperties;

    public JwtTokenUserInterceptor(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,Object handler){
        //不是controller放行
        if(!(handler instanceof HandlerMethod)){
            return true;
        }

        //请求头获取用户端token
        String token=request.getHeader(jwtProperties.getUserTokenName());

        try{
            String secret=jwtProperties.getUserSecretKey();

            //防止使用未配置的密钥验签
            if (secret == null || secret.isBlank() || secret.startsWith("${")) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                return false;
            }

            //验证签名和有效期
            Claims claims= JwtUtil.parseJWT(secret,token);

            //获取用户id
            Long userId=Long.valueOf(
                    String.valueOf(claims.get(JwtClaimsConstant.USER_ID))
            );
            //用户id存到当前线程
            BaseContext.setCurrentId(userId);

            return true;
        }catch (JwtException|IllegalArgumentException e){
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request,HttpServletResponse response,Object handler,Exception ex){
        //结束后清理threadlocal
        BaseContext.removeCurrentId();
    }
}
