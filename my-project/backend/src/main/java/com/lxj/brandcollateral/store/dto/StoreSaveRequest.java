package com.lxj.brandcollateral.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class StoreSaveRequest {

    @NotBlank(message = "店铺编号不能为空")
    @Size(max = 32, message = "店铺编号不能超过 32 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "店铺编号仅支持字母、数字、下划线和中划线")
    private String storeNo;

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 128, message = "店铺名称不能超过 128 个字符")
    private String storeName;

    @NotBlank(message = "店铺状态不能为空")
    private String storeStatus;

    @NotBlank(message = "店铺模式不能为空")
    private String storeMode;

    private String storeType;
    /** 门店类型：DIRECT 直营 / FRANCHISE 加盟 */
    private String franchiseType;
    private String province;
    private String city;
    private String district;
    private String team;
    private String opArea;
    private String ownerName;
    private String ownerPhone;
    private String evaluatorName;
    private String evaluatorPhone;
    private String address;
    private Long supplierId;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;

    private LocalDate openAt;
}
