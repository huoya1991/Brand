package com.lxj.brandcollateral.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class OrderCreateRequest {

    @NotBlank(message = "请选择门店")
    private String storeNo;

    @NotBlank(message = "请选择需求人")
    private String reqName;

    @NotNull(message = "请选择到店日期")
    private LocalDate arriveDate;

    private String remark;
    private String idempotencyKey;
}
