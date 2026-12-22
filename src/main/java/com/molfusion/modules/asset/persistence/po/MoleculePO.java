package com.molfusion.modules.asset.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * molecule 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("molecule")
public class MoleculePO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("molid")
    private String molid;

    @TableField("old_molid")
    private String oldMolid;

    @TableField("smiles")
    private String smiles;

    @TableField("canonical_smiles")
    private String canonicalSmiles;

    @TableField("scope_code")
    private String scopeCode;

    @TableField("acts_on_bacteria")
    private Boolean actsOnBacteria;

    @TableField("acts_on_virus")
    private Boolean actsOnVirus;

    @TableField("acts_on_target")
    private Boolean actsOnTarget;

    @TableField("matched_bacteria_ids")
    private String matchedBacteriaIds;

    @TableField("matched_bacteria_names")
    private String matchedBacteriaNames;

    @TableField("matched_virus_ids")
    private String matchedVirusIds;

    @TableField("matched_virus_names")
    private String matchedVirusNames;

    @TableField("activity_type")
    private String activityType;

    @TableField("pathogen_label")
    private String pathogenLabel;

    @TableField("source_db")
    private String sourceDb;

    @TableField("target_label")
    private String targetLabel;

    @TableField("standard_inchi_key")
    private String standardInchiKey;

    @TableField("chembl_id")
    private String chemblId;

    @TableField("parent_chembl_id")
    private String parentChemblId;

    @TableField("pubchem_cid")
    private String pubchemCid;

    @TableField("mapping_method")
    private String mappingMethod;

    @TableField("molecular_formula")
    private String molecularFormula;

    @TableField("mol_wt")
    private Double molWt;

    @TableField("exact_mol_wt")
    private Double exactMolWt;

    @TableField("heavy_atom_count")
    private Integer heavyAtomCount;

    @TableField("formal_charge")
    private Integer formalCharge;

    @TableField("mol_logp")
    private Double molLogp;

    @TableField("tpsa")
    private Double tpsa;

    @TableField("mol_mr")
    private Double molMr;

    @TableField("num_h_donors")
    private Integer numHDonors;

    @TableField("num_h_acceptors")
    private Integer numHAcceptors;

    @TableField("num_rotatable_bonds")
    private Integer numRotatableBonds;

    @TableField("ring_count")
    private Integer ringCount;

    @TableField("num_aromatic_rings")
    private Integer numAromaticRings;

    @TableField("num_aliphatic_rings")
    private Integer numAliphaticRings;

    @TableField("num_saturated_rings")
    private Integer numSaturatedRings;

    @TableField("fraction_csp3")
    private Double fractionCsp3;

    @TableField("num_heteroatoms")
    private Integer numHeteroatoms;

    @TableField("num_amide_bonds")
    private Integer numAmideBonds;

    @TableField("num_bridgehead_atoms")
    private Integer numBridgeheadAtoms;

    @TableField("num_spiro_atoms")
    private Integer numSpiroAtoms;

    @TableField("num_stereocenters")
    private Integer numStereocenters;

    @TableField("num_defined_stereocenters")
    private Integer numDefinedStereocenters;

    @TableField("num_unspecified_stereocenters")
    private Integer numUnspecifiedStereocenters;

    @TableField("bertz_ct")
    private Double bertzCt;

    @TableField("labute_asa")
    private Double labuteAsa;

    @TableField("qed")
    private Double qed;

    @TableField("lipinski_violations")
    private Integer lipinskiViolations;

    @TableField("veber_violations")
    private Integer veberViolations;

    @TableField("rule_of_five_pass")
    private Boolean ruleOfFivePass;

    @TableField("qed_level")
    private String qedLevel;

    @TableField("mw_range")
    private String mwRange;

    @TableField("logp_range")
    private String logpRange;

    @TableField("murcko_scaffold")
    private String murckoScaffold;

    @TableField("pains_alert_count")
    private Integer painsAlertCount;

    @TableField("pains_alerts")
    private String painsAlerts;

    @TableField("brenk_alert_count")
    private Integer brenkAlertCount;

    @TableField("brenk_alerts")
    private String brenkAlerts;

    @TableField("property_error")
    private String propertyError;

    @TableField("structure_2d")
    private String structure2d;

    @TableField("structure_3d")
    private String structure3d;

    @TableField("raw_data")
    private String rawData;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

}
