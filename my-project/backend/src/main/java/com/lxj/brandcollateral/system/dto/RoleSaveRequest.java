package com.lxj.brandcollateral.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RoleSaveRequest {

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 32, message = "角色编码不能超过 32 个字符")
    @Pattern(regexp = "^[a-z][a-z0-9_-]*$", message = "角色编码仅支持小写字母、数字、下划线和中划线")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称不能超过 64 个字符")
    private String roleName;

    @NotBlank(message = "数据范围不能为空")
    private String dataScope;

    private Integer sort = 0;
    private String status = "enabled";

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
