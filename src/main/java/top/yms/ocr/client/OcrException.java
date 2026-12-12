package top.yms.ocr.client;

/**
 * OCR 客户端异常：网络错误、服务端返回错误、解析失败等
 */
public class OcrException extends RuntimeException {

    public OcrException(String message) {
        super(message);
    }

    public OcrException(String message, Throwable cause) {
        super(message, cause);
    }
}
