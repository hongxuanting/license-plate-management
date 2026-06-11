package org.example.exception;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
/**
 * 全局异常处理器（Spring Web）。
 *
 * <p>职责：把后端抛出的异常转换为前端可统一消费的 {@link Result} 格式。</p>
 *
 * <p>处理策略：
 * <ul>
 *   <li>{@link BusinessException}：返回其自带 code/message（属于“可预期失败”）</li>
 *   <li>其他 {@link Exception}：统一包装为 500，并记录堆栈日志（属于“系统异常”）</li>
 * </ul>
 */
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    /**
     * 处理业务异常。
     *
     * @param e 业务异常
     * @return 统一错误响应（code/message 来自异常本身）
     */
    public Result<?> handleBusinessException(BusinessException e) {
        log.error("业务异常: {}", e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    /**
     * 兜底处理所有未显式捕获的异常。
     *
     * @param e 任意异常
     * @return 统一错误响应（500）
     */
    public Result<?> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error("500", "系统内部错误: " + e.getMessage());
    }
}
