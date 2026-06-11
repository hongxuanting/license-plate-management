package org.example.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.example.entity.VehicleRecord;
import org.example.exception.BusinessException;
import org.example.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.internet.MimeMessage;
import java.io.File;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
/**
 * 邮件通知服务实现（基于 Spring Boot Mail）。
 *
 * <p>第三方/框架说明：
 * <ul>
 *   <li>Spring Mail：{@link JavaMailSender} 发送邮件；{@link MimeMessageHelper} 构建富文本/附件邮件。</li>
 *   <li>JavaMail：{@link MimeMessage} 为底层邮件协议对象。</li>
 * </ul>
 *
 * <p>配置依赖：spring.mail.*（见 application.yml）。</p>
 */
public class EmailServiceImpl implements EmailService {

    @Autowired
    /**
     * Spring Boot 注入的邮件发送器（底层封装 JavaMail）。
     */
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    /**
     * 发件人邮箱（配置项：spring.mail.username）。
     */
    private String fromEmail;

    @Override
    /**
     * 发送车辆入场通知邮件，包含 HTML 正文，并在二维码文件存在时附加附件。
     *
     * @param toEmail     收件人邮箱
     * @param record      入场记录（用于拼装邮件正文）
     * @param qrCodePath  二维码图片路径（可为空；存在则作为附件）
     */
    public void sendNotification(String toEmail, VehicleRecord record, String qrCodePath) {
        log.info("开始发送邮件通知，收件人: {}, 车牌号: {}", toEmail, record.getPlateNumber());
        try {
            // 1) 构造 MIME 邮件对象，第二个参数 true 表示 multipart（支持附件）。
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("车辆入场通知 - " + record.getPlateNumber());
            
            // 2) 构造 HTML 正文。
            String content = buildEmailContent(record);
            helper.setText(content, true);
            
            if (qrCodePath != null && !qrCodePath.isEmpty()) {
                File qrCodeFile = new File(qrCodePath);
                if (qrCodeFile.exists()) {
                    // 3) 附件：从文件系统读取二维码图片并作为附件添加。
                    FileSystemResource resource = new FileSystemResource(qrCodeFile);
                    helper.addAttachment("入场二维码.png", resource);
                }
            }
            
            // 4) 发送邮件：由 Spring Mail 负责与 SMTP 服务器交互。
            mailSender.send(message);
            log.info("邮件通知发送成功");
        } catch (Exception e) {
            log.error("发送邮件通知失败", e);
            throw new BusinessException("发送邮件失败: " + e.getMessage());
        }
    }

    /**
     * 生成邮件 HTML 正文。
     *
     * @param record 入场记录
     * @return HTML 字符串（会作为邮件正文发送）
     */
    private String buildEmailContent(VehicleRecord record) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family: Arial, sans-serif;'>");
        sb.append("<h2 style='color: #2c3e50;'>车辆入场通知</h2>");
        sb.append("<p>尊敬的车主，您好！</p>");
        sb.append("<p>您的车辆已成功入场，详细信息如下：</p>");
        sb.append("<table style='border-collapse: collapse; margin: 20px 0;'>");
        sb.append("<tr style='background-color: #f8f9fa;'><td style='border: 1px solid #dee2e6; padding: 8px 12px;'><strong>车牌号</strong></td><td style='border: 1px solid #dee2e6; padding: 8px 12px;'>").append(record.getPlateNumber()).append("</td></tr>");
        sb.append("<tr><td style='border: 1px solid #dee2e6; padding: 8px 12px;'><strong>入场时间</strong></td><td style='border: 1px solid #dee2e6; padding: 8px 12px;'>").append(record.getEntryTime().format(formatter)).append("</td></tr>");
        sb.append("<tr style='background-color: #f8f9fa;'><td style='border: 1px solid #dee2e6; padding: 8px 12px;'><strong>记录ID</strong></td><td style='border: 1px solid #dee2e6; padding: 8px 12px;'>").append(record.getId()).append("</td></tr>");
        sb.append("</table>");
        sb.append("<p>附件中包含入场二维码，请妥善保管。</p>");
        sb.append("<p style='color: #6c757d;'>此邮件由车辆管理助手自动发送，请勿回复。</p>");
        sb.append("</body></html>");
        return sb.toString();
    }
}
