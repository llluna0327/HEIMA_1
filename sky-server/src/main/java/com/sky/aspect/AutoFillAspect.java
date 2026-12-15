package com.sky.aspect;

import com.sky.annotation.AutoFill;
import com.sky.constant.AutoFillConstant;
import com.sky.context.BaseContext;
import com.sky.enumeration.OperationType;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * 公共字段自动填充切面
 */
@Aspect
@Component
@Slf4j
public class AutoFillAspect {

    /**
     * 定义切入点
     * 匹配 mapper 包下添加了 @AutoFill 注解的方法
     */
    @Pointcut("execution(* com.sky.mapper.*.*(..)) && @annotation(com.sky.annotation.AutoFill)")
    public void autoFillPointCut() {
    }

    /**
     * 前置通知，在目标方法执行之前运行
     */
    @Before("autoFillPointCut()")
    public void autoFill(JoinPoint joinPoint) {

        // 获取当前被拦截的方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();

        // 通过反射获取方法对象
        Method method = signature.getMethod();

        // 获取方法上的 @AutoFill 注解
        AutoFill autoFill = method.getAnnotation(AutoFill.class);

        // 获取注解中的操作类型 INSERT 或 UPDATE
        OperationType operationType = autoFill.value();

        // 获取调用方法时传入的所有参数
        Object[] args = joinPoint.getArgs();

        // 防止参数为空
        if (args.length == 0 || args[0] == null) {
            return;
        }

        // 获取需要填充公共字段的实体对象
        Object entity = args[0];



// 获取当前时间和当前登录员工ID
        LocalDateTime now = LocalDateTime.now();
        Long currentId = BaseContext.getCurrentId();

// 获取实体对象的运行时类型
        Class<?> clazz = entity.getClass();

        try {
            // 新增操作需要额外填充创建时间和创建人
            if (operationType == OperationType.INSERT) {

                // 通过反射获取setter方法
                Method setCreateTime = clazz.getMethod(
                        AutoFillConstant.SET_CREATE_TIME, LocalDateTime.class);

                Method setCreateUser = clazz.getMethod(
                        AutoFillConstant.SET_CREATE_USER, Long.class);

                // 调用setter方法，给对象赋值
                setCreateTime.invoke(entity, now);
                setCreateUser.invoke(entity, currentId);
            }

            // 新增和修改操作都需要填充更新时间和更新人
            Method setUpdateTime = clazz.getMethod(
                    AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class);

            Method setUpdateUser = clazz.getMethod(
                    AutoFillConstant.SET_UPDATE_USER, Long.class);

            setUpdateTime.invoke(entity, now);
            setUpdateUser.invoke(entity, currentId);

        } catch (ReflectiveOperationException e) {
            // 自动填充失败时抛出异常，阻止错误数据写入数据库
            throw new RuntimeException("公共字段自动填充失败", e);
        }
    }
}