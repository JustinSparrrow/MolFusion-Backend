package com.molfusion.modules.asset.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.api.MoleculeExportSource;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.persistence.mapper.MoleculeMapper;
import com.molfusion.modules.asset.persistence.po.MoleculePO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 集中处理分子表查询和数据转换。检索与展示使用内部方法，导出只依赖公开接口。 */
@Service
@RequiredArgsConstructor
public class MoleculeQueries implements MoleculeExportSource {
    private final MoleculeMapper mapper;
    private final SearchQueryFactory queries;
    private final MoleculeDataMapper converter;

    private List<MoleculeData> read(LambdaQueryWrapper<MoleculePO> query) {
        return mapper.selectList(query).stream().map(converter::toData).toList();
    }

    public List<MoleculeData> fuzzy(String keyword) {
        return read(queries.fuzzyMoleculeByKeyword(keyword));
    }

    public Page<MoleculeData> precise(PreciseSearchRequest query) {
        Page<MoleculePO> page = mapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()),
                queries.preciseMolecules(query));
        Page<MoleculeData> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(converter::toData).toList());
        return result;
    }

    public List<MoleculeData> byIds(List<Long> ids) {
        return ids.isEmpty() ? List.of() : read(queries.moleculesByIds(ids));
    }

    public List<MoleculeData> previews(List<String> molids) {
        return molids.isEmpty() ? List.of() : read(queries.moleculePreviewsByMolids(molids));
    }

    public long count() {
        return mapper.selectCount(null);
    }

    public Map<String, Long> weightDistribution() {
        Map<String, Long> counts = new HashMap<>();
        for (var bucket : mapper.selectMwRangeCounts()) {
            String range = bucket.range();
            counts.put(range == null || range.equals("null") ? "Unknown" : range, bucket.count());
        }
        return counts;
    }

    public String structureLocation(long id) {
        var row = mapper.selectOne(new LambdaQueryWrapper<MoleculePO>()
                .select(MoleculePO::getStructure3d).eq(MoleculePO::getId, id));
        return row == null ? null : row.getStructure3d();
    }

    @Override
    public MoleculeData findDetail(long id) {
        return converter.toData(mapper.selectById(id));
    }

    @Override
    public List<MoleculeData> findArchiveRows(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return read(new LambdaQueryWrapper<MoleculePO>()
                .select(MoleculePO::getId, MoleculePO::getMolid, MoleculePO::getOldMolid,
                        MoleculePO::getSmiles, MoleculePO::getStandardInchiKey, MoleculePO::getMolWt,
                        MoleculePO::getChemblId, MoleculePO::getPubchemCid, MoleculePO::getSourceDb,
                        MoleculePO::getStructure3d)
                .in(MoleculePO::getId, ids).orderByAsc(MoleculePO::getId));
    }
}
