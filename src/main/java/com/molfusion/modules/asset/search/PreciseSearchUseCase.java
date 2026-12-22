package com.molfusion.modules.asset.search;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.query.MoleculeQueries;
import com.molfusion.modules.asset.query.SearchQueryFactory;
import com.molfusion.modules.asset.vo.BacteriaVO;
import com.molfusion.modules.asset.vo.MoleculeVO;
import com.molfusion.modules.asset.vo.TargetVO;
import com.molfusion.modules.asset.vo.VirusVO;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.TargetMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * UC-1.2 全实体精确搜索用例。
 * <p>
 * 根据主体实体类型分页查询对应主表（筛选条件由 {@link SearchQueryFactory} 构造），
 * 空页保留分页元数据；非空页交由 {@link RelatedAssetAssembler} 转换 VO 并回填关联生态。
 */
@Service
@RequiredArgsConstructor
class PreciseSearchUseCase {

    private final MoleculeQueries molecules;
    private final TargetMapper targetMapper;
    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;
    private final SearchQueryFactory queryFactory;
    private final RelatedAssetAssembler relatedAssetAssembler;

    public Page<?> search(PreciseSearchRequest query) {
        String type = query.getMainEntityType() != null ? query.getMainEntityType().toUpperCase(Locale.ROOT) : "MOLECULE";
        return switch (type) {
            case "MOLECULE" -> searchMoleculeCentered(query);
            case "TARGET" -> searchTargetCentered(query);
            case "VIRUS" -> searchVirusCentered(query);
            case "BACTERIA" -> searchBacteriaCentered(query);
            default -> throw new BusinessException(400, "不支持的主体实体类型");
        };
    }

    // --- 场景 A: 以分子为中心 ---
    private Page<MoleculeVO> searchMoleculeCentered(PreciseSearchRequest query) {
        Page<MoleculeData> molPage = molecules.precise(query);
        Page<MoleculeVO> resultPage = new Page<>(molPage.getCurrent(), molPage.getSize(), molPage.getTotal());
        if (molPage.getRecords().isEmpty()) return resultPage;

        resultPage.setRecords(relatedAssetAssembler.assembleMolecules(molPage.getRecords()));
        return resultPage;
    }

    // --- 场景 B: 以靶点为中心 ---
    private Page<TargetVO> searchTargetCentered(PreciseSearchRequest query) {
        Page<TargetPO> targetPage = targetMapper.selectPage(requestedPage(query), queryFactory.preciseTargets(query));
        Page<TargetVO> resultPage = new Page<>(targetPage.getCurrent(), targetPage.getSize(), targetPage.getTotal());
        if (targetPage.getRecords().isEmpty()) return resultPage;

        resultPage.setRecords(relatedAssetAssembler.assembleTargets(targetPage.getRecords()));
        return resultPage;
    }

    // --- 场景 C: 以病毒为中心 ---
    private Page<VirusVO> searchVirusCentered(PreciseSearchRequest query) {
        Page<VirusPO> virusPage = virusMapper.selectPage(requestedPage(query), queryFactory.preciseViruses(query));
        Page<VirusVO> resultPage = new Page<>(virusPage.getCurrent(), virusPage.getSize(), virusPage.getTotal());
        if (virusPage.getRecords().isEmpty()) return resultPage;

        resultPage.setRecords(relatedAssetAssembler.assembleViruses(virusPage.getRecords()));
        return resultPage;
    }

    // --- 场景 D：以细菌为中心 ---
    private Page<BacteriaVO> searchBacteriaCentered(PreciseSearchRequest query) {
        Page<BacteriaPO> bacteriaPage = bacteriaMapper.selectPage(requestedPage(query), queryFactory.preciseBacteria(query));
        Page<BacteriaVO> resultPage = new Page<>(bacteriaPage.getCurrent(), bacteriaPage.getSize(), bacteriaPage.getTotal());
        if (bacteriaPage.getRecords().isEmpty()) return resultPage;

        resultPage.setRecords(relatedAssetAssembler.assembleBacteria(bacteriaPage.getRecords()));
        return resultPage;
    }

    private static <T> Page<T> requestedPage(PreciseSearchRequest query) {
        return new Page<>(query.getPageNum(), query.getPageSize());
    }
}
