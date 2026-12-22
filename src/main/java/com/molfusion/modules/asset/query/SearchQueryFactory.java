package com.molfusion.modules.asset.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.InteractionPO;
import com.molfusion.modules.asset.persistence.po.MoleculePO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 搜索查询条件构造器：模糊、精确、批量查询以及关联加载所用的 MyBatis-Plus 条件均在此集中构建，
 * 使用例不再直接拼装 Wrapper。LIKE 参数统一经 {@link #literal(String)} 转义，过滤口径保持不变。
 */
@Component
public class SearchQueryFactory {

    // =========================================================================
    // UC-1.1 模糊搜索
    // =========================================================================

    /** 分子关键词条件：业务编号/InChIKey 等走等值匹配，其余走编号模糊 + SMILES 二进制片段匹配。 */
    LambdaQueryWrapper<MoleculePO> fuzzyMoleculeByKeyword(String keyword) {
        LambdaQueryWrapper<MoleculePO> query = new LambdaQueryWrapper<>();
        moleculeKeyword(query, keyword);
        return query.orderByAsc(MoleculePO::getId).last("LIMIT 12");
    }

    /** 启发式判定为 UniProt 编号时，仅按靶点 UniProt 精确匹配。 */
    public LambdaQueryWrapper<TargetPO> fuzzyTargetByUniprotId(String keyword) {
        return new LambdaQueryWrapper<TargetPO>().eq(TargetPO::getUniprotId, keyword).last("LIMIT 5");
    }

    public LambdaQueryWrapper<TargetPO> fuzzyTargetsByKeyword(String keyword) {
        String term = literal(keyword);
        return new LambdaQueryWrapper<TargetPO>()
                .like(TargetPO::getMolid, term)
                .or().like(TargetPO::getName, term)
                .or().like(TargetPO::getUniprotId, term)
                .last("LIMIT 12");
    }

    public LambdaQueryWrapper<VirusPO> fuzzyVirusesByKeyword(String keyword) {
        String term = literal(keyword);
        return new LambdaQueryWrapper<VirusPO>()
                .like(VirusPO::getMolid, term)
                .or().like(VirusPO::getName, term)
                .or().like(VirusPO::getNameZh, term)
                .last("LIMIT 12");
    }

    public LambdaQueryWrapper<BacteriaPO> fuzzyBacteriaByKeyword(String keyword) {
        String term = literal(keyword);
        return new LambdaQueryWrapper<BacteriaPO>()
                .like(BacteriaPO::getMolid, term)
                .or().like(BacteriaPO::getName, term)
                .or().like(BacteriaPO::getNameZh, term)
                .or().like(BacteriaPO::getCategory, term)
                .last("LIMIT 12");
    }

    // =========================================================================
    // UC-1.2 精确搜索
    // =========================================================================

    LambdaQueryWrapper<MoleculePO> preciseMolecules(PreciseSearchRequest query) {
        LambdaQueryWrapper<MoleculePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(query.getEntityId() != null, MoleculePO::getId, query.getEntityId()).orderByAsc(MoleculePO::getId);
        if (query.getMinMw() != null) wrapper.ge(MoleculePO::getMolWt, query.getMinMw());
        if (query.getMaxMw() != null) wrapper.le(MoleculePO::getMolWt, query.getMaxMw());
        wrapper.ge(query.getMinLogP() != null, MoleculePO::getMolLogp, query.getMinLogP());
        wrapper.le(query.getMaxLogP() != null, MoleculePO::getMolLogp, query.getMaxLogP());
        if (StringUtils.hasText(query.getInchiKey())) wrapper.eq(MoleculePO::getStandardInchiKey, query.getInchiKey());
        if (StringUtils.hasText(query.getChemblId())) wrapper.eq(MoleculePO::getChemblId, query.getChemblId());
        if (StringUtils.hasText(query.getPubchemId())) wrapper.eq(MoleculePO::getPubchemCid, query.getPubchemId());
        if (StringUtils.hasText(query.getKeyword())) {
            moleculeKeyword(wrapper, query.getKeyword().trim());
        }
        if (StringUtils.hasText(query.getName())) {
            String name = literal(query.getName());
            wrapper.and(w -> w.like(MoleculePO::getMolid, name)
                    .or().like(MoleculePO::getTargetLabel, name)
                    .or().like(MoleculePO::getPathogenLabel, name));
        }
        return wrapper;
    }

    public LambdaQueryWrapper<TargetPO> preciseTargets(PreciseSearchRequest query) {
        return new LambdaQueryWrapper<TargetPO>()
                .eq(query.getEntityId() != null, TargetPO::getId, query.getEntityId())
                .eq(StringUtils.hasText(query.getExternalId()), TargetPO::getUniprotId, query.getExternalId())
                .like(StringUtils.hasText(query.getName()), TargetPO::getName, literal(query.getName()))
                .and(StringUtils.hasText(query.getKeyword()), w -> w.like(TargetPO::getMolid, literal(query.getKeyword()))
                        .or().like(TargetPO::getName, literal(query.getKeyword()))
                        .or().like(TargetPO::getUniprotId, literal(query.getKeyword())))
                .orderByAsc(TargetPO::getId);
    }

    public LambdaQueryWrapper<VirusPO> preciseViruses(PreciseSearchRequest query) {
        return new LambdaQueryWrapper<VirusPO>()
                .eq(query.getEntityId() != null, VirusPO::getId, query.getEntityId())
                .and(StringUtils.hasText(query.getName()), w -> w.like(VirusPO::getName, literal(query.getName()))
                        .or().like(VirusPO::getNameZh, literal(query.getName())))
                .and(StringUtils.hasText(query.getKeyword()), w -> w.like(VirusPO::getMolid, literal(query.getKeyword()))
                        .or().like(VirusPO::getName, literal(query.getKeyword()))
                        .or().like(VirusPO::getNameZh, literal(query.getKeyword())))
                .orderByAsc(VirusPO::getId);
    }

    public LambdaQueryWrapper<BacteriaPO> preciseBacteria(PreciseSearchRequest query) {
        return new LambdaQueryWrapper<BacteriaPO>()
                .eq(query.getEntityId() != null, BacteriaPO::getId, query.getEntityId())
                .and(StringUtils.hasText(query.getName()), w -> w.like(BacteriaPO::getName, literal(query.getName()))
                        .or().like(BacteriaPO::getNameZh, literal(query.getName())))
                .and(StringUtils.hasText(query.getKeyword()), w -> w.like(BacteriaPO::getMolid, literal(query.getKeyword()))
                        .or().like(BacteriaPO::getName, literal(query.getKeyword()))
                        .or().like(BacteriaPO::getNameZh, literal(query.getKeyword()))
                        .or().like(BacteriaPO::getCategory, literal(query.getKeyword())))
                .orderByAsc(BacteriaPO::getId);
    }

    // =========================================================================
    // UC-1.3 批量回源
    // =========================================================================

    LambdaQueryWrapper<MoleculePO> moleculesByIds(List<Long> ids) {
        return new LambdaQueryWrapper<MoleculePO>().in(MoleculePO::getId, ids);
    }

    public LambdaQueryWrapper<TargetPO> targetsByIds(List<Long> ids) {
        return new LambdaQueryWrapper<TargetPO>().in(TargetPO::getId, ids);
    }

    public LambdaQueryWrapper<VirusPO> virusesByIds(List<Long> ids) {
        return new LambdaQueryWrapper<VirusPO>().in(VirusPO::getId, ids);
    }

    public LambdaQueryWrapper<BacteriaPO> bacteriaByIds(List<Long> ids) {
        return new LambdaQueryWrapper<BacteriaPO>().in(BacteriaPO::getId, ids);
    }

    // =========================================================================
    // 精确搜索的关联回填
    // =========================================================================

    public LambdaQueryWrapper<InteractionPO> interactionsByMoleculeMolids(List<String> molids) {
        return new LambdaQueryWrapper<InteractionPO>().in(InteractionPO::getMoleculeMolid, molids);
    }

    /** 靶点/病毒/细菌主体回填分子预览时只取必要列，避免整行加载。 */
    LambdaQueryWrapper<MoleculePO> moleculePreviewsByMolids(List<String> molids) {
        return new LambdaQueryWrapper<MoleculePO>()
                .select(MoleculePO::getId, MoleculePO::getMolid, MoleculePO::getMolecularFormula,
                        MoleculePO::getStandardInchiKey, MoleculePO::getStructure2d)
                .in(MoleculePO::getMolid, molids);
    }

    public LambdaQueryWrapper<TargetPO> targetsByMolids(List<String> molids) {
        return new LambdaQueryWrapper<TargetPO>().in(TargetPO::getMolid, molids);
    }

    public LambdaQueryWrapper<VirusPO> virusesByMolids(List<String> molids) {
        return new LambdaQueryWrapper<VirusPO>().in(VirusPO::getMolid, molids);
    }

    public LambdaQueryWrapper<BacteriaPO> bacteriaByMolids(List<String> molids) {
        return new LambdaQueryWrapper<BacteriaPO>().in(BacteriaPO::getMolid, molids);
    }

    // =========================================================================
    // 共用条件
    // =========================================================================

    /** 转义 LIKE 通配符（反斜杠、百分号、下划线），防止关键词被当作通配模式。 */
    public static String literal(String text) {
        return text == null ? null : text.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static void moleculeKeyword(LambdaQueryWrapper<MoleculePO> query, String keyword) {
        if (SearchKeywordClassifier.isMoleculeId(keyword)) {
            query.and(w -> w.eq(MoleculePO::getMolid, keyword).or().eq(MoleculePO::getOldMolid, keyword)
                    .or().eq(MoleculePO::getChemblId, keyword).or().eq(MoleculePO::getStandardInchiKey, keyword));
            return;
        }
        String term = literal(keyword);
        query.and(w -> w.like(MoleculePO::getMolid, term).or().like(MoleculePO::getOldMolid, term)
                .or().like(MoleculePO::getChemblId, term).or().eq(MoleculePO::getPubchemCid, keyword)
                .or().apply("LOCATE(CAST({0} AS BINARY), CAST(smiles AS BINARY)) > 0", keyword)
                .or().apply("LOCATE(CAST({0} AS BINARY), CAST(canonical_smiles AS BINARY)) > 0", keyword));
    }
}
