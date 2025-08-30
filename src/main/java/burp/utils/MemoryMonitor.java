package burp.utils;

import lombok.extern.slf4j.Slf4j;

/**
 * 内存监控工具
 */
@Slf4j
public class MemoryMonitor {
    
    private static final long MB = 1024 * 1024;
    
    /**
     * 检查内存使用情况
     */
    public static MemoryInfo checkMemory() {
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory();
        
        return new MemoryInfo(totalMemory, freeMemory, usedMemory, maxMemory);
    }
    
    /**
     * 检查是否内存不足
     */
    public static boolean isMemoryLow() {
        MemoryInfo info = checkMemory();
        double usageRatio = (double) info.usedMemory / info.maxMemory;
        return usageRatio > 0.85; // 使用超过85%认为内存不足
    }
    
    /**
     * 强制垃圾回收
     */
    public static void forceGC() {
        System.gc();
        System.runFinalization();
        log.info("已执行垃圾回收");
    }
    
    /**
     * 记录内存使用情况
     */
    public static void logMemoryUsage(String context) {
        MemoryInfo info = checkMemory();
        log.info("内存使用情况 [{}] - 已用: {}MB, 可用: {}MB, 总计: {}MB, 最大: {}MB, 使用率: {:.1f}%",
                context,
                info.usedMemory / MB,
                info.freeMemory / MB,
                info.totalMemory / MB,
                info.maxMemory / MB,
                (double) info.usedMemory / info.maxMemory * 100);
    }
    
    /**
     * 检查是否有足够内存进行操作
     */
    public static boolean hasEnoughMemoryFor(long requiredBytes) {
        MemoryInfo info = checkMemory();
        long availableMemory = info.maxMemory - info.usedMemory;
        return availableMemory > requiredBytes * 2; // 预留2倍空间
    }
    
    /**
     * 估算字符串相似度计算所需内存
     */
    public static long estimateLevenshteinMemory(int length1, int length2) {
        // Levenshtein算法需要 (length1 + 1) * (length2 + 1) * 4 字节的内存
        return (long) (length1 + 1) * (length2 + 1) * 4;
    }
    
    /**
     * 内存信息类
     */
    public static class MemoryInfo {
        public final long totalMemory;
        public final long freeMemory;
        public final long usedMemory;
        public final long maxMemory;
        
        public MemoryInfo(long totalMemory, long freeMemory, long usedMemory, long maxMemory) {
            this.totalMemory = totalMemory;
            this.freeMemory = freeMemory;
            this.usedMemory = usedMemory;
            this.maxMemory = maxMemory;
        }
        
        public double getUsageRatio() {
            return (double) usedMemory / maxMemory;
        }
        
        public boolean isLowMemory() {
            return getUsageRatio() > 0.85;
        }
        
        @Override
        public String toString() {
            return String.format("Memory[used=%dMB, free=%dMB, total=%dMB, max=%dMB, usage=%.1f%%]",
                    usedMemory / MB, freeMemory / MB, totalMemory / MB, maxMemory / MB,
                    getUsageRatio() * 100);
        }
    }
}
