package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
/**
 * 通用 API 响应包装类。
 *
 * <p>约定返回结构：
 * <ul>
 *   <li>code：业务状态码（"200" 表示成功，其他表示失败）</li>
 *   <li>message：提示信息（可用于前端 toast/错误展示）</li>
 *   <li>data：实际返回数据（成功时通常非空；失败时通常为 null）</li>
 * </ul>
 *
 * <p>第三方库说明：Lombok {@link Data}/{@link NoArgsConstructor}/{@link AllArgsConstructor} 生成样板代码。</p>
 *
 * @param <T> data 的类型
 */
public class Result<T> {
    /**
     * 业务状态码（字符串形式，便于前后端统一比较）。
     */
    private String code;
    /**
     * 提示信息（成功/失败原因）。
     */
    private String message;
    /**
     * 返回数据载荷（payload）。
     */
    private T data;

    /**
     * 构造成功响应（默认 message 为“操作成功”）。
     *
     * @param data 返回数据
     * @return 成功响应对象
     * @param <T> data 类型
     */
    public static <T> Result<T> success(T data) {
        return new Result<>("200", "操作成功", data);
    }

    /**
     * 构造成功响应（自定义 message）。
     *
     * @param message 成功提示
     * @param data    返回数据
     * @return 成功响应对象
     * @param <T> data 类型
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>("200", message, data);
    }

    /**
     * 构造失败响应（默认 code 为 "500"）。
     *
     * @param message 失败提示
     * @return 失败响应对象
     * @param <T> data 类型
     */
    public static <T> Result<T> error(String message) {
        return new Result<>("500", message, null);
    }

    /**
     * 构造失败响应（自定义 code + message）。
     *
     * @param code    失败码（例如 "404"）
     * @param message 失败提示
     * @return 失败响应对象
     * @param <T> data 类型
     */
    public static <T> Result<T> error(String code, String message) {
        return new Result<>(code, message, null);
    }
}
