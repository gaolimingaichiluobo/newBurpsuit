package burp.Engine;

import burp.IExtensionHelpers;
import burp.IResponseInfo;
import lombok.extern.slf4j.Slf4j;
import com.alibaba.fastjson2.JSON;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 误报减少器 - 通过智能分析减少漏洞检测的误报
 */
@Slf4j
public class FalsePositiveReducer {
    
    private final IExtensionHelpers helpers;
    
    // 常见的非漏洞响应模式
    private static final Pattern[] SAFE_PATTERNS = {
            Pattern.compile(".*login.*page.*", Pattern.CASE_INSENSITIVE),
            Pattern.compile(".*captcha.*", Pattern.CASE_INSENSITIVE),
            Pattern.compile(".*maintenance.*", Pattern.CASE_INSENSITIVE),
            Pattern.compile(".*under.*construction.*", Pattern.CASE_INSENSITIVE),
            Pattern.compile(".*coming.*soon.*", Pattern.CASE_INSENSITIVE)
    };
    
    // 常见的错误页面标识
    private static final String[] ERROR_PAGE_INDICATORS = {
            "<!DOCTYPE html>", "<html", "<head>", "<title>",
            "404", "403", "500", "error", "not found"
    };
    
    public FalsePositiveReducer(IExtensionHelpers helpers) {
        this.helpers = helpers;
    }
    
    /**
     * 分析响应是否可能是误报
     */
    public FalsePositiveAnalysis analyze(byte[] response, int statusCode, String url) {
        if (response == null) {
            return new FalsePositiveAnalysis(false, 0, "响应为空");
        }
        
        IResponseInfo responseInfo = helpers.analyzeResponse(response);
        int bodyOffset = responseInfo.getBodyOffset();
        String responseBody = new String(Arrays.copyOfRange(response, bodyOffset, response.length));
        List<String> headers = responseInfo.getHeaders();
        
        double falsePositiveScore = 0.0;
        StringBuilder reasons = new StringBuilder();
        
        // 1. 检查响应长度
        if (responseBody.length() < 50) {
            falsePositiveScore += 0.3;
            reasons.append("响应内容过短; ");
        }
        
        // 2. 检查是否是标准错误页面
        if (isStandardErrorPage(responseBody, statusCode)) {
            falsePositiveScore += 0.4;
            reasons.append("标准错误页面; ");
        }
        
        // 3. 检查是否是登录页面
        if (isLoginPage(responseBody)) {
            falsePositiveScore += 0.5;
            reasons.append("登录页面; ");
        }
        
        // 4. 检查是否是维护页面
        if (isMaintenancePage(responseBody)) {
            falsePositiveScore += 0.6;
            reasons.append("维护页面; ");
        }
        
        // 5. 检查响应头
        double headerScore = analyzeHeaders(headers);
        falsePositiveScore += headerScore * 0.2;
        if (headerScore > 0) {
            reasons.append("响应头指示非漏洞; ");
        }
        
        // 6. 检查URL模式
        if (isSafeUrlPattern(url)) {
            falsePositiveScore += 0.2;
            reasons.append("安全URL模式; ");
        }
        
        // 7. 检查JSON响应的特殊情况
        if (isEmptyOrErrorJson(responseBody)) {
            falsePositiveScore += 0.3;
            reasons.append("空或错误JSON响应; ");
        }
        
        // 8. 检查重定向模式
        RedirectAnalysis redirectAnalysis = analyzeRedirect(headers, url, statusCode);
        if (redirectAnalysis.isSafeRedirect) {
            falsePositiveScore += redirectAnalysis.score;
            reasons.append(redirectAnalysis.reason).append("; ");
        }
        
        boolean isFalsePositive = falsePositiveScore >= 0.7;
        
        log.debug("误报分析 - URL: {}, 状态码: {}, 得分: {:.2f}, 是否误报: {}, 原因: {}", 
                url, statusCode, falsePositiveScore, isFalsePositive, reasons.toString());
        
        return new FalsePositiveAnalysis(isFalsePositive, falsePositiveScore, reasons.toString());
    }
    
    /**
     * 检查是否是标准错误页面
     */
    private boolean isStandardErrorPage(String responseBody, int statusCode) {
        String lowerBody = responseBody.toLowerCase();
        
        // 检查是否包含错误页面的典型结构
        int htmlIndicators = 0;
        for (String indicator : ERROR_PAGE_INDICATORS) {
            if (lowerBody.contains(indicator.toLowerCase())) {
                htmlIndicators++;
            }
        }
        
        // 如果包含多个HTML结构指示器且状态码是错误码
        return htmlIndicators >= 3 && (statusCode >= 400 || statusCode < 200);
    }
    
    /**
     * 检查是否是登录页面
     */
    private boolean isLoginPage(String responseBody) {
        String lowerBody = responseBody.toLowerCase();
        
        int loginIndicators = 0;
        String[] loginKeywords = {"login", "username", "password", "sign in", "登录", "用户名", "密码"};
        
        for (String keyword : loginKeywords) {
            if (lowerBody.contains(keyword)) {
                loginIndicators++;
            }
        }
        
        return loginIndicators >= 2;
    }
    
