package org.example.service;

import org.example.dto.VehicleRequest;
import org.example.entity.VehicleRecord;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 车辆入场主业务服务抽象。
 *
 * <p>该接口定义了前端所需的核心能力：入场登记（含图片 OCR）、记录查询、记录详情。</p>
 */
public interface VehicleService {
    /**
     * 手动/自动车牌入场登记。
     *
     * @param request 入场请求 DTO
     * @return 入场记录
     */
    VehicleRecord processVehicle(VehicleRequest request);

    /**
     * 图片 OCR 入场登记。
     *
     * @param imageFile 车辆图片文件
     * @param email     可选邮箱
     * @return 入场记录
     */
    VehicleRecord processVehicleWithImage(MultipartFile imageFile, String email);

    /**
     * 获取所有入场记录。
     *
     * @return 记录列表
     */
    List<VehicleRecord> getAllRecords();

    /**
     * 获取单条入场记录。
     *
     * @param id 记录 ID
     * @return 入场记录
     */
    VehicleRecord getRecordById(String id);
}
