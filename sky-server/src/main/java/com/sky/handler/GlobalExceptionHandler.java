package com.sky.handler;
import com.sky.exception.BaseException;
import com.sky.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DuplicateKeyException;

@RestControllerAdvice
@Slf4j

public class GlobalExceptionHandler {
    // TODO 05 添加 @RestControllerAdvice，把业务异常转换成统一错误响应。

    //捕获baseexception及其子类异常
    @ExceptionHandler(BaseException.class)
    public Result<Void>exceptionHandler(BaseException ex) {

        // 记录异常信息
        log.warn("业务异常：{}", ex.getMessage());

        // 返回统一的错误响应
        return Result.error(ex.getMessage());
    }


    /**
     * 处理数据库唯一约束冲突
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicateKey(DuplicateKeyException ex) {

        // 记录异常信息，方便开发人员排查
        log.warn("数据库唯一约束冲突：{}", ex.getMessage());

        // 当前员工表的用户名唯一索引冲突
        if (ex.getMessage() != null && ex.getMessage().contains("username")) {
            return Result.error("用户名已存在");
        }

        // 其他唯一约束冲突
        return Result.error("数据已存在");
    }
}