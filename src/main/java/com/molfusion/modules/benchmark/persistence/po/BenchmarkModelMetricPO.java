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
 * benchmark_model_metric 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("benchmark_model_metric")
public class BenchmarkModelMetricPO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("metric_code")
    private String metricCode;

    @TableField("task_type")
    private String taskType;

    @TableField("method_name")
    private String methodName;

    @TableField("run_name")
    private String runName;

    @TableField("round_no")
    private Integer roundNo;

    @TableField("metric_scope")
    private String metricScope;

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

    @TableField("dataset_name")
    private String datasetName;

    @TableField("scenario")
    private String scenario;

    @TableField("smiles")
    private String smiles;

    @TableField("metric_name")
    private String metricName;

    @TableField("metric_value")
    private Double metricValue;

    @TableField("metric_text")
    private String metricText;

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
