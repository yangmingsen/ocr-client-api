package top.yms.ocr.client;

import java.io.InputStream;

/**
 * OCR 客户端接口：传入图片，返回识别文本。
 *
 * <p>典型用法（在 Spring 应用中声明一个 Bean 后即可注入）：</p>
 * <pre>
 * &#64;Bean
 * public OcrClient ocrClient() {
 *     return OcrClientFactory.create("http://127.0.0.1:8010");
 * }
 * </pre>
 */
public interface OcrClient {

    /**
     * 识别图片，返回结构化结果（全文 + 逐行 + 置信度）
     */
    OcrResult recognize(byte[] imageBytes);

    /**
     * 识别图片，只返回纯文本
     */
    String recognizeText(byte[] imageBytes);

    /**
     * 识别本地图片文件
     */
    OcrResult recognize(java.io.File imageFile);

    /**
     * 识别输入流中的图片
     */
    OcrResult recognize(InputStream imageStream);

    /**
     * 检查 ocr-server 是否可用
     */
    boolean isAvailable();
}
