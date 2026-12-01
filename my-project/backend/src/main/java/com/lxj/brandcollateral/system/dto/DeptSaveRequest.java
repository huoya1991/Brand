package com.lxj.brandcollateral.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeptSaveRequest {

    private Long parentId = 0L;

    @Size(max = 64, message = "部门编码不能超过 64 个字符")
    private String deptCode;

    @NotBlank(message = "部门名称不能为空")
    @Size(max = 64, message = "部门名称不能超过 64 个字符")
    private String deptName;

    @Size(max = 64, message = "负责人不能超过 64 个字符")
    private String leader;

    @Size(max = 20, message = "联系电话不能超过 20 个字符")
    private String phone;

    private Integer sort = 0;
    private String status = "enabled";

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
