package com.molfusion.common.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存辅助：连接失败时降级为直查数据库，避免拖垮主流程。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisCacheHelper {

    private final RedisTemplate<String, Object> redisTemplate;

    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Redis GET 失败，跳过缓存: key={}, reason={}", key, e.getMessage());
            return null;
        }
    }

    public List<Object> multiGet(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<Object> values = redisTemplate.opsForValue().multiGet(keys);
            return values != null ? values : Collections.nCopies(keys.size(), null);
        } catch (Exception e) {
            log.warn("Redis MGET 失败，跳过缓存: reason={}", e.getMessage());
            return Collections.nCopies(keys.size(), null);
        }
    }

    public void set(String key, Object value, long ttl, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl, unit);
        } catch (Exception e) {
            log.warn("Redis SET 失败，忽略写入: key={}, reason={}", key, e.getMessage());
        }
    }

    public void multiSetWithExpire(Map<String, Object> entries, Duration ttl) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        try {
            redisTemplate.opsForValue().multiSet(entries);
            redisTemplate.executePipelined(new org.springframework.data.redis.core.SessionCallback<Object>() {
                @Override
                @SuppressWarnings("unchecked")
                public <K, V> Object execute(org.springframework.data.redis.core.RedisOperations<K, V> operations) {
                    for (String key : entries.keySet()) {
                        operations.expire((K) key, ttl);
                    }
                    return null;
                }
            });
        } catch (Exception e) {
            log.warn("Redis MSET 失败，忽略写入: reason={}", e.getMessage());
        }
    }
}
