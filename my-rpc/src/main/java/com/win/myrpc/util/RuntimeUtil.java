package com.win.myrpc.util;

/**
 * 简洁版Runtime工具类
 */
public class RuntimeUtil {
    
    /**
     * 获取CPU核心数
     * 常用策略：IO密集型应用通常使用 2 * CPU核心数
     */
    public static int cpus() {
        int processors = Runtime.getRuntime().availableProcessors();
        
        // 根据实际业务调整
        if (processors <= 0) {
            return 1;
        } else if (processors == 1) {
            return 2;  // 单核CPU，最小设置为2
        } else if (processors <= 4) {
            return processors * 2;  // 小核心数翻倍
        } else if (processors <= 16) {
            return processors + (processors / 2);  // 中等核心数+50%
        } else {
            return Math.min(processors + 8, 64);  // 大核心数限制最大64
        }
    }
    
    /**
     * 获取原始CPU核心数
     */
    public static int rawCpus() {
        return Runtime.getRuntime().availableProcessors();
    }
}