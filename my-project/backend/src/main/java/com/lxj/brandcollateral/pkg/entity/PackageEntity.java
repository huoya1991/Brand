package com.lxj.brandcollateral.pkg.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推荐包。teamCodes/storeModes 以 JSON 数组字符串存储；tags 逗号分隔名称。
 */
@Data
@TableName("package")
public class PackageEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String packageName;
    private String tags;
    private String status;
    private String teamCodes;
    private String storeModes;
    private Long creatorId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
