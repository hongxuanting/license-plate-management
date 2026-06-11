package org.example.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.VehicleRecord;
import org.example.exception.BusinessException;
import org.example.service.QRCodeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
/**
 * 二维码服务实现（基于 ZXing）。
 *
 * <p>第三方库说明：
 * <ul>
 *   <li>ZXing：{@link QRCodeWriter} 生成二维码矩阵（{@link BitMatrix}）。</li>
 *   <li>ZXing J2SE：{@link MatrixToImageWriter} 将矩阵写入 PNG 文件。</li>
 * </ul>
 *
 * <p>输出：二维码图片文件保存到 {@code app.qrcode.output-dir} 目录，返回文件路径。</p>
 */
public class QRCodeServiceImpl implements QRCodeService {

    @Value("${app.qrcode.output-dir:qrcodes}")
    /**
     * 二维码文件输出目录（配置项：app.qrcode.output-dir）。
     * <p>可以是相对路径或绝对路径；相对路径以应用工作目录为基准。</p>
     */
    private String qrCodeOutputDir;

    @Value("${app.public-base-url:http://127.0.0.1:8081}")
    /**
     * 对外可访问的 Base URL（配置项：app.public-base-url）。
     * <p>用于拼装二维码内容的完整 URL（例如：http://host:port/api/vehicle/public-detail/{id}）。</p>
     */
    private String publicBaseUrl;

    private static final int WIDTH = 300;
    private static final int HEIGHT = 300;
    private static final String FORMAT = "PNG";

    @PostConstruct
    /**
     * Spring 容器初始化完成后回调：确保二维码输出目录存在。
     */
    public void init() {
        File dir = new File(qrCodeOutputDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    @Override
    /**
     * 生成二维码图片文件并返回保存路径。
     *
     * @param record 入场记录（需要 id，用于生成文件名与详情页 URL）
     * @return 二维码图片文件路径
     */
    public String generateQRCode(VehicleRecord record) {
        log.info("开始生成二维码，车牌号: {}", record.getPlateNumber());
        try {
            // 1) 构造二维码内容：当前为记录公共详情页 URL。
            String content = buildQRCodeContent(record);
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            
            // 2) 将内容编码为二维码矩阵。
            BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, WIDTH, HEIGHT, hints);
            
            // 3) 生成输出文件路径（文件名与 record.id 绑定，确保唯一且可追溯）。
            String fileName = "qrcode_" + record.getId() + ".png";
            String filePath = qrCodeOutputDir + File.separator + fileName;
            Path path = new File(filePath).toPath();
            
            // 4) 写入 PNG 文件。
            MatrixToImageWriter.writeToPath(bitMatrix, FORMAT, path);
            
            log.info("二维码生成成功，路径: {}", filePath);
            return filePath;
        } catch (Exception e) {
            log.error("生成二维码失败", e);
            throw new BusinessException("生成二维码失败: " + e.getMessage());
        }
    }

    /**
     * 构造二维码内容。
     *
     * <p>目前直接返回 {@link #buildRecordUrl(VehicleRecord)}，保留该方法用于未来扩展：
     * 比如二维码内容改为 JSON、加签参数、或改为短链等。</p>
     *
     * @param record 入场记录
     * @return 写入二维码的内容字符串
     */
    private String buildQRCodeContent(VehicleRecord record) {
        return buildRecordUrl(record);
    }

    @Override
    /**
     * 构造记录公共详情页 URL（用于二维码内容）。
     *
     * @param record 入场记录（需要 id）
     * @return 可公开访问的 URL
     */
    public String buildRecordUrl(VehicleRecord record) {
        String baseUrl = publicBaseUrl == null ? "http://127.0.0.1:8081" : publicBaseUrl.trim();
        // 处理配置末尾的 "/"，避免拼接后出现双斜杠。
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/api/vehicle/public-detail/" + record.getId();
    }
}
