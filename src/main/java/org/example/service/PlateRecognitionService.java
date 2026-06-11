package org.example.service;

/**
 * 车牌识别服务抽象。
 *
 * <p>实现类可以是第三方 OCR（如百度 AipOcr），也可以是本地算法或模拟生成。</p>
 */
public interface PlateRecognitionService {
    /**
     * 基于图片路径识别车牌号（通常用于服务端本地图片或调试场景）。
     *
     * @param imagePath 服务端可访问的图片路径
     * @return 识别出的车牌号字符串（实现可选择在失败时返回模拟车牌，或抛出业务异常）
     */
    String recognize(String imagePath);

    /**
     * 基于图片字节识别车牌号（前端上传图片时的主要入口）。
     *
     * @param imageBytes 图片二进制数据（完整文件内容）
     * @return 识别出的车牌号字符串
     */
    String recognizeByBytes(byte[] imageBytes);
}
