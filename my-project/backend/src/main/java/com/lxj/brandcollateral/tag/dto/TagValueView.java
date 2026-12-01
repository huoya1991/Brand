package com.lxj.brandcollateral.tag.dto;

import java.time.LocalDateTime;

public record TagValueView(
        Long id,
        Long typeId,
        String tagName,
        String status,
        LocalDateTime createdAt) {
}
