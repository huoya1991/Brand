package com.lxj.brandcollateral.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MenuSaveRequest {

    private Long parentId = 0L;

    @NotBlank(message = "菜单编码不能为空")
    @Size(max = 64, message = "菜单编码不能超过 64 个字符")
    @Pattern(regexp = "^[A-Za-z0-9:_-]+$", message = "菜单编码仅支持字母、数字、冒号、下划线和中划线")
    private String menuCode;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 64, message = "菜单名称不能超过 64 个字符")
    private String menuName;

    @NotBlank(message = "菜单类型不能为空")
    private String menuType;

    @Size(max = 128, message = "路由地址不能超过 128 个字符")
    private String path;

    @Size(max = 64, message = "权限标识不能超过 64 个字符")
    private String permCode;

    private Integer sort = 0;
    private Integer visible = 1;
}
