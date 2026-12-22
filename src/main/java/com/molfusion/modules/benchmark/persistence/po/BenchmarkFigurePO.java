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
 * benchmark_figure 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("benchmark_figure")
public class BenchmarkFigurePO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("figure_code")
    private String figureCode;

    @TableField("task_type")
    private String taskType;

    @TableField("method_name")
    private String methodName;

    @TableField("figure_title")
    private String figureTitle;

    @TableField("figure_group")
    private String figureGroup;

    @TableField("metric_scope")
    private String metricScope;

    @TableField("file_path")
    private String filePath;

    @TableField("file_type")
    private String fileType;

    @TableField("file_size")
    private Long fileSize;

    @TableField("checksum")
    private String checksum;

    @TableField("source_dir")
    private String sourceDir;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

}
