package burp.Engine;

import lombok.extern.slf4j.Slf4j;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.Map;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 漏洞检测缓存管理器 - 提高重复检测的性能
 */
@Slf4j
public class DetectionCache {
    
    private final Map<String, CacheEntry> responseCache;
    private final Map<String, Integer> similarityCache;
    private final ConcurrentLinkedQueue<String> accessOrder;
    
    private final int maxCacheSize;
    private final long cacheExpirationMs;
    
    public DetectionCache(int maxCacheSize, long cacheExpirationMs) {
        this.maxCacheSize = maxCacheSize;
        this.cacheExpirationMs = cacheExpirationMs;
        this.responseCache = new ConcurrentHashMap<>();
        this.similarityCache = new ConcurrentHashMap<>();
        this.accessOrder = new ConcurrentLinkedQueue<>();
    }
    
    /**
     * 缓存条目
     */
    static class CacheEntry {
        final String normalizedContent;
        final String structure;
        final boolean isJson;
        final long timestamp;
        
        CacheEntry(String normalizedContent, String structure, boolean isJson) {
            this.normalizedContent = normalizedContent;
            this.structure = structure;
            this.isJson = isJson;
            this.timestamp = System.currentTimeMillis();
        }
        
        boolean isExpired(long expirationMs) {
            return System.currentTimeMillis() - timestamp > expirationMs;
        }
    }
    
    /**
     * 获取响应的缓存键
     */
    private String getResponseKey(byte[] response) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(response);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // 降级为简单哈希
            return String.valueOf(response.hashCode());
        }
    }
    
    /**
     * 获取相似度缓存键
     */
    private String getSimilarityKey(String key1, String key2) {
        // 确保键的顺序一致
        if (key1.compareTo(key2) > 0) {
            return key2 + "|" + key1;
        }
        return key1 + "|" + key2;
    }
    
    /**
     * 缓存响应分析结果
     */
    public void cacheResponse(byte[] response, String normalizedContent, String structure, boolean isJson) {
        String key = getResponseKey(response);
        
        // 检查缓存大小，必要时清理
        if (responseCache.size() >= maxCacheSize) {
            cleanupCache();
        }
        
        responseCache.put(key, new CacheEntry(normalizedContent, structure, isJson));
        accessOrder.offer(key);
        
        log.debug("缓存响应分析结果，键: {}", key);
    }
    
    /**
     * 获取缓存的响应分析结果
     */
    public CacheEntry getCachedResponse(byte[] response) {
        String key = getResponseKey(response);
        CacheEntry entry = responseCache.get(key);
        
        if (entry != null) {
            if (entry.isExpired(cacheExpirationMs)) {
                responseCache.remove(key);
                log.debug("缓存条目已过期，键: {}", key);
                return null;
            }
            
            // 更新访问顺序
            accessOrder.offer(key);
            log.debug("命中响应缓存，键: {}", key);
            return entry;
        }
        
        return null;
    }
    
    /**
     * 缓存相似度计算结果
     */
    public void cacheSimilarity(byte[] response1, byte[] response2, int similarity) {
        String key1 = getResponseKey(response1);
        String key2 = getResponseKey(response2);
        String similarityKey = getSimilarityKey(key1, key2);
        
        similarityCache.put(similarityKey, similarity);
        log.debug("缓存相似度结果，键: {}, 相似度: {}", similarityKey, similarity);
    }
    
    /**
     * 获取缓存的相似度结果
     */
    public Integer getCachedSimilarity(byte[] response1, byte[] response2) {
        String key1 = getResponseKey(response1);
        String key2 = getResponseKey(response2);
        String similarityKey = getSimilarityKey(key1, key2);
        
        Integer similarity = similarityCache.get(similarityKey);
        if (similarity != null) {
            log.debug("命中相似度缓存，键: {}, 相似度: {}", similarityKey, similarity);
        }
        
        return similarity;
    }
    
    /**
     * 清理过期缓存
     */
    private void cleanupCache() {
        int cleanupCount = 0;
        
        // 清理过期的响应缓存
        responseCache.entrySet().removeIf(entry -> {
            if (entry.getValue().isExpired(cacheExpirationMs)) {
                return true;
            }
            return false;
        });
        
        // 如果还是太大，使用LRU策略清理
        while (responseCache.size() >= maxCacheSize && !accessOrder.isEmpty()) {
            String oldestKey = accessOrder.poll();
            if (oldestKey != null && responseCache.remove(oldestKey) != null) {
                cleanupCount++;
            }
        }
        
        // 清理相似度缓存（简单策略：如果太大就清空）
        if (similarityCache.size() > maxCacheSize * 2) {
            int oldSize = similarityCache.size();
            similarityCache.clear();
            log.debug("清理相似度缓存，清理数量: {}", oldSize);
        }
        
        if (cleanupCount > 0) {
            log.debug("清理响应缓存，清理数量: {}", cleanupCount);
        }
    }
    
    /**
     * 获取缓存统计信息
     */
    public CacheStats getStats() {
        return new CacheStats(
                responseCache.size(),
                similarityCache.size(),
                maxCacheSize
        );
    }
    
    /**
     * 缓存统计信息
     */
    public static class CacheStats {
        public final int responseCacheSize;
        public final int similarityCacheSize;
        public final int maxCacheSize;
        
        CacheStats(int responseCacheSize, int similarityCacheSize, int maxCacheSize) {
            this.responseCacheSize = responseCacheSize;
            this.similarityCacheSize = similarityCacheSize;
            this.maxCacheSize = maxCacheSize;
        }
        
        @Override
        public String toString() {
            return String.format("响应缓存: %d/%d, 相似度缓存: %d", 
                    responseCacheSize, maxCacheSize, similarityCacheSize);
        }
    }
    
    /**
     * 清空所有缓存
     */
    public void clearAll() {
        responseCache.clear();
        similarityCache.clear();
        accessOrder.clear();
        log.info("已清空所有缓存");
    }
}
