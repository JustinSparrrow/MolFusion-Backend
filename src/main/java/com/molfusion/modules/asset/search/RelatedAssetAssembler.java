package com.molfusion.modules.asset.search;

import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.query.MoleculeQueries;
import com.molfusion.modules.asset.query.SearchQueryFactory;
import com.molfusion.modules.asset.vo.BacteriaVO;
import com.molfusion.modules.asset.vo.MoleculeVO;
import com.molfusion.modules.asset.vo.TargetVO;
import com.molfusion.modules.asset.vo.VirusVO;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.InteractionMapper;
import com.molfusion.modules.asset.persistence.mapper.TargetMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.InteractionPO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 关联装配：把精确搜索命中的主体 PO 转换为 VO，并回填其生态关联。
 * <ul>
 *   <li>以分子为主体：按 interaction 关系回填 targets / viruses / bacteria；</li>
 *   <li>以靶点/病毒/细菌为主体：批量加载前 12 条关联分子预览及关联总数。</li>
 * </ul>
 * 关联查询按页内主语批量执行，避免 N+1。
 */
@Component
@RequiredArgsConstructor
class RelatedAssetAssembler {

    private final MoleculeQueries molecules;
    private final TargetMapper targetMapper;
    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;
    private final InteractionMapper interactionMapper;
    private final AssetConverter assetConverter;
    private final SearchQueryFactory queryFactory;

    /** 分子主体：转换当前页分子，并回填关联的靶点、病毒、细菌（去重且保持关系查询顺序）。 */
    public List<MoleculeVO> assembleMolecules(List<MoleculeData> records) {
        List<String> molids = records.stream().map(MoleculeData::getMolid).filter(StringUtils::hasText).collect(Collectors.toList());
        List<InteractionPO> relations = molids.isEmpty() ? List.of()
                : interactionMapper.selectList(queryFactory.interactionsByMoleculeMolids(molids));

        Map<String, TargetVO> targetVoMap = loadTargetVoMap(relations.stream().map(InteractionPO::getTargetMolid).collect(Collectors.toSet()));
        Map<String, VirusVO> virusVoMap = loadVirusVoMap(relations.stream().map(InteractionPO::getVirusMolid).collect(Collectors.toSet()));
        Map<String, BacteriaVO> bacteriaVoMap = loadBacteriaVoMap(relations.stream().map(InteractionPO::getBacteriaMolid).collect(Collectors.toSet()));

        List<MoleculeVO> voList = assetConverter.toMoleculeVOList(records);
        for (MoleculeVO vo : voList) {
            List<TargetVO> relatedTargets = relations.stream()
                    .filter(r -> Objects.equals(r.getMoleculeMolid(), vo.getMolid()) && StringUtils.hasText(r.getTargetMolid()))
                    .map(r -> targetVoMap.get(r.getTargetMolid()))
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            vo.setTargets(relatedTargets);
            vo.setViruses(relations.stream()
                    .filter(r -> Objects.equals(r.getMoleculeMolid(), vo.getMolid()) && StringUtils.hasText(r.getVirusMolid()))
                    .map(r -> virusVoMap.get(r.getVirusMolid()))
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList()));
            vo.setBacteria(relations.stream()
                    .filter(r -> Objects.equals(r.getMoleculeMolid(), vo.getMolid()) && StringUtils.hasText(r.getBacteriaMolid()))
                    .map(r -> bacteriaVoMap.get(r.getBacteriaMolid()))
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList()));
        }
        return voList;
    }

    /** 靶点主体：转换当前页靶点，并回填关联分子预览与总数。 */
    public List<TargetVO> assembleTargets(List<TargetPO> records) {
        List<TargetVO> voList = assetConverter.toTargetVOList(records);
        attachPreviews("TARGET", voList, TargetVO::getMolid, TargetVO::setMolecules, TargetVO::setRelatedMoleculeCount);
        return voList;
    }

    /** 病毒主体：转换当前页病毒，并回填关联分子预览与总数。 */
    public List<VirusVO> assembleViruses(List<VirusPO> records) {
        List<VirusVO> voList = assetConverter.toVirusVOList(records);
        attachPreviews("VIRUS", voList, VirusVO::getMolid, VirusVO::setMolecules, VirusVO::setRelatedMoleculeCount);
        return voList;
    }

    /** 细菌主体：转换当前页细菌，并回填关联分子预览与总数。 */
    public List<BacteriaVO> assembleBacteria(List<BacteriaPO> records) {
        List<BacteriaVO> voList = assetConverter.toBacteriaVOList(records);
        attachPreviews("BACTERIA", voList, BacteriaVO::getMolid, BacteriaVO::setMolecules, BacteriaVO::setRelatedMoleculeCount);
        return voList;
    }

    private <T> void attachPreviews(String type, List<T> owners, Function<T, String> key,
                                    BiConsumer<T, List<MoleculeVO>> setRows, BiConsumer<T, Long> setCount) {
        var rows = interactionMapper.previews(type, owners.stream().map(key).toList());
        var grouped = rows.stream().collect(Collectors.groupingBy(InteractionMapper.Preview::ownerId));
        var previews = loadMoleculeVoMap(rows.stream().map(InteractionMapper.Preview::moleculeId).toList());
        for (T owner : owners) {
            var preview = grouped.getOrDefault(key.apply(owner), List.of());
            setCount.accept(owner, preview.isEmpty() ? 0L : preview.get(0).total());
            setRows.accept(owner, preview.stream().map(row -> previews.get(row.moleculeId())).filter(Objects::nonNull).toList());
        }
    }

    private Map<String, MoleculeVO> loadMoleculeVoMap(Collection<String> molids) {
        List<String> ids = cleanIds(molids);
        if (ids.isEmpty()) return new HashMap<>();
        return assetConverter.toMoleculeVOList(molecules.previews(ids))
                .stream().collect(Collectors.toMap(MoleculeVO::getMolid, m -> m, (left, right) -> left));
    }

    private Map<String, TargetVO> loadTargetVoMap(Collection<String> molids) {
        List<String> ids = cleanIds(molids);
        if (ids.isEmpty()) return new HashMap<>();
        return assetConverter.toTargetVOList(targetMapper.selectList(queryFactory.targetsByMolids(ids)))
                .stream().collect(Collectors.toMap(TargetVO::getMolid, t -> t, (left, right) -> left));
    }

    private Map<String, VirusVO> loadVirusVoMap(Collection<String> molids) {
        List<String> ids = cleanIds(molids);
        if (ids.isEmpty()) return new HashMap<>();
        return assetConverter.toVirusVOList(virusMapper.selectList(queryFactory.virusesByMolids(ids)))
                .stream().collect(Collectors.toMap(VirusVO::getMolid, v -> v, (left, right) -> left));
    }

    private Map<String, BacteriaVO> loadBacteriaVoMap(Collection<String> molids) {
        List<String> ids = cleanIds(molids);
        if (ids.isEmpty()) return new HashMap<>();
        return assetConverter.toBacteriaVOList(bacteriaMapper.selectList(queryFactory.bacteriaByMolids(ids)))
                .stream().collect(Collectors.toMap(BacteriaVO::getMolid, b -> b, (left, right) -> left));
    }

    private List<String> cleanIds(Collection<String> ids) {
        if (ids == null) return List.of();
        return ids.stream().filter(StringUtils::hasText).distinct().collect(Collectors.toList());
    }
}
