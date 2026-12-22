package com.molfusion.modules.asset.visualization;

import com.molfusion.common.redis.RedisCacheHelper;
import com.molfusion.modules.asset.query.MoleculeQueries;
import com.molfusion.modules.asset.vo.DashboardStatsVO;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.TargetMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 大盘统计用例：缓存优先，未命中时读取四张主表计数并聚合分子量区间分布。
 * <p>统计 SQL 归 {@link MoleculeQueries}，缓存读写与故障降级归 {@link RedisCacheHelper}。</p>
 */
@Slf4j
@Service
class DashboardStatsService {

    private static final String REDIS_DASHBOARD_KEY = "dashboard:stats:v5:global";
    private static final long DASHBOARD_CACHE_TTL_HOURS = 2L;

    private final MoleculeQueries molecules;
    private final TargetMapper targetMapper;
    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;
    private final RedisCacheHelper redisCacheHelper;

    public DashboardStatsService(MoleculeQueries molecules, TargetMapper targetMapper, VirusMapper virusMapper,
                                 BacteriaMapper bacteriaMapper, RedisCacheHelper redisCacheHelper) {
        this.molecules = molecules;
        this.targetMapper = targetMapper;
        this.virusMapper = virusMapper;
        this.bacteriaMapper = bacteriaMapper;
        this.redisCacheHelper = redisCacheHelper;
    }

    public DashboardStatsVO getDashboardStats() {
        // 缓存代理先拦截；RedisCacheHelper 读取失败时返回 null，自动回源数据库。
        Object cachedStats = redisCacheHelper.get(REDIS_DASHBOARD_KEY);
        if (cachedStats != null) {
            log.info("命中 Redis 缓存，直接返回大盘数据");
            return (DashboardStatsVO) cachedStats;
        }

        log.info("未命中缓存，触发全库扫表统计...");
        DashboardStatsVO stats = new DashboardStatsVO();
        stats.setTotalMolecules(molecules.count());
        stats.setTotalTargets(targetMapper.selectCount(null));
        stats.setTotalViruses(virusMapper.selectCount(null));
        stats.setTotalBacteria(bacteriaMapper.selectCount(null));
        stats.setMwDistribution(molecules.weightDistribution());

        // 写入失败由 RedisCacheHelper 吞掉，不阻塞大盘响应。
        redisCacheHelper.set(REDIS_DASHBOARD_KEY, stats, DASHBOARD_CACHE_TTL_HOURS, TimeUnit.HOURS);
        return stats;
    }
}
