package top.yms.ocr.client;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于 JDK HttpURLConnection 的 OCR 客户端实现，零第三方依赖。
 * 与 ocr-server 的 POST /api/ocr/recognize（multipart）对接。
 */
public class HttpOcrClient implements OcrClient {

    private final String baseUrl;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    public HttpOcrClient(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("baseUrl 不能为空");
        }
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.connectTimeoutMs = connectTimeoutMs > 0 ? connectTimeoutMs : 5000;
        this.readTimeoutMs = readTimeoutMs > 0 ? readTimeoutMs : 60000;
    }

    @Override
    public OcrResult recognize(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("图片字节不能为空");
        }
        String url = baseUrl + "/api/ocr/recognize";
        byte[] body = buildMultipart(imageBytes, "image", "image.png");
        String response = post(url, body, "multipart/form-data; boundary=" + BOUNDARY);
        return parseResponse(response);
    }

    @Override
    public String recognizeText(byte[] imageBytes) {
        OcrResult result = recognize(imageBytes);
        return result == null ? null : result.getText();
    }

    @Override
    public OcrResult recognize(File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            throw new IllegalArgumentException("图片文件不存在: " + imageFile);
        }
        try {
            return recognize(readAllBytes(imageFile));
        } catch (IOException e) {
            throw new OcrException("读取图片文件失败: " + imageFile, e);
        }
    }

    @Override
    public OcrResult recognize(InputStream imageStream) {
        if (imageStream == null) {
            throw new IllegalArgumentException("图片输入流不能为空");
        }
        try {
            return recognize(readAllBytes(imageStream));
        } catch (IOException e) {
            throw new OcrException("读取图片流失败", e);
        }
    }

    @Override
    public boolean isAvailable() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + "/api/ocr/health");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(connectTimeoutMs);
            conn.setReadTimeout(readTimeoutMs);
            conn.setRequestMethod("GET");
            return conn.getResponseCode() == 200;
        } catch (Exception e) {
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ======================== multipart 组装 ========================

    private static final String BOUNDARY = "----OcrClientBoundary7d1a2c3b";

    private static byte[] buildMultipart(byte[] fileBytes, String fieldName, String fileName) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            String head = "--" + BOUNDARY + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n";
            bos.write(head.getBytes(StandardCharsets.UTF_8));
            bos.write(fileBytes);
            bos.write(("\r\n--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return bos.toByteArray();
        } catch (IOException e) {
            throw new OcrException("组装 multipart 失败", e);
        }
    }

    // ======================== HTTP POST ========================

    private String post(String urlStr, byte[] body, String contentType) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(connectTimeoutMs);
            conn.setReadTimeout(readTimeoutMs);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", contentType);
            conn.setRequestProperty("Content-Length", String.valueOf(body.length));
            conn.setRequestProperty("Accept", "application/json");
            conn.getOutputStream().write(body);
            conn.getOutputStream().flush();

            int status = conn.getResponseCode();
            InputStream in = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
            String response = in == null ? "" : new String(readAllBytes(in), StandardCharsets.UTF_8);
            if (status < 200 || status >= 300) {
                throw new OcrException("OCR 服务返回 HTTP " + status + ": " + response);
            }
            return response;
        } catch (OcrException e) {
            throw e;
        } catch (Exception e) {
            throw new OcrException("调用 OCR 服务失败: " + urlStr, e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ======================== 响应解析 ========================

    private OcrResult parseResponse(String json) {
        Object root = JsonParser.parse(json);
        if (!(root instanceof Map)) {
            throw new OcrException("OCR 响应格式错误: " + json);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> obj = (Map<String, Object>) root;
        Object codeObj = obj.get("code");
        int code = codeObj instanceof Number ? ((Number) codeObj).intValue() : -1;
        if (code != 200) {
            String msg = String.valueOf(obj.get("msg"));
            throw new OcrException("OCR 识别失败 (code=" + code + "): " + msg);
        }
        Object dataObj = obj.get("data");
        if (!(dataObj instanceof Map)) {
            throw new OcrException("OCR 响应缺少 data: " + json);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) dataObj;

        OcrResult result = new OcrResult();
        result.setText(data.get("text") == null ? "" : String.valueOf(data.get("text")));
        Object elapsed = data.get("elapsedMs");
        result.setElapsedMs(elapsed instanceof Number ? ((Number) elapsed).longValue() : 0L);

        List<OcrLine> lines = new ArrayList<>();
        Object linesObj = data.get("lines");
        if (linesObj instanceof List) {
            for (Object item : (List<?>) linesObj) {
                if (item instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> lineMap = (Map<String, Object>) item;
                    OcrLine line = new OcrLine();
                    line.setText(lineMap.get("text") == null ? "" : String.valueOf(lineMap.get("text")));
                    Object score = lineMap.get("score");
                    line.setScore(score instanceof Number ? ((Number) score).floatValue() : 0f);
                    line.setBox(parseBox(lineMap.get("box")));
                    lines.add(line);
                }
            }
        }
        result.setLines(lines);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static List<List<Integer>> parseBox(Object boxObj) {
        if (!(boxObj instanceof List)) {
            return null;
        }
        List<List<Integer>> box = new ArrayList<>();
        for (Object point : (List<?>) boxObj) {
            if (point instanceof List) {
                List<Integer> p = new ArrayList<>();
                for (Object v : (List<?>) point) {
                    p.add(v instanceof Number ? ((Number) v).intValue() : 0);
                }
                box.add(p);
            }
        }
        return box;
    }

    // ======================== 工具 ========================

    private static byte[] readAllBytes(File file) throws IOException {
        InputStream in = new java.io.FileInputStream(file);
        try {
            return readAllBytes(in);
        } finally {
            in.close();
        }
    }

    private static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
