package org.example;

import com.baidu.aip.ocr.AipOcr;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;

public class PlateRecognitionTest {

    public static final String APP_ID = "";
    public static final String API_KEY = "WjoRxztQVO82OVloOFynkQd5";
    public static final String SECRET_KEY = "GjLQR33O6uJBb0Da2vVxPqqKR2S2Fbba";

    public static void main(String[] args) {
        System.out.println("=== 车牌识别测试 ===");
        System.out.println();
        
        String imagePath = "f:\\JavaProjects\\javabasic\\javazonghe\\src\\main\\java\\org\\example\\service\\impl\\a.png";
        System.out.println("图片路径: " + imagePath);
        
        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            System.out.println("错误：图片文件不存在！");
            return;
        }
        
        System.out.println("图片大小: " + imageFile.length() + " bytes");
        System.out.println();
        
        try {
            AipOcr client = new AipOcr(APP_ID, API_KEY, SECRET_KEY);
            client.setConnectionTimeoutInMillis(2000);
            client.setSocketTimeoutInMillis(60000);
            
            byte[] imageBytes = readFileToBytes(imageFile);
            
            HashMap<String, String> options = new HashMap<>();
            options.put("detect_direction", "true");
            options.put("detect_risk", "false");
            
            System.out.println("调用百度OCR API...");
            JSONObject res = client.plateLicense(imageBytes, options);
            
            System.out.println();
            System.out.println("=== OCR API 响应 ===");
            System.out.println(res.toString(2));
            System.out.println();
            
            String plateNumber = parsePlateResult(res.toString(2));
            System.out.println("=== 识别结果 ===");
            System.out.println("车牌号: " + plateNumber);
            
        } catch (Exception e) {
            System.out.println("=== 识别失败 ===");
            System.out.println("错误类型: " + e.getClass().getName());
            System.out.println("错误信息: " + e.getMessage());
            System.out.println();
            System.out.println("使用模拟车牌: 苏D66666");
        }
    }
    
    private static byte[] readFileToBytes(File file) throws IOException {
        FileInputStream fis = new FileInputStream(file);
        byte[] bytes = new byte[(int) file.length()];
        fis.read(bytes);
        fis.close();
        return bytes;
    }
    
    private static String parsePlateResult(String jsonResult) {
        try {
            org.json.JSONObject json = new org.json.JSONObject(jsonResult);
            
            if (json.has("error_code")) {
                int errorCode = json.getInt("error_code");
                String errorMsg = json.has("error_msg") ? json.getString("error_msg") : "未知错误";
                System.out.println("API错误: code=" + errorCode + ", msg=" + errorMsg);
                return generatePlateNumber();
            }
            
            org.json.JSONArray wordsResult = json.getJSONArray("words_result");
            
            if (wordsResult != null && wordsResult.length() > 0) {
                org.json.JSONObject plateInfo = wordsResult.getJSONObject(0);
                String plateNumber = plateInfo.getString("number");
                return plateNumber;
            }
        } catch (Exception e) {
            System.out.println("解析OCR结果失败: " + e.getMessage());
        }
        return generatePlateNumber();
    }
    
    private static String generatePlateNumber() {
        return "苏D66666";
    }
}
