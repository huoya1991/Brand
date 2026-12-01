package com.lxj.brandcollateral.pkg.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PackageRow(
        Long id,
        String name,
        List<String> tags,
        List<String> teamCodes,
        List<String> storeModes,
        long items,
        String shelf,
        String creatorName,
        LocalDateTime createdAt) {
}
