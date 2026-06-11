package org.example.repository;

import org.example.entity.VehicleRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
/**
 * 入场记录 JPA 仓库（Spring Data JPA）。
 *
 * <p>Spring Data JPA 支持“方法名派生查询”：通过方法名约定自动生成 SQL/JPQL。</p>
 *
 * <p>继承 {@link JpaRepository} 后自动具备：
 * <ul>
 *   <li>save/findById/findAll/delete 等基础 CRUD</li>
 *   <li>分页/排序能力（可扩展）</li>
 * </ul>
 */
public interface VehicleRecordRepository extends JpaRepository<VehicleRecord, String> {
    /**
     * 按车牌号精确查询记录列表。
     *
     * @param plateNumber 车牌号
     * @return 匹配的记录列表
     */
    List<VehicleRecord> findByPlateNumber(String plateNumber);

    /**
     * 按入场时间范围查询记录列表。
     *
     * @param start 起始时间（包含）
     * @param end   结束时间（包含）
     * @return 时间范围内的记录列表
     */
    List<VehicleRecord> findByEntryTimeBetween(LocalDateTime start, LocalDateTime end);

    /**
     * 查询所有记录并按入场时间倒序排列。
     *
     * @return 倒序记录列表
     */
    List<VehicleRecord> findAllByOrderByEntryTimeDesc();
}
