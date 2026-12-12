package top.yms.ocr.client;

import java.io.Serializable;
import java.util.List;

/**
 * 单行识别结果（客户端侧，与服务端字段一致）
 */
public class OcrLine implements Serializable {

    private String text;
    private float score;
    private List<List<Integer>> box;

    public OcrLine() {
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public float getScore() {
        return score;
    }

    public void setScore(float score) {
        this.score = score;
    }

    public List<List<Integer>> getBox() {
        return box;
    }

    public void setBox(List<List<Integer>> box) {
        this.box = box;
    }
}
