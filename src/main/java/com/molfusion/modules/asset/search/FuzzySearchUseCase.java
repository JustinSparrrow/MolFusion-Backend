package com.molfusion.modules.asset.search;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.query.MoleculeQueries;
import com.molfusion.modules.asset.query.SearchKeywordClassifier;
import com.molfusion.modules.asset.query.SearchQueryFactory;
import com.molfusion.modules.asset.vo.GlobalSearchVO;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.TargetMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * UC-1.1 首页全局模糊搜索用例。
 * <p>
 * 先读关键词缓存；未命中时按 {@link SearchKeywordClassifier} 的启发式结果路由：
 * 明确为分子/靶点编号时只查单表，其余关键词在搜索线程池中并发查询四类实体。
 * 缓存键与 TTL 由 {@link SearchCache} 负责，查询条件由 {@link SearchQueryFactory} 构造。
 */
@Slf4j
@Service
class FuzzySearchUseCase {

    private final MoleculeQueries molecules;
    private final TargetMapper targetMapper;
    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;
    private final AssetConverter assetConverter;
    private final SearchQueryFactory queryFactory;
    private final SearchCache searchCache;
    private final Executor searchThreadPool;

    public FuzzySearchUseCase(MoleculeQueries molecules, TargetMapper targetMapper, VirusMapper virusMapper,
                              BacteriaMapper bacteriaMapper, AssetConverter assetConverter,
                              SearchQueryFactory queryFactory, SearchCache searchCache,
                              @Qualifier("searchThreadPool") Executor searchThreadPool) {
        this.molecules = molecules;
        this.targetMapper = targetMapper;
        this.virusMapper = virusMapper;
        this.bacteriaMapper = bacteriaMapper;
        this.assetConverter = assetConverter;
        this.queryFactory = queryFactory;
        this.searchCache = searchCache;
        this.searchThreadPool = searchThreadPool;
    }

    public GlobalSearchVO search(String keyword) {
        GlobalSearchVO resultVO = new GlobalSearchVO();
        if (!StringUtils.hasText(keyword)) return resultVO;
        String kw = keyword.trim();

        GlobalSearchVO cached = searchCache.getFuzzy(kw);
        if (cached != null) {
            log.info("命中模糊搜索缓存: [{}]", kw);
            return cached;
        }

        log.info("未命中缓存，触发并发计算: [{}]", kw);
        SearchKeywordClassifier.EntityType predicted = SearchKeywordClassifier.predictType(kw);
        if (predicted == SearchKeywordClassifier.EntityType.MOLECULE) {
            List<MoleculeData> rows = molecules.fuzzy(kw);
            resultVO.setMolecules(assetConverter.toMoleculeVOList(rows));
            searchCache.putFuzzy(kw, resultVO);
            return resultVO;
        }
        if (predicted == SearchKeywordClassifier.EntityType.TARGET) {
            List<TargetPO> poList = targetMapper.selectList(queryFactory.fuzzyTargetByUniprotId(kw));
            resultVO.setTargets(assetConverter.toTargetVOList(poList));
            searchCache.putFuzzy(kw, resultVO);
            return resultVO;
        }

        // 并发执行
        CompletableFuture<List<MoleculeData>> molTask = CompletableFuture.supplyAsync(
                () -> molecules.fuzzy(kw), searchThreadPool);
        CompletableFuture<List<TargetPO>> targetTask = CompletableFuture.supplyAsync(
                () -> targetMapper.selectList(queryFactory.fuzzyTargetsByKeyword(kw)), searchThreadPool);
        CompletableFuture<List<VirusPO>> virusTask = CompletableFuture.supplyAsync(
                () -> virusMapper.selectList(queryFactory.fuzzyVirusesByKeyword(kw)), searchThreadPool);
        CompletableFuture<List<BacteriaPO>> bacteriaTask = CompletableFuture.supplyAsync(
                () -> bacteriaMapper.selectList(queryFactory.fuzzyBacteriaByKeyword(kw)), searchThreadPool);

        try {
            CompletableFuture.allOf(molTask, targetTask, virusTask, bacteriaTask).join();
            resultVO.setMolecules(assetConverter.toMoleculeVOList(molTask.get()));
            resultVO.setTargets(assetConverter.toTargetVOList(targetTask.get()));
            resultVO.setViruses(assetConverter.toVirusVOList(virusTask.get()));
            resultVO.setBacteria(assetConverter.toBacteriaVOList(bacteriaTask.get()));

            searchCache.putFuzzy(kw, resultVO);
        } catch (Exception e) {
            throw new BusinessException(500, "并行搜索失败");
        }
        return resultVO;
    }
}
