package com.lxj.brandcollateral.store.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StoreInfoRequest(
        Long supplierId,
        Integer renovationDays,
        LocalDate enterAt,
        LocalDate handoverAt,
        LocalDate openAt,
        @Size(max = 500, message = "与时消息不能超过 500 个字符") String infoMsg) {
}
