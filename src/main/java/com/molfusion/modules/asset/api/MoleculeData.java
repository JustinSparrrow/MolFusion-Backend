package com.molfusion.modules.asset.api;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分子读取快照。字段顺序也是单分子 Excel 的列顺序，不能随数据库重新生成。
 * 结构地址保留原始值，供检索展示和文件下载分别处理。
 */
@Data
public class MoleculeData {
    private Long id;
    private String molid;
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
    private String structure2d;
    private String structure3d;
    private String rawData;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
