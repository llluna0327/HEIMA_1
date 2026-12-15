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
public class JwtTokenAdminInterceptor implements HandlerInterceptor {
    // TODO 06 实现令牌验证，成功后保存员工 ID，请求结束清理上下文。
    // 练习期间默认拒绝受保护请求。登录路径已由 WebMvcConfiguration 放行。

    private final JwtProperties jwtProperties;

    //依赖注入
    public JwtTokenAdminInterceptor(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        //不是controller，放行
        if(!(handler instanceof HandlerMethod)) {
            return true;
        }

        //请求头拿token
        String token=request.getHeader(jwtProperties.getAdminTokenName());

        try{
            //校验jwt签名和有效期，获取载荷
            Claims claims=JwtUtil.parseJWT(
                    jwtProperties.getAdminSecretKey(),
                    token
            );

            //获取登陆时存入令牌的员工id
            Long empId=Long.valueOf(
                    String.valueOf(claims.get(JwtClaimsConstant.EMP_ID))
            );

            //将员工id保存到当前线程
            BaseContext.setCurrentId(empId);

            return true;
        }catch (JwtException | IllegalArgumentException e){
            // 令牌缺失、无效、过期或员工 ID 格式错误
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            // 拦截请求
            return false;
        }
    }
    //处理完成后执行
    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex){
        //清理当前线程的员工id，防止线程复用，数据混乱
        BaseContext.removeCurrentId();
    }
}