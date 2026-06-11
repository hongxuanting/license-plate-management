package org.example.service;

import org.example.entity.VehicleRecord;

/**
 * 二维码服务抽象。
 *
 * <p>核心用途：把“入场记录详情页 URL”编码为二维码图片文件，并返回二维码文件路径。</p>
 */
public interface QRCodeService {
    /**
     * 为指定入场记录生成二维码图片文件。
     *
     * <p>二维码内容通常是一个 URL（例如：/api/vehicle/public-detail/{id}），扫码后可打开记录详情页。</p>
     *
     * @param record 入场记录（至少需要 id/plateNumber 等信息）
     * @return 二维码图片文件在服务器上的保存路径（例如：qrcodes/qrcode_{id}.png）
     */
    String generateQRCode(VehicleRecord record);

    /**
     * 构造记录详情页 URL（用于写入二维码内容）。
     *
     * @param record 入场记录（需要 id）
     * @return 可公开访问的详情页 URL
     */
    String buildRecordUrl(VehicleRecord record);
}
