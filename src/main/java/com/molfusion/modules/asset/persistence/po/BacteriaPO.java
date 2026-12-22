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
 * bacteria 表对应的持久化实体。
 *
 * @author MolFusion
 */
@Getter
@Setter
@ToString
@TableName("bacteria")
public class BacteriaPO implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("molid")
    private String molid;

    @TableField("name")
    private String name;

    @TableField("name_zh")
    private String nameZh;

    @TableField("alias")
    private String alias;

    @TableField("category")
    private String category;

    @TableField("pathogenesis")
    private String pathogenesis;

    @TableField("symptoms")
    private String symptoms;

    @TableField("raw_data")
    private String rawData;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

}
