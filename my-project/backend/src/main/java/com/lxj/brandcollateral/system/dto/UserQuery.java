package com.lxj.brandcollateral.system.dto;

import lombok.Data;

@Data
public class UserQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String status;
    private String roleCode;
    private Long deptId;
}
