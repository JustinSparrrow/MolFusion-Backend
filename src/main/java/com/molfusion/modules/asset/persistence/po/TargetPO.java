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
 * target 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("target")
public class TargetPO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("molid")
    private String molid;

    @TableField("name")
    private String name;

    @TableField("uniprot_id")
    private String uniprotId;

    @TableField("structure_3d")
    private String structure3d;

    @TableField("virus_molid")
    private String virusMolid;

    @TableField("source_db")
    private String sourceDb;

    @TableField("raw_data")
    private String rawData;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

}
