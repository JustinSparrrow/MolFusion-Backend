package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "分子视图对象（与 molecule 表业务字段对齐）")
@Data
public class MoleculeVO {

    @Schema(description = "数据库主键")
    private Long id;

    @Schema(description = "分子业务 ID")
    private String molid;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String oldMolid;
    private String smiles;
    private String canonicalSmiles;
    private String scopeCode;
    private Boolean actsOnBacteria;
    private Boolean actsOnVirus;
    private Boolean actsOnTarget;
    private String matchedBacteriaIds;
    private String matchedBacteriaNames;
    private String matchedVirusIds;
    private String matchedVirusNames;
    private String activityType;
    private String pathogenLabel;
    private String sourceDb;
    private String targetLabel;
    private String standardInchiKey;
    private String chemblId;
    private String parentChemblId;
    private String pubchemCid;
    private String mappingMethod;
    private String molecularFormula;
    private Double molWt;
    private Double exactMolWt;
    private Integer heavyAtomCount;
    private Integer formalCharge;
    private Double molLogp;
    private Double tpsa;
    private Double molMr;
    private Integer numHDonors;
    private Integer numHAcceptors;
    private Integer numRotatableBonds;
    private Integer ringCount;
    private Integer numAromaticRings;
    private Integer numAliphaticRings;
    private Integer numSaturatedRings;
    private Double fractionCsp3;
    private Integer numHeteroatoms;
    private Integer numAmideBonds;
    private Integer numBridgeheadAtoms;
    private Integer numSpiroAtoms;
    private Integer numStereocenters;
    private Integer numDefinedStereocenters;
    private Integer numUnspecifiedStereocenters;
    private Double bertzCt;
    private Double labuteAsa;
    private Double qed;
    private Integer lipinskiViolations;
    private Integer veberViolations;
    private Boolean ruleOfFivePass;
    private String qedLevel;
    private String mwRange;
    private String logpRange;
    private String murckoScaffold;
    private Integer painsAlertCount;
    private String painsAlerts;
    private Integer brenkAlertCount;
    private String brenkAlerts;
    private String propertyError;

    @Schema(description = "2D 结构图 URL（已前缀 app.media-base-url）")
    private String structure2d;

    @Schema(description = "3D SDF 文件 URL（已前缀 app.media-base-url）")
    private String structure3d;

    @Schema(description = "导入原始数据 JSON")
    private String rawData;

    @Schema(description = "关联靶点（精确搜索回填）")
    private List<TargetVO> targets;

    @Schema(description = "关联病毒（精确搜索回填）")
    private List<VirusVO> viruses;

    @Schema(description = "关联细菌（精确搜索回填）")
    private List<BacteriaVO> bacteria;
}
