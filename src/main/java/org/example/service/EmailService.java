package org.example.service;

import org.example.entity.VehicleRecord;

/**
 * 邮件通知服务抽象。
 *
 * <p>用于在车辆入场成功后（用户填写邮箱时）发送通知邮件，并可附带二维码附件。</p>
 */
public interface EmailService {
    /**
     * 发送车辆入场通知邮件。
     *
     * @param toEmail     收件人邮箱
     * @param record      入场记录（用于邮件正文展示）
     * @param qrCodePath  二维码图片文件路径（可为空；不为空时会尝试作为附件发送）
     */
    void sendNotification(String toEmail, VehicleRecord record, String qrCodePath);
}