    /**
     * 检查是否是维护页面
     */
    private boolean isMaintenancePage(String responseBody) {
        for (Pattern pattern : SAFE_PATTERNS) {
            if (pattern.matcher(responseBody).matches()) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 分析响应头
     */
    private double analyzeHeaders(List<String> headers) {
        double score = 0.0;
        
        for (String header : headers) {
            String lowerHeader = header.toLowerCase();
            
            // 检查安全相关头部
            if (lowerHeader.contains("x-frame-options") || 
                lowerHeader.contains("content-security-policy") ||
                lowerHeader.contains("x-content-type-options")) {
                score += 0.1;
            }
            
            // 检查缓存控制
            if (lowerHeader.contains("cache-control: no-cache") ||
                lowerHeader.contains("pragma: no-cache")) {
                score += 0.1;
            }
            
            // 检查服务器类型
            if (lowerHeader.contains("server:") && 
                (lowerHeader.contains("nginx") || lowerHeader.contains("apache"))) {
                score += 0.05;
            }
        }
        
        return Math.min(score, 1.0);
    }
    
    /**
     * 检查是否是安全的URL模式
     */
    private boolean isSafeUrlPattern(String url) {
        if (url == null) return false;
        
        String lowerUrl = url.toLowerCase();
        
        // 静态资源
        if (lowerUrl.matches(".*\\.(css|js|png|jpg|jpeg|gif|ico|woff|ttf)$")) {
            return true;
        }
        
        // 健康检查端点
        if (lowerUrl.contains("/health") || lowerUrl.contains("/status") || 
            lowerUrl.contains("/ping") || lowerUrl.contains("/heartbeat")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * 检查是否是空或错误的JSON响应
     */
    private boolean isEmptyOrErrorJson(String responseBody) {
        try {
            if (JSON.isValid(responseBody)) {
                String trimmed = responseBody.trim();
                
                // 空JSON对象或数组
                if (trimmed.equals("{}") || trimmed.equals("[]")) {
                    return true;
                }
                
                // 包含错误信息的JSON
                if (trimmed.contains("\"error\"") || trimmed.contains("\"message\"") ||
                    trimmed.contains("\"status\"") && trimmed.contains("\"false\"")) {
                    return true;
                }
            }
        } catch (Exception e) {
            // 忽略JSON解析错误
        }
        
        return false;
    }
    
    /**
     * 分析重定向模式
     */
    private RedirectAnalysis analyzeRedirect(List<String> headers, String url, int statusCode) {
        // 如果不是重定向状态码，直接返回
        if (statusCode < 300 || statusCode >= 400) {
            return new RedirectAnalysis(false, 0.0, "");
        }

        String location = null;
        for (String header : headers) {
            if (header.toLowerCase().startsWith("location:")) {
                location = header.substring(9).trim();
                break;
            }
        }

        if (location == null) {
            // 重定向状态码但没有Location头，可能是配置错误
            return new RedirectAnalysis(true, 0.6, "重定向状态码但缺少Location头");
        }

        // 分析重定向目标
        String lowerLocation = location.toLowerCase();

        // 1. 重定向到登录页面 - 通常是安全的
        if (lowerLocation.contains("login") || lowerLocation.contains("signin") ||
            lowerLocation.contains("auth") || lowerLocation.contains("登录")) {
            return new RedirectAnalysis(true, 0.8, "重定向到登录页面");
        }

        // 2. 重定向到错误页面 - 通常是安全的
        if (lowerLocation.contains("error") || lowerLocation.contains("404") ||
            lowerLocation.contains("403") || lowerLocation.contains("unauthorized")) {
            return new RedirectAnalysis(true, 0.7, "重定向到错误页面");
        }

        // 3. 重定向到主页 - 通常是安全的
        if (lowerLocation.equals("/") || lowerLocation.contains("index") ||
            lowerLocation.contains("home") || lowerLocation.contains("main")) {
            return new RedirectAnalysis(true, 0.6, "重定向到主页");
        }

        // 4. 302重定向到HTTPS - 通常是安全的
        if (statusCode == 302 && lowerLocation.startsWith("https://") &&
            url != null && url.startsWith("http://")) {
            return new RedirectAnalysis(true, 0.9, "HTTP到HTTPS的安全重定向");
        }

        // 5. 重定向循环检查
        if (url != null && (location.equals(url) ||
            location.contains(url.substring(url.lastIndexOf('/'))))) {
            return new RedirectAnalysis(true, 0.5, "可能的重定向循环");
        }

        // 6. 外部重定向 - 需要特别注意
        if (url != null && !location.startsWith("/") &&
            !location.contains(extractDomain(url))) {
            return new RedirectAnalysis(false, 0.0, "外部重定向，需要确认");
        }

        // 7. 其他重定向情况
        return new RedirectAnalysis(false, 0.0, "");
    }

    /**
     * 提取域名
     */
    private String extractDomain(String url) {
        try {
            if (url.startsWith("http://") || url.startsWith("https://")) {
                int start = url.indexOf("://") + 3;
                int end = url.indexOf("/", start);
                if (end == -1) end = url.length();
                return url.substring(start, end);
            }
        } catch (Exception e) {
            // 忽略解析错误
        }
        return "";
    }

    /**
     * 重定向分析结果
     */
    private static class RedirectAnalysis {
        final boolean isSafeRedirect;
        final double score;
        final String reason;

        RedirectAnalysis(boolean isSafeRedirect, double score, String reason) {
            this.isSafeRedirect = isSafeRedirect;
            this.score = score;
            this.reason = reason;
        }
    }
    
    /**
     * 误报分析结果
     */
    public static class FalsePositiveAnalysis {
        public final boolean isFalsePositive;
        public final double score;
        public final String reasons;
        
        public FalsePositiveAnalysis(boolean isFalsePositive, double score, String reasons) {
            this.isFalsePositive = isFalsePositive;
            this.score = score;
            this.reasons = reasons;
        }
        
        @Override
        public String toString() {
            return String.format("误报分析[是否误报: %s, 得分: %.2f, 原因: %s]", 
                    isFalsePositive, score, reasons);
        }
    }
}
