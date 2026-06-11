package org.example.exception;

/**
 * 业务异常（受控异常）。
 *
 * <p>用途：当请求参数非法、资源不存在、第三方调用失败等“可预期问题”发生时抛出，
 * 由 {@link GlobalExceptionHandler} 捕获并转换为统一的 {@code Result} 返回给前端。</p>
 *
 * <p>与系统异常（{@link Exception}）的区别：业务异常通常会携带明确的业务 code/message。</p>
 */
public class BusinessException extends RuntimeException {
    /**
     * 业务错误码（字符串），用于前端区分错误类型。
     */
    private String code;

    /**
     * 构造业务异常（默认 code="500"）。
     *
     * @param message 错误信息
     */
    public BusinessException(String message) {
        super(message);
        this.code = "500";
    }

    /**
     * 构造业务异常（自定义 code）。
     *
     * @param code    业务错误码（例如 "404"）
     * @param message 错误信息
     */
    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 获取业务错误码。
     *
     * @return code
     */
    public String getCode() {
        return code;
    }
}
