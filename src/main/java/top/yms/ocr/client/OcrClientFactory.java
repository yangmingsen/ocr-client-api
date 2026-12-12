package top.yms.ocr.client;

/**
 * OCR 客户端工厂
 */
public final class OcrClientFactory {

    private OcrClientFactory() {
    }

    /** 使用默认超时（连接 5s，读取 60s） */
    public static OcrClient create(String serverBaseUrl) {
        return new HttpOcrClient(serverBaseUrl, 5000, 60000);
    }

    /** 自定义超时 */
    public static OcrClient create(String serverBaseUrl, int connectTimeoutMs, int readTimeoutMs) {
        return new HttpOcrClient(serverBaseUrl, connectTimeoutMs, readTimeoutMs);
    }
}
