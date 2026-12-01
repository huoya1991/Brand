package com.lxj.brandcollateral.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserSaveRequest {

    @NotBlank(message = "登录账号不能为空")
    @Size(max = 64, message = "登录账号不能超过 64 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "登录账号仅支持字母、数字、下划线、点和中划线")
    private String username;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名不能超过 64 个字符")
    private String realName;

    @Size(max = 20, message = "手机号不能超过 20 个字符")
    private String phone;

    /** 仅新增时使用 */
    private String password;

    @NotBlank(message = "角色不能为空")
    private String roleCode;

    private Long deptId;
    private Long supplierId;
    private String storeNo;
    private String status = "enabled";

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}
