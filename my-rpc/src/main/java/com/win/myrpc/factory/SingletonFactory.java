package com.win.myrpc.factory;

import java.lang.reflect.Constructor;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 获取单例对象的工厂类
 */
public class SingletonFactory {

    private static final Map<String, Object> singletonMap = new ConcurrentHashMap<>();

    private SingletonFactory() {}
    public static <T> T getInstance(Class<T> clazz) {
        if (clazz == null) {
            throw new IllegalArgumentException("clazz is null!!!");
        }
        String key = clazz.getName();
        return clazz.cast(singletonMap.computeIfAbsent(key, k -> {
            try {
                Constructor<T> constructor = clazz.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            } catch (Exception e) {
                throw new RuntimeException("Failed to create singleton instance for " + clazz.getName(), e);
            }
        }));
    }
}
