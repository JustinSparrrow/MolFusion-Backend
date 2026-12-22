package com.molfusion.modules.asset.search;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.dto.BatchSearchRequest;
import com.molfusion.modules.asset.query.MoleculeQueries;
import com.molfusion.modules.asset.query.SearchQueryFactory;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.TargetMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * UC-1.3 高通量批量查询用例。
 * <p>
 * 先按请求 ID 批量读取 {@link SearchCache}（v3 实体缓存）；未命中的 ID 回源对应主表，
 * 写回缓存后按请求中首次出现的顺序合并返回。结果同时给出命中的 VO 列表与未命中的 ID 差集。
 * 各实体 PO 不继承公共基类，由泛型辅助方法按主体类型处理缓存、回源与 VO 转换。
 */
@Slf4j
@Service
@RequiredArgsConstructor
class BatchSearchUseCase {

    private final MoleculeQueries molecules;
    private final TargetMapper targetMapper;
    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;
    private final AssetConverter assetConverter;
    private final SearchQueryFactory queryFactory;
    private final SearchCache searchCache;

    public Map<String, Object> search(BatchSearchRequest request) {
        List<Long> ids = request.getBatchIds();
        if (ids == null || ids.isEmpty()) throw new BusinessException(400, "批量查询ID不能为空");

        ids = ids.stream().distinct().toList();
        String type = request.getMainEntityType() != null ? request.getMainEntityType().toUpperCase(Locale.ROOT) : "MOLECULE";
        String cachePrefix = searchCache.assetPrefix(type);

        return switch (type) {
            case "TARGET" -> batchSearchByType(ids, cachePrefix, TargetPO::getId,
                    missing -> targetMapper.selectList(queryFactory.targetsByIds(missing)),
                    assetConverter::toTargetVOList);
            case "VIRUS" -> batchSearchByType(ids, cachePrefix, VirusPO::getId,
                    missing -> virusMapper.selectList(queryFactory.virusesByIds(missing)),
                    assetConverter::toVirusVOList);
            case "BACTERIA" -> batchSearchByType(ids, cachePrefix, BacteriaPO::getId,
                    missing -> bacteriaMapper.selectList(queryFactory.bacteriaByIds(missing)),
                    assetConverter::toBacteriaVOList);
            default -> batchSearchByType(ids, cachePrefix, MoleculeData::getId, molecules::byIds,
                    assetConverter::toMoleculeVOList);
        };
    }

    @SuppressWarnings("unchecked")
    private <T> Map<String, Object> batchSearchByType(List<Long> ids, String cachePrefix, Function<T, Long> idOf,
                                                       Function<List<Long>, List<T>> loadMissing,
                                                       Function<List<T>, ? extends List<?>> toViews) {
        List<Object> cachedObjects = searchCache.multiGetAssets(cachePrefix, ids);

        Map<Long, T> byId = new HashMap<>();
        List<Long> missingIds = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Object cached = cachedObjects == null ? null : cachedObjects.get(i);
            if (cached == null) {
                missingIds.add(ids.get(i));
            } else {
                T row = (T) cached;
                byId.put(idOf.apply(row), row);
            }
        }
        log.info("批量查询 [{}], 总请求: {}, Redis命中: {}, DB回源: {}",
                cachePrefix, ids.size(), byId.size(), missingIds.size());

        if (!missingIds.isEmpty()) {
            List<T> rows = loadMissing.apply(missingIds);
            if (!rows.isEmpty()) {
                Map<Long, T> loadedRows = new HashMap<>();
                for (T row : rows) {
                    Long id = idOf.apply(row);
                    byId.put(id, row);
                    loadedRows.put(id, row);
                }
                searchCache.putAssets(cachePrefix, loadedRows);
            }
        }

        // 冷热结果都按请求中首次出现的顺序返回。
        List<T> ordered = ids.stream().map(byId::get).filter(Objects::nonNull).toList();
        List<?> matchedVoList = toViews.apply(ordered);
        List<Long> unmatchedIds = ids.stream().filter(id -> !byId.containsKey(id)).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("matchedList", matchedVoList);
        result.put("unmatchedIds", unmatchedIds);
        result.put("matchedCount", matchedVoList.size());
        result.put("unmatchedCount", unmatchedIds.size());
        return result;
    }
}
