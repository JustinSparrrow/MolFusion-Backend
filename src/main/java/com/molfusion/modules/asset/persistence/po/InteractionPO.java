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
 * interaction 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("interaction")
public class InteractionPO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("molecule_molid")
    private String moleculeMolid;

    @TableField("virus_molid")
    private String virusMolid;

    @TableField("bacteria_molid")
    private String bacteriaMolid;

    @TableField("target_molid")
    private String targetMolid;

    @TableField("target_label")
    private String targetLabel;

    @TableField("activity_type")
    private String activityType;

    @TableField("source_db")
    private String sourceDb;

    @TableField("raw_data")
    private String rawData;

    @TableField("create_time")
    private LocalDateTime createTime;

}
