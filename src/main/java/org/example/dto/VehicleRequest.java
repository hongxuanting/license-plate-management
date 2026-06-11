package org.example.dto;

import lombok.Data;

@Data
/**
 * 入场登记请求 DTO（前端 POST /api/vehicle/entry 的请求体）。
 *
 * <p>第三方库说明：Lombok {@link Data} 自动生成 getter/setter/toString 等。</p>
 */
public class VehicleRequest {
    /**
     * 车牌号。
     * <p>可为空：为空时业务层会触发“识别/模拟生成车牌号”。</p>
     */
    private String plateNumber;

    /**
     * 邮箱（可选）。
     * <p>填写后会在入场成功后发送通知邮件并附带二维码。</p>
     */
    private String email;
}
