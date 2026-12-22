package com.molfusion.modules.benchmark.persistence.po;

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
 * benchmark_generated_molecule 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("benchmark_generated_molecule")
public class BenchmarkGeneratedMoleculePO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("generated_code")
    private String generatedCode;

    @TableField("task_type")
    private String taskType;

    @TableField("method_name")
    private String methodName;

    @TableField("target_label")
    private String targetLabel;

    @TableField("target_molid")
    private String targetMolid;

    @TableField("target_name")
    private String targetName;

    @TableField("uniprot_id")
    private String uniprotId;

    @TableField("target_pdb_path")
    private String targetPdbPath;

    @TableField("molecule_label")
    private String moleculeLabel;

    @TableField("smiles")
    private String smiles;

    @TableField("file_path")
    private String filePath;

    @TableField("file_type")
    private String fileType;

    @TableField("file_size")
    private Long fileSize;

    @TableField("checksum")
    private String checksum;

    @TableField("source_file")
    private String sourceFile;

    @TableField("row_index")
    private Integer rowIndex;

    @TableField("raw_record")
    private String rawRecord;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

}
