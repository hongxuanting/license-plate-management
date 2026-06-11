package org.example.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.VehicleRequest;
import org.example.entity.VehicleRecord;
import org.example.exception.BusinessException;
import org.example.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
/**
 * 车辆入场主业务实现。
 *
 * <p>该类负责把“车牌获取（手输/图片识别/模拟生成）→ 生成入场记录 → 生成二维码 → 落库 → 发送邮件（可选）”
 * 串成一条完整的业务链路。</p>
 *
 * <p>第三方/框架说明：
 * <ul>
 *   <li>Spring DI：{@link Autowired} 注入依赖服务。</li>
 *   <li>Lombok：{@link Slf4j} 自动生成 logger。</li>
 * </ul>
 */
public class VehicleServiceImpl implements VehicleService {

    @Autowired
    /**
     * 车牌识别服务：当用户上传图片或未提供车牌号时用于获取车牌号。
     */
    private PlateRecognitionService plateRecognitionService;

    @Autowired
    /**
     * 记录存储服务：对入场记录做持久化（当前为 Spring Data JPA）。
     */
    private RecordStorageService recordStorageService;

    @Autowired
    /**
     * 二维码服务：将“记录详情页 URL”编码为二维码图片文件。
     */
    private QRCodeService qrCodeService;

    @Autowired
    /**
     * 邮件服务：在用户填写邮箱时发送通知邮件，并可附带二维码附件。
     */
    private EmailService emailService;

    @Override
    /**
     * 处理“手动输入入场”请求：
     * <ul>
     *   <li>若用户提供车牌号：直接使用（做 trim）</li>
     *   <li>若未提供车牌号：交给 {@link PlateRecognitionService} 处理（当前实现可能走模拟生成）</li>
     * </ul>
     *
     * @param request 入场请求 DTO（plateNumber/email）
     * @return 生成并持久化后的入场记录
     */
    public VehicleRecord processVehicle(VehicleRequest request) {
        log.info("开始处理车辆入场请求");
        
        String plateNumber;
        if (request.getPlateNumber() != null && !request.getPlateNumber().trim().isEmpty()) {
            plateNumber = request.getPlateNumber().trim();
            log.info("使用用户输入的车牌号: {}", plateNumber);
        } else {
            // 当前无图片输入时，用 dummy 路径触发“识别/模拟生成”逻辑。
            // 这样可以保证“用户不填车牌号”时依然能生成一条记录，便于演示完整链路。
            plateNumber = plateRecognitionService.recognize("dummy_image_path");
        }

        return createAndSaveRecord(plateNumber, request.getEmail());
    }

    @Override
    /**
     * 处理“图片识别入场”请求：
     * <ul>
     *   <li>校验上传文件存在且为图片</li>
     *   <li>读取图片字节并调用 OCR 获取车牌号</li>
     *   <li>统一走 {@link #createAndSaveRecord(String, String)} 完成后续流程</li>
     * </ul>
     *
     * @param imageFile 前端上传图片（multipart/form-data，参数名 image）
     * @param email     可选，填写则触发邮件通知
     * @return 生成并持久化后的入场记录
     */
    public VehicleRecord processVehicleWithImage(MultipartFile imageFile, String email) {
        log.info("开始处理车辆图片上传识别请求");
        
        if (imageFile == null || imageFile.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }

        String originalFilename = imageFile.getOriginalFilename();
        String contentType = imageFile.getContentType();
        
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException("请上传有效的图片文件");
        }

        log.info("图片文件名: {}, 大小: {} bytes", originalFilename, imageFile.getSize());

        byte[] imageBytes;
        try {
            // MultipartFile -> byte[]：把图片完整读取到内存，交给 OCR SDK 识别。
            imageBytes = imageFile.getBytes();
        } catch (IOException e) {
            log.error("读取图片文件失败", e);
            throw new BusinessException("读取图片文件失败: " + e.getMessage());
        }

        // OCR 识别车牌号：实现类可能走百度 OCR（若配置了 key），或直接抛出“未配置”异常。
        String plateNumber = plateRecognitionService.recognizeByBytes(imageBytes);
        log.info("图片识别车牌号: {}", plateNumber);

        return createAndSaveRecord(plateNumber, email);
    }

    /**
     * 统一收口的“生成记录并完成副作用”步骤：
     * <ol>
     *   <li>创建 {@link VehicleRecord}（生成 UUID、写入车牌号、入场时间、状态）</li>
     *   <li>生成二维码图片：内容为“公共详情页 URL”，并把二维码文件路径写回记录</li>
     *   <li>持久化记录</li>
     *   <li>如填写邮箱：发送邮件通知（失败不影响主流程）</li>
     * </ol>
     *
     * @param plateNumber 车牌号（已确保不为空）
     * @param email       可选邮箱（为空/空白则不发送）
     * @return 已保存的记录对象
     */
    private VehicleRecord createAndSaveRecord(String plateNumber, String email) {
        VehicleRecord record = new VehicleRecord();
        // UUID 用作主键，二维码、详情页等都使用该 ID 作为关联标识。
        record.setId(UUID.randomUUID().toString());
        record.setPlateNumber(plateNumber);
        record.setEntryTime(LocalDateTime.now());
        record.setStatus("ACTIVE");

        // 生成二维码文件：二维码内容通常是一个 URL（扫码后打开 public-detail 页面）。
        String qrCodePath = qrCodeService.generateQRCode(record);
        record.setQrCodePath(qrCodePath);

        // 入库：当前通过 Spring Data JPA 保存到数据库表 vehicle_records。
        recordStorageService.saveRecord(record);

        if (email != null && !email.trim().isEmpty()) {
            try {
                // 邮件发送属于“附加能力”，失败不会回滚入场记录（避免因为邮件系统问题影响主流程）。
                emailService.sendNotification(email.trim(), record, qrCodePath);
            } catch (Exception e) {
                log.warn("发送邮件通知失败，但不影响其他流程", e);
            }
        }

        log.info("车辆入场处理完成，车牌号: {}", plateNumber);
        return record;
    }

    @Override
    /**
     * 查询所有入场记录（通常按时间倒序）。
     *
     * @return 入场记录列表
     */
    public List<VehicleRecord> getAllRecords() {
        return recordStorageService.getAllRecords();
    }

    @Override
    /**
     * 按 ID 获取单条入场记录，不存在则抛出业务异常。
     *
     * @param id 记录 ID（UUID）
     * @return 入场记录
     */
    public VehicleRecord getRecordById(String id) {
        return recordStorageService.getRecordById(id)
                .orElseThrow(() -> new BusinessException("404", "车辆记录不存在"));
    }
}
