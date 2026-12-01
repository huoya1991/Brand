package com.lxj.brandcollateral.pkg.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PackageDetail(
        Long id,
        String name,
        List<String> tags,
        List<String> teamCodes,
        List<String> storeModes,
        String shelf,
        String creatorName,
        LocalDateTime createdAt,
        List<PackageGoodsView> goods) {
}
