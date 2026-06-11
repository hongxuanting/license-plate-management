package org.example.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.Result;
import org.example.dto.VehicleRequest;
import org.example.entity.VehicleRecord;
import org.example.service.PlateRecognitionService;
import org.example.service.VehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/vehicle")
/**
 * 车辆入场相关的 HTTP API 控制器（Spring MVC）。
 *
 * <p>第三方/框架说明：
 * <ul>
 *   <li>Spring Web MVC：{@link RestController}、{@link RequestMapping}、参数绑定、文件上传等。</li>
 *   <li>Spring Multipart：{@link MultipartFile} 用于接收前端上传的图片二进制数据。</li>
 *   <li>Lombok：{@link Slf4j} 自动生成 logger 字段。</li>
 * </ul>
 *
 * <p>接口职责：
 * <ul>
 *   <li>接收前端请求参数并做最薄的一层转发/拼装</li>
 *   <li>调用业务层 {@link VehicleService} 完成入场、识别、落库、生成二维码、邮件通知等流程</li>
 *   <li>用统一响应结构 {@link Result} 返回给前端</li>
 * </ul>
 */
public class VehicleController {

    @Autowired
    /**
     * 车辆入场主业务服务。
     *
     * <p>核心能力：入场登记（含图片 OCR）、记录查询、记录详情等。</p>
     */
    private VehicleService vehicleService;

    @Autowired
    /**
     * 车牌识别服务。
     *
     * <p>主要用于调试接口 {@code /recognize/local}，以及由 {@link VehicleService} 在图片入场流程中调用。</p>
     */
    private PlateRecognitionService plateRecognitionService;

    @PostMapping("/entry")
    /**
     * 手动（或留空自动生成）车牌号的入场登记接口。
     *
     * @param request 入场请求体，包含：
     *                <ul>
     *                  <li>plateNumber：车牌号，可为空（为空时由业务层处理为识别/模拟生成）</li>
     *                  <li>email：可选，填写则会在入场成功后触发邮件通知</li>
     *                </ul>
     * @return 统一响应对象，data 为本次入场生成的 {@link VehicleRecord}
     */
    public Result<VehicleRecord> vehicleEntry(@RequestBody VehicleRequest request) {
        log.info("收到车辆入场请求");
        VehicleRecord record = vehicleService.processVehicle(request);
        return Result.success("车辆入场成功", record);
    }

    @PostMapping("/entry/image")
    /**
     * 图片入场：上传车辆图片，后端 OCR 识别车牌并完成入场登记。
     *
     * @param imageFile 车辆图片文件（multipart/form-data 参数名为 image）
     * @param email     可选，填写则会在入场成功后触发邮件通知
     * @return 统一响应对象，data 为本次入场生成的 {@link VehicleRecord}
     */
    public Result<VehicleRecord> vehicleEntryWithImage(
            @RequestParam("image") MultipartFile imageFile,
            @RequestParam(value = "email", required = false) String email) {
        log.info("收到车辆图片上传入场请求");
        VehicleRecord record = vehicleService.processVehicleWithImage(imageFile, email);
        return Result.success("图片识别成功，车辆入场成功", record);
    }

    @GetMapping("/records")
    /**
     * 获取所有入场记录（按入场时间倒序）。
     *
     * @return 统一响应对象，data 为入场记录列表
     */
    public Result<List<VehicleRecord>> getAllRecords() {
        log.info("获取所有车辆记录");
        List<VehicleRecord> records = vehicleService.getAllRecords();
        return Result.success(records);
    }

    @GetMapping("/recognize/local")
    /**
     * 调试接口：从服务器本地路径读取图片并尝试识别车牌。
     *
     * <p>注意：该接口依赖后端机器上存在该图片路径，通常仅用于开发/联调。</p>
     *
     * @param imagePath 服务器本地文件路径
     * @return 统一响应对象，data 为识别结果车牌号
     */
    public Result<String> recognizeLocalImage(@RequestParam("path") String imagePath) {
        log.info("识别本地图片: {}", imagePath);
        String plateNumber = plateRecognitionService.recognize(imagePath);
        return Result.success("识别成功", plateNumber);
    }

    @GetMapping(value = "/detail/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    /**
     * 获取单条记录详情（JSON）。
     *
     * @param id 记录 ID（UUID 字符串）
     * @return 统一响应对象，data 为 {@link VehicleRecord}
     */
    public Result<VehicleRecord> getRecordDetail(@PathVariable String id) {
        log.info("获取车辆记录详情: {}", id);
        return Result.success(vehicleService.getRecordById(id));
    }

    @GetMapping(value = "/public-detail/{id}", produces = MediaType.TEXT_HTML_VALUE)
    /**
     * 获取单条记录详情（HTML）。
     *
     * <p>该接口的 URL 会被写入二维码中：扫码后直接打开一个不依赖前端工程的详情页。</p>
     *
     * @param id 记录 ID（UUID 字符串）
     * @return HTML 字符串（浏览器可直接渲染）
     */
    public String getPublicRecordDetail(@PathVariable String id) {
        VehicleRecord record = vehicleService.getRecordById(id);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String entryTime = record.getEntryTime() == null ? "-" : record.getEntryTime().format(formatter);
        // 这里直接拼装 HTML 字符串而不是返回模板文件：
        // 1) 二维码只需要一个可访问的 URL；
        // 2) 该页面尽量自包含，避免依赖前端静态资源部署情况。
        return "<!DOCTYPE html>"
                + "<html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>车辆入场记录</title>"
                + "<style>body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;margin:0;background:#f4f7fb;color:#172033;}"
                + ".wrap{max-width:560px;margin:0 auto;padding:28px 18px;}.card{background:#fff;border:1px solid #e5eaf2;border-radius:10px;padding:22px;box-shadow:0 10px 30px rgba(15,23,42,.08);}"
                + "h1{font-size:24px;margin:0 0 18px}.row{display:flex;justify-content:space-between;border-bottom:1px solid #eef2f7;padding:12px 0;gap:20px}.label{color:#64748b}.value{font-weight:700;text-align:right}.status{color:#047857}</style>"
                + "</head><body><main class=\"wrap\"><section class=\"card\">"
                + "<h1>车辆入场记录</h1>"
                + row("车牌号", record.getPlateNumber())
                + row("入场时间", entryTime)
                + row("记录ID", record.getId())
                + rowRaw("状态", "<span class=\"status\">" + escapeHtml(record.getStatus()) + "</span>")
                + "</section></main></body></html>";
    }

    /**
     * 生成一行“标签-值”展示行，value 会做 HTML 转义，避免注入。
     *
     * @param label 左侧标签
     * @param value 右侧值（原始文本）
     * @return 单行 HTML 字符串
     */
    private String row(String label, String value) {
        return rowRaw(label, escapeHtml(value));
    }

    /**
     * 生成一行“标签-值”展示行，value 为已处理好的 HTML（可以包含标签）。
     *
     * @param label 左侧标签
     * @param value 右侧值（允许包含 HTML 标签）
     * @return 单行 HTML 字符串
     */
    private String rowRaw(String label, String value) {
        return "<div class=\"row\"><div class=\"label\">" + escapeHtml(label) + "</div><div class=\"value\">" + value + "</div></div>";
    }

    /**
     * 极简 HTML 转义，避免将用户/数据库内容作为 HTML 注入页面。
     *
     * @param value 原始字符串
     * @return 转义后的安全字符串（null 返回空串）
     */
    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
