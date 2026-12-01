package com.lxj.brandcollateral.system.dto;

public record RoleRow(
        Long id,
        String roleCode,
        String roleName,
        String dataScope,
        Integer sort,
        String status,
        String remark,
        long userCount,
        long menuCount) {
}
