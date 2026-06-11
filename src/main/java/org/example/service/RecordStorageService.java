package org.example.service;

import org.example.entity.VehicleRecord;

import java.util.List;
import java.util.Optional;

/**
 * 入场记录存储服务抽象。
 *
 * <p>该抽象用于隔离“业务流程”和“存储方式”（JPA/文件/内存等）。</p>
 */
public interface RecordStorageService {
    /**
     * 保存入场记录。
     *
     * @param record 入场记录实体
     */
    void saveRecord(VehicleRecord record);

    /**
     * 获取所有入场记录（通常按时间倒序）。
     *
     * @return 入场记录列表
     */
    List<VehicleRecord> getAllRecords();

    /**
     * 按 ID 获取单条入场记录。
     *
     * @param id 记录 ID
     * @return Optional 包装的记录（不存在则为 empty）
     */
    Optional<VehicleRecord> getRecordById(String id);
}
