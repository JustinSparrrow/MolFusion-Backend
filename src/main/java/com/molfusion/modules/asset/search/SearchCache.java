package com.molfusion.modules.asset.search;

import com.molfusion.common.redis.RedisCacheHelper;
import com.molfusion.modules.asset.vo.GlobalSearchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 搜索缓存边界：集中维护缓存键前缀、TTL 与读写方式，避免各用例拼装 Redis 细节。
 * <p>
 * 连接异常时的降级由 {@link RedisCacheHelper} 统一兜底：读失败返回 null（用例回源数据库），
 * 写失败仅记录告警，不影响搜索结果返回。
 */
@Component
@RequiredArgsConstructor
class SearchCache {

    /** 模糊搜索结果缓存前缀（v7）。 */
    static final String FUZZY_KEY_PREFIX = "search:fuzzy:v7:";
    /** 批量实体缓存前缀（v7）。 */
    static final String ASSET_KEY_PREFIX = "asset:entity:v7:";

    /** 模糊结果基础 TTL：30 分钟，另加 0~5 分钟随机抖动防止缓存雪崩。 */
    private static final long FUZZY_TTL_MINUTES = 30;
    private static final int FUZZY_TTL_JITTER_MINUTES = 5;
    /** 批量实体缓存 TTL：7 天。 */
    private static final Duration ASSET_TTL = Duration.ofDays(7);

    private final RedisCacheHelper redisCacheHelper;

    public GlobalSearchVO getFuzzy(String keyword) {
        return (GlobalSearchVO) redisCacheHelper.get(FUZZY_KEY_PREFIX + keyword);
    }

    public void putFuzzy(String keyword, GlobalSearchVO result) {
        // 防止雪崩：缓存 30 分钟 + (0~5分钟随机波动)
        long ttl = FUZZY_TTL_MINUTES + (long) (Math.random() * FUZZY_TTL_JITTER_MINUTES);
        redisCacheHelper.set(FUZZY_KEY_PREFIX + keyword, result, ttl, TimeUnit.MINUTES);
    }

    /** 批量实体缓存键前缀，例如 {@code asset:entity:v7:MOLECULE:}。 */
    public String assetPrefix(String type) {
        return ASSET_KEY_PREFIX + type + ":";
    }

    /** 按请求顺序批量读取实体缓存，未命中位置为 null。 */
    public List<Object> multiGetAssets(String cachePrefix, List<Long> ids) {
        List<String> keys = ids.stream().map(id -> cachePrefix + id).toList();
        return redisCacheHelper.multiGet(keys);
    }

    /** 将数据库回源得到的实体按 {@code cachePrefix + id} 批量写回缓存。 */
    public void putAssets(String cachePrefix, Map<Long, ?> rowsById) {
        Map<String, Object> entries = new HashMap<>();
        rowsById.forEach((id, row) -> entries.put(cachePrefix + id, row));
        redisCacheHelper.multiSetWithExpire(entries, ASSET_TTL);
    }
}
