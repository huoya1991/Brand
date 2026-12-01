package com.lxj.brandcollateral.system.dto;

import java.time.LocalDateTime;

public record UserRow(
        Long id,
        String username,
        String realName,
        String phone,
        String roleCode,
        String roleName,
        Long deptId,
        String deptName,
        Long supplierId,
        String supplierName,
        String storeNo,
        String status,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt) {
}
