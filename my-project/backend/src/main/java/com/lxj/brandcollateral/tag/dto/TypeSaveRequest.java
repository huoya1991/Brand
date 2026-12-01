package com.lxj.brandcollateral.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TypeSaveRequest {

    @NotBlank(message = "类型编码不能为空")
    @Size(max = 32, message = "类型编码不能超过 32 个字符")
    @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "类型编码仅支持小写字母、数字和下划线，且以字母开头")
    private String typeCode;

    @NotBlank(message = "类型名称不能为空")
    @Size(max = 64, message = "类型名称不能超过 64 个字符")
    private String typeName;

    @Size(max = 64, message = "维护角色不能超过 64 个字符")
    private String ownerRole;

    private Integer sort = 0;
}
