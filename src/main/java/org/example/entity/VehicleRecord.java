package org.example.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "vehicle_records")
/**
 * 入场记录实体（JPA Entity）。
 *
 * <p>第三方/框架说明：
 * <ul>
 *   <li>JPA：{@link Entity}/{@link Table}/{@link Id}/{@link Column} 用于 ORM 映射。</li>
 *   <li>Lombok：{@link Data}/{@link NoArgsConstructor}/{@link AllArgsConstructor} 生成 getter/setter/构造器等。</li>
 * </ul>
 *
 * <p>数据语义：
 * <ul>
 *   <li>一条记录代表一次“车辆入场”事件</li>
 *   <li>二维码内容指向公共详情页（/api/vehicle/public-detail/{id}）</li>
 * </ul>
 */
public class VehicleRecord {
    @Id
    @Column(length = 36)
    /**
     * 主键 ID（UUID 字符串）。
     * <p>用于唯一标识一次入场记录，也用于二维码文件名、详情页 URL 路由等关联。</p>
     */
    private String id;

    @Column(name = "plate_number", nullable = false, length = 20)
    /**
     * 车牌号（识别或手动输入的结果）。
     */
    private String plateNumber;

    @Column(name = "entry_time", nullable = false)
    /**
     * 入场时间（服务器生成）。
     */
    private LocalDateTime entryTime;

    @Column(name = "qr_code_path", length = 500)
    /**
     * 二维码图片在服务器文件系统中的保存路径。
     * <p>前端会基于该路径拼装二维码图片访问 URL（具体规则见前端 app.js 的 buildQRCodeUrl）。</p>
     */
    private String qrCodePath;

    @Column(nullable = false, length = 20)
    /**
     * 记录状态（示例值：ACTIVE）。
     * <p>用于区分记录是否有效；未来可扩展为 EXITED、CANCELLED 等。</p>
     */
    private String status;
}
