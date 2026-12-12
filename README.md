# ocr-client-api

OCR 服务客户端 SDK，**Java 8 编译、零第三方依赖**，供 taskView 等 Java 8 应用调用独立的 ocr-server。

## 设计说明

- 用 JDK 自带 `HttpURLConnection` 发 multipart 请求，不依赖 Spring / HttpClient / fastjson，避免与调用方产生依赖冲突。
- 因为 Java 向后兼容，Java 8 编译的 jar 可以被 Java 8/11/17/21 的应用引入；反过来不行。所以 SDK 独立成 Java 8 工程，不放进 Java 21 的 ocr 母工程。

## 构建与安装

```bash
mvn clean install
```

安装后即可在其他项目引入：

```xml
<dependency>
    <groupId>top.yms.ocr</groupId>
    <artifactId>ocr-client-api</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 在 Spring 项目中使用（如 taskView）

声明一个 Bean（Java 8 写法兼容 Spring Boot 2.x）：

```java
@Configuration
public class OcrConfig {
    @Bean
    public OcrClient ocrClient() {
        // 指向 ocr-server 地址
        return OcrClientFactory.create("http://127.0.0.1:8010");
    }
}
```

业务代码中注入使用：

```java
@Service
public class SomeService {
    @Resource
    private OcrClient ocrClient;

    public String extractText(byte[] imageBytes) {
        // 只要文本
        return ocrClient.recognizeText(imageBytes);
    }

    public OcrResult extractDetail(byte[] imageBytes) {
        // 要逐行结果和置信度
        return ocrClient.recognize(imageBytes);
    }
}
```

## API

- `OcrResult recognize(byte[] imageBytes)` —— 识别，返回全文 + 逐行 + 置信度 + 坐标
- `String recognizeText(byte[] imageBytes)` —— 识别，只返回纯文本
- `OcrResult recognize(File file)` / `recognize(InputStream in)` —— 识别文件/流
- `boolean isAvailable()` —— 探测 ocr-server 是否在线
