package com.lxj.brandcollateral.dish.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DishSaveRequest {

    @NotBlank(message = "门店不能为空")
    private String storeNo;

    @NotBlank(message = "菜品中文名称不能为空")
    @Size(max = 128, message = "菜品中文名称不能超过 128 个字符")
    private String nameCn;

    @Size(max = 128, message = "菜品英文名称不能超过 128 个字符")
    private String nameEn;

    @NotNull(message = "菜品价格不能为空")
    @DecimalMin(value = "0", message = "菜品价格不能为负数")
    private BigDecimal price;

    @Size(max = 255, message = "制作档案卡不能超过 255 个字符")
    private String archiveKey;
}
