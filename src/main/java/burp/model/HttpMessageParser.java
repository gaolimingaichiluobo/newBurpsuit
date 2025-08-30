package burp.model;

import burp.*;
import lombok.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.lang.ref.SoftReference;

@Getter
@ToString
public class HttpMessageParser {
    // 请求相关成员
    private final String requestMethod;
    private final String requestUrl;
    private final List<String> requestHeaders;
    private final String requestHeadersStr;
    private final String requestBodyStr;
    private final int requestLength;

    // 响应相关成员
    private final int responseStatusCode;
    private final List<String> responseHeaders;
    private final String responseHeadersStr;
    private final String responseBodyStr;
    private final int responseLength;
    private final boolean hasResponse;
    private final byte[] rawResponse;
    private final String contentType;

    // HTTP服务信息
    private final String host;
    private final int port;
    private final String protocol;

    // 线程局部缓冲区
    private static final ThreadLocal<byte[]> BUFFER = ThreadLocal.withInitial(() -> new byte[8192]);

    // 响应体软引用缓存
    @ToString.Exclude
    private transient SoftReference<String> responseBodyCache;

    /**
     * 构造函数 - 使用Lombok生成所有getter和toString
     */
    @Builder
    public HttpMessageParser(IHttpRequestResponse messageInfo, IExtensionHelpers helpers) {
        // 1. 初始化基本服务信息
        IHttpService httpService = messageInfo.getHttpService();
        this.host = httpService.getHost();
        this.port = httpService.getPort();
        this.protocol = httpService.getProtocol();

        // 2. 解析请求部分
        byte[] requestBytes = messageInfo.getRequest();
        this.requestLength = (requestBytes != null) ? requestBytes.length : 0;

        IRequestInfo requestInfo = helpers.analyzeRequest(messageInfo);
        this.requestMethod = requestInfo.getMethod();
        this.requestUrl = requestInfo.getUrl().toString();
        this.requestHeaders = Collections.unmodifiableList(requestInfo.getHeaders());

        // 3. 处理请求头和体
        if (requestBytes != null && requestBytes.length > 0) {
            int bodyOffset = requestInfo.getBodyOffset();
            this.requestHeadersStr = new String(requestBytes, 0, bodyOffset, StandardCharsets.UTF_8);
            this.requestBodyStr = extractBody(requestBytes, bodyOffset);
        } else {
            this.requestHeadersStr = "";
            this.requestBodyStr = "";
        }

        // 4. 解析响应部分
        byte[] responseBytes = messageInfo.getResponse();
        this.hasResponse = (responseBytes != null && responseBytes.length > 0);
        this.responseLength = this.hasResponse ? responseBytes.length : 0;
        this.rawResponse = this.hasResponse ? responseBytes : null;

        if (this.hasResponse) {
            IResponseInfo responseInfo = helpers.analyzeResponse(responseBytes);
            this.responseStatusCode = responseInfo.getStatusCode();
            this.responseHeaders = Collections.unmodifiableList(responseInfo.getHeaders());

            int bodyOffset = responseInfo.getBodyOffset();
            this.responseHeadersStr = new String(responseBytes, 0, bodyOffset, StandardCharsets.UTF_8);
            this.responseBodyStr = extractBody(responseBytes, bodyOffset);
            this.contentType = responseInfo.getStatedMimeType();
        } else {
            this.responseStatusCode = -1;
            this.responseHeaders = Collections.emptyList();
            this.responseHeadersStr = "";
            this.responseBodyStr = "";
            this.contentType = "unKnown";

        }
    }

    /**
     * 静态工厂方法替代构造器
     */
    public static HttpMessageParser of(IHttpRequestResponse messageInfo, IExtensionHelpers helpers) {
        return new HttpMessageParser(messageInfo, helpers);
    }

    /**
     * 高效提取消息体内容
     */
    private String extractBody(byte[] messageBytes, int bodyOffset) {
        if (bodyOffset >= messageBytes.length) {
            return "";
        }

        int bodyLength = messageBytes.length - bodyOffset;
        try {
            if (bodyLength <= 4096) {
                return new String(messageBytes, bodyOffset, bodyLength, StandardCharsets.UTF_8);
            } else {
                byte[] buffer = (bodyLength > BUFFER.get().length) ?
                        new byte[bodyLength] : BUFFER.get();
                System.arraycopy(messageBytes, bodyOffset, buffer, 0, bodyLength);
                return new String(buffer, 0, bodyLength, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 获取响应体（带缓存）
     */
    public String getCachedResponseBody() {
        if (!hasResponse) return "";
        String body = (responseBodyCache != null) ? responseBodyCache.get() : null;
        if (body == null) {
            body = responseBodyStr;
            if (body.length() > 1024) {
                responseBodyCache = new SoftReference<>(body);
            }
        }
        return body;
    }

    /**
     * 获取原始请求字节数组（保护性拷贝）
     */
    public byte[] getRawRequest() {
        if (requestLength == 0) return new byte[0];
        byte[] copy = new byte[requestLength];
        System.arraycopy(rawResponse, 0, copy, 0, requestLength);
        return copy;
    }

    /**
     * 获取原始响应字节数组（保护性拷贝）
     */
    public byte[] getRawResponse() {
        if (!hasResponse) return new byte[0];
        byte[] copy = new byte[responseLength];
        System.arraycopy(rawResponse, 0, copy, 0, responseLength);
        return copy;
    }

    /**
     * 检查是否是HTTPS请求
     */
    public boolean isHttps() {
        return "https".equalsIgnoreCase(protocol);
    }

    /**
     * 获取格式化后的完整请求信息
     */
    public String getFormattedRequest() {
        StringBuilder sb = new StringBuilder();
        sb.append(requestMethod).append(" ").append(requestUrl).append("\n");
        sb.append("Host: ").append(host).append(":").append(port).append("\n");
        requestHeaders.forEach(header -> sb.append(header).append("\n"));
        if (!requestBodyStr.isEmpty()) {
            sb.append("\n").append(requestBodyStr);
        }
        return sb.toString();
    }

    /**
     * 获取格式化后的完整响应信息
     */
    public String getFormattedResponse() {
        if (!hasResponse) return "(无响应)";
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP ").append(responseStatusCode).append("\n");
        responseHeaders.forEach(header -> sb.append(header).append("\n"));
        if (!responseBodyStr.isEmpty()) {
            sb.append("\n").append(responseBodyStr);
        }
        return sb.toString();
    }
}