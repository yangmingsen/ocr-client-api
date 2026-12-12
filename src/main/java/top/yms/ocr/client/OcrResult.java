package top.yms.ocr.client;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * OCR 识别结果（客户端侧）
 */
public class OcrResult implements Serializable {

    /** 全部文本，按行以 \n 拼接 */
    private String text;

    /** 逐行识别结果 */
    private List<OcrLine> lines = Collections.emptyList();

    /** 服务端识别耗时（毫秒） */
    private long elapsedMs;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public List<OcrLine> getLines() {
        return lines;
    }

    public void setLines(List<OcrLine> lines) {
        this.lines = lines == null ? Collections.<OcrLine>emptyList() : lines;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    @Override
    public String toString() {
        return "OcrResult{text=" + text + ", lines=" + lines.size() + ", elapsedMs=" + elapsedMs + '}';
    }
}
