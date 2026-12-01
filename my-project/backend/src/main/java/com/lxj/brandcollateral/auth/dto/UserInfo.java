package com.lxj.brandcollateral.auth.dto;

import java.util.List;

public record UserInfo(
        Long id,
        String username,
        String realName,
        String roleCode,
        String roleName,
        String dataScope,
        Long supplierId,
        String storeNo,
        List<String> perms) {
}
