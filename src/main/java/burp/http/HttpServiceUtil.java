package burp.http;

import burp.IExtensionHelpers;
import burp.IHttpRequestResponse;
import burp.IHttpService;
import burp.IRequestInfo;
import lombok.extern.slf4j.Slf4j;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class HttpServiceUtil {
    private final IExtensionHelpers helpers;

    public HttpServiceUtil(IExtensionHelpers helpers) {
        this.helpers = helpers;
    }

    /**
     * 创建HTTP服务对象
     */
    private IHttpService createHttpService(String url) {
        try {
            if (url == null || url.trim().isEmpty()) {
                log.warn("URL为空，使用默认HTTP服务");
                return createDefaultHttpService();
            }

            URL parsedUrl = new URL(url);
            final String protocol = parsedUrl.getProtocol();
            final String host = parsedUrl.getHost();
            final int port = parsedUrl.getPort() != -1 ? parsedUrl.getPort() :
                    ("https".equalsIgnoreCase(protocol) ? 443 : 80);

            // 验证必要字段
            if (host == null || host.trim().isEmpty()) {
                log.warn("主机名为空，使用默认HTTP服务: " + url);
                return createDefaultHttpService();
            }

            return new IHttpService() {
                @Override
                public String getHost() {
                    return host;
                }

                @Override
                public int getPort() {
                    return port;
                }

                @Override
                public String getProtocol() {
                    return protocol != null ? protocol : "http";
                }
            };
        } catch (Exception e) {
            log.error("创建HTTP服务对象时出错: " + url, e);
            return createDefaultHttpService();
        }
    }

    /**
     * 创建默认的HTTP服务对象
     */
    private IHttpService createDefaultHttpService() {
        return new IHttpService() {
            @Override
            public String getHost() {
                return "localhost";
            }

            @Override
            public int getPort() {
                return 80;
            }

            @Override
            public String getProtocol() {
                return "http";
            }
        };
    }

    // 常量定义
    private static final String COOKIE_PREFIX = "cookie:";
    private static final String SESSION_ID_PREFIX = "session_id:";

    /**
     * 替换请求中的会话信息（Cookie/session_id）
     *
     * @param request 原始请求
     * @param session 会话信息字符串
     * @return 替换后的请求
     */
    public byte[] replaceSessionInRequest(byte[] request, String session) {
        if (session == null || session.trim().isEmpty()) {
            return request;
        }

        try {
            IRequestInfo requestInfo = helpers.analyzeRequest(request);
            List<String> headers = new ArrayList<>(requestInfo.getHeaders());
            String cookieHeader = extractHeader(session, "Cookie");
            String authHeader = extractHeader(session, "session_id");

            // 使用Burp的API直接替换请求头中的Cookie和session_id
            for (int i = 0; i < headers.size(); i++) {
                String header = headers.get(i).toLowerCase();
                if (header.startsWith(COOKIE_PREFIX) && cookieHeader != null) {
                    headers.set(i, cookieHeader);
                    log.info("已替换Cookie");
                } else if (header.startsWith(SESSION_ID_PREFIX) && authHeader != null) {
                    headers.set(i, authHeader);
                    log.info("已替换session_id");
                }
            }

            // 添加缺失的headers
            if (cookieHeader != null && !headers.contains(cookieHeader)) {
                headers.add(cookieHeader);
                log.info("已添加新Cookie");
            }
            if (authHeader != null && !headers.contains(authHeader)) {
                headers.add(authHeader);
                log.info("已添加新session_id");
            }

            byte[] body = Arrays.copyOfRange(request, requestInfo.getBodyOffset(), request.length);
            return helpers.buildHttpMessage(headers, body);

        } catch (Exception e) {
            log.error("替换会话信息出错: " + e.getMessage(), e);
            return request;
        }
    }


    private String extractHeader(String session, String key) {
        Pattern pattern = Pattern.compile("(?i)^" + key + ":(.*?)$", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(session);
        if (matcher.find()) {
            return key + ":" + matcher.group(1).trim();
        }
        return null;
    }


    /**
     * 创建请求字节数组，确保正确处理各种字符编码
     */
    private byte[] createRequestBytes(String headers, String body) {
        try {
            // 解析头部为List<String>
            List<String> headersList = new ArrayList<>();
            String[] headerLines = headers.split("\\r?\\n");
            for (String header : headerLines) {
                if (!header.trim().isEmpty()) {
                    headersList.add(header);
                }
            }

            // 使用Burp Suite的API来正确构建HTTP消息
            byte[] bodyBytes = body != null ? body.getBytes(StandardCharsets.UTF_8) : new byte[0];
            return helpers.buildHttpMessage(headersList, bodyBytes);
        } catch (Exception e) {
            log.error("创建请求字节时出错: " + e.getMessage());
            // 出错时使用备用方法
            try {
                List<String> headersList = new ArrayList<>();
                String[] headerLines = headers.split("\\r?\\n");
                for (String header : headerLines) {
                    if (!header.trim().isEmpty()) {
                        headersList.add(header);
                    }
                }
                return helpers.buildHttpMessage(headersList, body != null ? body.getBytes() : new byte[0]);
            } catch (Exception ex) {
                log.error("备用方法也失败: " + ex.getMessage());
                // 最后的备用方法 - 直接返回原始头和体拼接
                String request = headers + "\r\n\r\n" + (body != null ? body : "");
                return request.getBytes();
            }
        }
    }

    /**
     * 获取HTTP状态码对应的文本描述
     */
    private String getStatusText(int statusCode) {
        switch (statusCode) {
            case 200:
                return "OK";
            case 201:
                return "Created";
            case 204:
                return "No Content";
            case 301:
                return "Moved Permanently";
            case 302:
                return "Found";
            case 400:
                return "Bad Request";
            case 401:
                return "Unauthorized";
            case 403:
                return "Forbidden";
            case 404:
                return "Not Found";
            case 405:
                return "Method Not Allowed";
            case 500:
                return "Internal Server Error";
            default:
                return "Unknown";
        }
    }


    /**
     * 创建响应字节数组
     */
    private byte[] createResponseBytes(int statusCode) {
        String statusLine = "HTTP/1.1 " + statusCode + " " + getStatusText(statusCode) + "\r\n";
        String headers = "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: " + 0 + "\r\n\r\n";
        String response = statusLine + headers;
        return response.getBytes();
    }

    /**
     * 创建一个临时的HTTP请求响应对象，并格式化请求头
     */
    public IHttpRequestResponse createFormattedHttpRequestResponse(String url, int statusCode,
                                                                   String requestHeaders, String requestBody) {
        // 创建HTTP服务
        IHttpService httpService = createHttpService(url);
        // 创建请求和响应字节
        byte[] requestBytes = createRequestBytes(requestHeaders, requestBody);
        byte[] responseBytes = createResponseBytes(statusCode);

        // 返回HTTP请求响应对象
        return new DummyHttpRequestResponse(requestBytes, responseBytes, httpService);
    }

}
