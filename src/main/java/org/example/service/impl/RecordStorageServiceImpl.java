package org.example.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.example.entity.VehicleRecord;
import org.example.exception.BusinessException;
import org.example.repository.VehicleRecordRepository;
import org.example.service.RecordStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
/**
 * 入场记录存储实现（Spring Data JPA）。
 *
 * <p>第三方/框架说明：
 * <ul>
 *   <li>Spring Data JPA：{@link VehicleRecordRepository} 提供 CRUD 与派生查询方法。</li>
 *   <li>Lombok：{@link Slf4j} 自动生成 logger。</li>
 * </ul>
 */
public class RecordStorageServiceImpl implements RecordStorageService {

    @Autowired
    /**
     * JPA 仓库：对 {@link VehicleRecord} 表（vehicle_records）做读写。
     */
    private VehicleRecordRepository recordRepository;

    @Override
    /**
     * 保存入场记录到数据库。
     *
     * @param record 入场记录实体
     */
    public void saveRecord(VehicleRecord record) {
        log.info("开始保存车辆记录: {}", record.getPlateNumber());
        try {
            recordRepository.save(record);
            log.info("车辆记录保存成功，记录ID: {}", record.getId());
        } catch (Exception e) {
            log.error("保存车辆记录失败", e);
            throw new BusinessException("保存记录失败: " + e.getMessage());
        }
    }

    @Override
    /**
     * 获取所有记录并按入场时间倒序排列。
     *
     * @return 入场记录列表
     */
    public List<VehicleRecord> getAllRecords() {
        try {
            return recordRepository.findAllByOrderByEntryTimeDesc();
        } catch (Exception e) {
            log.error("读取车辆记录失败", e);
            throw new BusinessException("读取记录失败: " + e.getMessage());
        }
    }

    @Override
    /**
     * 按 ID 获取单条记录。
     *
     * @param id 记录 ID（UUID）
     * @return Optional 包装的记录
     */
    public Optional<VehicleRecord> getRecordById(String id) {
        try {
            return recordRepository.findById(id);
        } catch (Exception e) {
            log.error("读取车辆记录失败，记录ID: {}", id, e);
            throw new BusinessException("读取记录失败: " + e.getMessage());
        }
    }
}
