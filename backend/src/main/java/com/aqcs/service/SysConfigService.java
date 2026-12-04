package com.aqcs.service;

import com.aqcs.entity.SysConfig;
import com.aqcs.mapper.SysConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 系统参数服务。规则参数全部可在“参数配置”页面调整，无需改代码。
 */
@Service
@RequiredArgsConstructor
public class SysConfigService {

    private final SysConfigMapper configMapper;
    private final Map<String, String> localCache = new ConcurrentHashMap<>();

    /** 默认参数，首次启动时写入 */
    public static final Map<String, String> DEFAULTS = Map.ofEntries(
            Map.entry("validity.max.days", "7"),
            Map.entry("validity.min.days", "1"),
            Map.entry("validity.km.per.day", "500"),
            Map.entry("arrival.report.hours", "24"),
            Map.entry("isolation.common.days", "7"),
            Map.entry("isolation.breeding.days", "30"),
            Map.entry("threatened.area.blocked", "false"),
            Map.entry("cert.no.prefix.animalA", "动物A"),
            Map.entry("cert.no.prefix.animalB", "动物B")
    );

    public String get(String key) {
        String cached = localCache.get(key);
        if (cached != null) {
            return cached;
        }
        SysConfig cfg = configMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key));
        String value = cfg == null ? DEFAULTS.get(key) : cfg.getConfigValue();
        if (value != null) {
            localCache.put(key, value);
        }
        return value;
    }

    public int getInt(String key) {
        String v = get(key);
        return v == null ? 0 : Integer.parseInt(v.trim());
    }

    public boolean getBool(String key) {
        return Boolean.parseBoolean(get(key));
    }

    public void set(String key, String value) {
        SysConfig cfg = configMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key));
        if (cfg == null) {
            cfg = new SysConfig();
            cfg.setConfigKey(key);
            cfg.setConfigValue(value);
            configMapper.insert(cfg);
        } else {
            cfg.setConfigValue(value);
            configMapper.updateById(cfg);
        }
        localCache.put(key, value);
    }
}
