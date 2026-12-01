package com.lxj.brandcollateral.system.dto;

import com.lxj.brandcollateral.store.dto.SupplierOption;

import java.util.List;

public record UserOptions(
        List<RoleOption> roles,
        List<DeptNode> depts,
        List<SupplierOption> suppliers,
        List<StoreOption> stores) {

    public record RoleOption(Long id, String roleCode, String roleName, String dataScope) {
    }
}
