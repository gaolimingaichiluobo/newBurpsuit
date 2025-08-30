package burp.Engine;

import java.util.HashMap;
import java.util.Map;

/**
 * 漏洞检测配置示例 - 展示如何针对不同场景配置检测策略
 */
public class DetectionConfigExamples {
    
    /**
     * Web应用程序配置 - 适用于传统Web应用
     */
    public static VulnerabilityDetectionConfig createWebAppConfig() {
        return VulnerabilityDetectionConfig.builder()
                .highSimilarityThreshold(75)
                .lowSimilarityThreshold(40)
                .failureKeywordThreshold(8)
                .treatJsonAsVulnerable(false)
                .treatJsonAsNeedsConfirmation(true)
                .statusCodeRules(createWebAppStatusCodeRules())
                .build();
    }
    
    /**
     * API应用程序配置 - 适用于REST API
     */
    public static VulnerabilityDetectionConfig createApiConfig() {
        return VulnerabilityDetectionConfig.builder()
                .highSimilarityThreshold(80)
                .lowSimilarityThreshold(50)
                .failureKeywordThreshold(6)
                .treatJsonAsVulnerable(true)  // API通常返回JSON，更敏感
                .treatJsonAsNeedsConfirmation(false)
                .statusCodeRules(createApiStatusCodeRules())
                .build();
    }
    
    /**
     * 严格模式配置 - 减少误报，适用于生产环境测试
     */
    public static VulnerabilityDetectionConfig createStrictConfig() {
        return VulnerabilityDetectionConfig.builder()
                .highSimilarityThreshold(85)
                .lowSimilarityThreshold(60)
                .failureKeywordThreshold(12)
                .treatJsonAsVulnerable(false)
                .treatJsonAsNeedsConfirmation(true)
                .statusCodeRules(createStrictStatusCodeRules())
                .build();
    }
    
    /**
     * 宽松模式配置 - 减少漏报，适用于开发环境测试
     */
    public static VulnerabilityDetectionConfig createLooseConfig() {
        return VulnerabilityDetectionConfig.builder()
                .highSimilarityThreshold(60)
                .lowSimilarityThreshold(30)
                .failureKeywordThreshold(4)
                .treatJsonAsVulnerable(true)
                .treatJsonAsNeedsConfirmation(false)
                .statusCodeRules(createLooseStatusCodeRules())
                .build();
    }
    
    /**
     * 微服务配置 - 适用于微服务架构
     */
    public static VulnerabilityDetectionConfig createMicroserviceConfig() {
        return VulnerabilityDetectionConfig.builder()
                .highSimilarityThreshold(70)
                .lowSimilarityThreshold(35)
                .failureKeywordThreshold(7)
                .treatJsonAsVulnerable(true)
                .treatJsonAsNeedsConfirmation(false)
                .statusCodeRules(createMicroserviceStatusCodeRules())
                .build();
    }
    
    /**
     * Web应用状态码规则
     */
    private static Map<String, VulnerabilityDetectionConfig.StatusCodeRule> createWebAppStatusCodeRules() {
        Map<String, VulnerabilityDetectionConfig.StatusCodeRule> rules = new HashMap<>();
        
        // 对于Web应用，重定向通常是安全的
        rules.put("302", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(false)
                .description("Web应用重定向，通常是安全的")
                .build());
                
        rules.put("200", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(true)
                .needsConfirmation(false)
                .description("成功响应，可能存在漏洞")
                .build());
        
        return rules;
    }
    
    /**
     * API应用状态码规则
     */
    private static Map<String, VulnerabilityDetectionConfig.StatusCodeRule> createApiStatusCodeRules() {
        Map<String, VulnerabilityDetectionConfig.StatusCodeRule> rules = new HashMap<>();
        
        // API通常不应该有重定向
        rules.put("302", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("API不应该有重定向，需要确认")
                .build());
                
        rules.put("200", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(true)
                .needsConfirmation(false)
                .description("API成功响应，可能泄露数据")
                .build());
        
        return rules;
    }
    
    /**
     * 严格模式状态码规则
     */
    private static Map<String, VulnerabilityDetectionConfig.StatusCodeRule> createStrictStatusCodeRules() {
        Map<String, VulnerabilityDetectionConfig.StatusCodeRule> rules = new HashMap<>();
        
        // 严格模式下，只有明确的成功响应才被认为是漏洞
        rules.put("200", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("严格模式：需要人工确认是否存在漏洞")
                .build());
                
        rules.put("302", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(false)
                .description("重定向，判定为安全")
                .build());
        
        return rules;
    }
    
    /**
     * 宽松模式状态码规则
     */
    private static Map<String, VulnerabilityDetectionConfig.StatusCodeRule> createLooseStatusCodeRules() {
        Map<String, VulnerabilityDetectionConfig.StatusCodeRule> rules = new HashMap<>();
        
        // 宽松模式下，更多状态码被认为可能存在漏洞
        rules.put("200", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(true)
                .needsConfirmation(false)
                .description("成功响应，可能存在漏洞")
                .build());
                
        rules.put("302", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("重定向，需要确认是否为开放重定向")
                .build());
                
        rules.put("403", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("宽松模式：403可能存在绕过，需要确认")
                .build());
        
        return rules;
    }
    
    /**
     * 微服务状态码规则
     */
    private static Map<String, VulnerabilityDetectionConfig.StatusCodeRule> createMicroserviceStatusCodeRules() {
        Map<String, VulnerabilityDetectionConfig.StatusCodeRule> rules = new HashMap<>();
        
        // 微服务通常返回JSON，重定向较少
        rules.put("200", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(true)
                .needsConfirmation(false)
                .description("微服务成功响应，可能泄露数据")
                .build());
                
        rules.put("302", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("微服务不应该有重定向，需要确认")
                .build());
                
        rules.put("500", VulnerabilityDetectionConfig.StatusCodeRule.builder()
                .isVulnerable(false)
                .needsConfirmation(true)
                .description("服务器错误，可能泄露敏感信息")
                .build());
        
        return rules;
    }
    
    /**
     * 根据应用类型获取推荐配置
     */
    public static VulnerabilityDetectionConfig getRecommendedConfig(String applicationType) {
        switch (applicationType.toLowerCase()) {
            case "webapp":
            case "web":
                return createWebAppConfig();
            case "api":
            case "rest":
                return createApiConfig();
            case "microservice":
            case "micro":
                return createMicroserviceConfig();
            case "strict":
                return createStrictConfig();
            case "loose":
                return createLooseConfig();
            default:
                return VulnerabilityDetectionConfig.createDefault();
        }
    }
    
    /**
     * 打印配置信息
     */
    public static void printConfigInfo(VulnerabilityDetectionConfig config) {
        System.out.println("漏洞检测配置信息:");
        System.out.println("  高相似度阈值: " + config.getHighSimilarityThreshold() + "%");
        System.out.println("  低相似度阈值: " + config.getLowSimilarityThreshold() + "%");
        System.out.println("  失败关键词阈值: " + config.getFailureKeywordThreshold());
        System.out.println("  JSON响应处理: " + 
                (config.isTreatJsonAsVulnerable() ? "视为漏洞" : 
                 config.isTreatJsonAsNeedsConfirmation() ? "需要确认" : "视为安全"));
    }
}
