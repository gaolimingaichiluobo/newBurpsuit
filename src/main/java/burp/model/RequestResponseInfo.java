package burp.model;

import burp.IExtensionHelpers;
import burp.IHttpRequestResponse;
import burp.IRequestInfo;
import burp.IResponseInfo;
import burp.utils.UrlUtil;
import lombok.Data;

@Data
public class RequestResponseInfo {
    private int id;
    private String url;
    private String method;
    private int statusCode;
    private String requestHeaders;
    private String requestBody;
    private boolean selected;
    private IHttpRequestResponse messageInfo;
    private IExtensionHelpers helpers;

    public RequestResponseInfo(IExtensionHelpers helpers,
                               IHttpRequestResponse messageInfo, int id) {
        this.helpers = helpers;
        this.messageInfo = messageInfo;
        this.id = id;

        // 解析请求
        IRequestInfo requestInfo = helpers.analyzeRequest(messageInfo);

        // 安全地获取URL，避免NullPointerException
        if (requestInfo.getUrl() != null) {
            this.url = requestInfo.getUrl().toString();
        } else {
            // 如果URL为null，尝试从HTTP服务和请求头中重建URL
            this.url = reconstructUrlFromRequest(messageInfo, requestInfo);
        }

        this.method = requestInfo.getMethod();


        // 获取请求头和请求体
        byte[] requestBytes = messageInfo.getRequest();
        int requestBodyOffset = requestInfo.getBodyOffset();
        this.requestHeaders = new String(requestBytes, 0, requestBodyOffset).trim();
        this.requestBody = new String(requestBytes, requestBodyOffset, requestBytes.length - requestBodyOffset).trim();

        // 格式化请求头，确保正确显示
        if (!this.requestHeaders.contains("\n")) {
            this.requestHeaders = UrlUtil.formatHttpHeaders(this.requestHeaders);
        }
        // 解析响应
        byte[] responseBytes = messageInfo.getResponse();
        // 获取响应体
        if (responseBytes != null) {
            IResponseInfo responseInfo = helpers.analyzeResponse(responseBytes);
            this.statusCode = responseInfo.getStatusCode();
        } else {
            this.statusCode = 0;
        }
    }

    /**
     * 从请求信息中重建URL
     */
    private String reconstructUrlFromRequest(IHttpRequestResponse messageInfo, IRequestInfo requestInfo) {
        try {
            // 尝试从HTTP服务信息重建URL
            if (messageInfo.getHttpService() != null) {
                String protocol = messageInfo.getHttpService().getProtocol();
                String host = messageInfo.getHttpService().getHost();
                int port = messageInfo.getHttpService().getPort();

                // 从请求头中获取路径
                String path = "/";
                if (requestInfo.getHeaders() != null && !requestInfo.getHeaders().isEmpty()) {
                    String firstLine = requestInfo.getHeaders().get(0);
                    if (firstLine != null && firstLine.contains(" ")) {
                        String[] parts = firstLine.split(" ");
                        if (parts.length >= 2) {
                            path = parts[1];
                        }
                    }
                }

                // 构建URL
                StringBuilder urlBuilder = new StringBuilder();
                urlBuilder.append(protocol).append("://").append(host);

                // 只有在非默认端口时才添加端口号
                if ((!"http".equals(protocol) || port != 80) &&
                        (!"https".equals(protocol) || port != 443)) {
                    urlBuilder.append(":").append(port);
                }

                urlBuilder.append(path);
                return urlBuilder.toString();
            }

            // 如果HTTP服务信息也为null，返回默认值
            return "http://unknown/";

        } catch (Exception e) {
            // 如果重建失败，返回默认值
            return "http://error-reconstructing-url/";
        }
    }
}