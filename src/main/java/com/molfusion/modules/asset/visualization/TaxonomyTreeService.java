package com.molfusion.modules.asset.visualization;

import com.molfusion.modules.asset.vo.TaxonomyNodeVO;
import com.molfusion.modules.asset.persistence.mapper.BacteriaMapper;
import com.molfusion.modules.asset.persistence.mapper.VirusMapper;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 分类树用例：读取病毒与细菌，装配“病毒界 + 细菌界（按 category 分组）”两棵子树。
 * <p>只产出导览所需的节点标识、实体主键与展示名，不扩张为完整分类学系统。</p>
 */
@Service
class TaxonomyTreeService {

    private static final String VIRUS_ROOT_ID = "VIRUS_ROOT";
    private static final String BACTERIA_ROOT_ID = "BACTERIA_ROOT";
    private static final String DEFAULT_BACTERIA_GROUP = "其他菌群";

    private final VirusMapper virusMapper;
    private final BacteriaMapper bacteriaMapper;

    public TaxonomyTreeService(VirusMapper virusMapper, BacteriaMapper bacteriaMapper) {
        this.virusMapper = virusMapper;
        this.bacteriaMapper = bacteriaMapper;
    }

    public List<TaxonomyNodeVO> getTaxonomyTree() {
        List<TaxonomyNodeVO> rootNodes = new ArrayList<>();
        rootNodes.add(virusBranch());
        rootNodes.add(bacteriaBranch());
        return rootNodes;
    }

    private TaxonomyNodeVO virusBranch() {
        TaxonomyNodeVO virusRoot = branch(VIRUS_ROOT_ID, "病毒 (Virus)");
        List<VirusPO> viruses = virusMapper.selectList(null);
        List<TaxonomyNodeVO> virusLeaves = viruses.stream()
                .map(v -> leaf("VIRUS_" + v.getMolid(), v.getId(), v.getName(), v.getNameZh()))
                .collect(Collectors.toList());
        virusRoot.setChildren(virusLeaves);
        return virusRoot;
    }

    private TaxonomyNodeVO bacteriaBranch() {
        TaxonomyNodeVO bacteriaRoot = branch(BACTERIA_ROOT_ID, "细菌 (Bacteria)");
        List<BacteriaPO> bacteriaList = bacteriaMapper.selectList(null);
        // 按 category（如革兰氏阳性菌、阴性菌）分组；缺失或空白归入“其他菌群”。
        Map<String, List<BacteriaPO>> bacteriaGrouped = bacteriaList.stream()
                .collect(Collectors.groupingBy(b -> StringUtils.hasText(b.getCategory()) ? b.getCategory() : DEFAULT_BACTERIA_GROUP));

        for (Map.Entry<String, List<BacteriaPO>> entry : bacteriaGrouped.entrySet()) {
            TaxonomyNodeVO classNode = branch("CLASS_" + entry.getKey(), entry.getKey());
            List<TaxonomyNodeVO> leaves = entry.getValue().stream()
                    .map(b -> leaf("BAC_" + b.getMolid(), b.getId(), b.getName(), b.getNameZh()))
                    .collect(Collectors.toList());
            classNode.setChildren(leaves);
            bacteriaRoot.getChildren().add(classNode);
        }
        return bacteriaRoot;
    }

    private static TaxonomyNodeVO branch(String id, String label) {
        TaxonomyNodeVO node = new TaxonomyNodeVO();
        node.setId(id);
        node.setLabel(label);
        node.setIsLeaf(false);
        return node;
    }

    private static TaxonomyNodeVO leaf(String id, Long entityId, String name, String nameZh) {
        TaxonomyNodeVO leaf = new TaxonomyNodeVO();
        leaf.setId(id);
        leaf.setEntityId(entityId);
        leaf.setLabel(StringUtils.hasText(nameZh) ? name + " (" + nameZh + ")" : name);
        leaf.setIsLeaf(true);
        return leaf;
    }
}
