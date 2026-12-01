package com.lxj.brandcollateral.tag.dto;

public record TagTypeView(
        Long id,
        String typeCode,
        String typeName,
        String ownerRole,
        Integer sort,
        String status,
        long tagCount) {
}
