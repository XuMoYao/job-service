package com.xmy.job.core.service;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class DynamicConfigReader {

    private final Environment environment;

    public DynamicConfigReader(Environment environment) {
        this.environment = environment;
    }

    // ---------------------- 字符串 ----------------------

    /** 取字符串，不存在返回 null */
    public String getString(String key) {
        return environment.getProperty(key);
    }

    /** 取字符串，不存在返回默认值 */
    public String getString(String key, String defaultValue) {
        return environment.getProperty(key, defaultValue);
    }

    /** 取字符串，不存在则抛出异常（用于必填配置） */
    public String getRequiredString(String key) {
        return environment.getRequiredProperty(key);
    }

    // ---------------------- 基本类型 ----------------------

    public int getInt(String key, int defaultValue) {
        return environment.getProperty(key, Integer.class, defaultValue);
    }

    public long getLong(String key, long defaultValue) {
        return environment.getProperty(key, Long.class, defaultValue);
    }

    public double getDouble(String key, double defaultValue) {
        return environment.getProperty(key, Double.class, defaultValue);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return environment.getProperty(key, Boolean.class, defaultValue);
    }

    // ---------------------- 泛型 / 集合 ----------------------

    /** 取指定类型的值，不存在返回 null；类型转换由 Spring 完成（如 Duration、枚举等） */
    public <T> T get(String key, Class<T> type) {
        return environment.getProperty(key, type);
    }

    /** 取指定类型的值，不存在返回默认值 */
    public <T> T get(String key, Class<T> type, T defaultValue) {
        return environment.getProperty(key, type, defaultValue);
    }

    /** 取逗号分隔的列表，如 "a,b,c" 或 yaml 列表；不存在返回空列表 */
    public List<String> getList(String key) {
        String[] values = environment.getProperty(key, String[].class);
        return values == null ? Collections.emptyList() : List.of(values);
    }

    public <T> List<T> getObjectList(String key, Class<T> elementType) {
        return Binder.get(environment)
                .bind(key, Bindable.listOf(elementType))
                .orElse(Collections.emptyList());
    }

    /**
     * 按前缀取一组配置，返回 key -> value 的 Map。
     * 例如前缀 "job.notify" 会得到 enabled、to-address 等（key 不含前缀）。
     */
    public Map<String, String> getByPrefix(String prefix) {
        return Binder.get(environment)
                .bind(prefix, Bindable.mapOf(String.class, String.class))
                .orElse(Collections.emptyMap());
    }


    /** 是否存在该配置项 */
    public boolean contains(String key) {
        return environment.containsProperty(key);
    }
}
