package com.lxj.brandcollateral.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class SupplierSaveRequest {

    @NotBlank(message = "供应商全称不能为空")
    @Size(max = 255, message = "供应商全称不能超过 255 个字符")
    private String fullName;

    @NotBlank(message = "供应商简称不能为空")
    @Size(max = 64, message = "供应商简称不能超过 64 个字符")
    private String shortName;

    @Size(max = 64, message = "品类不能超过 64 个字符")
    private String category;

    @Size(max = 64, message = "联系人不能超过 64 个字符")
    private String contactName;

    @Size(max = 20, message = "联系方式不能超过 20 个字符")
    private String contactPhone;

    @Size(max = 255, message = "地址不能超过 255 个字符")
    private String address;

    private String coopStatus;
    private LocalDate coopStart;
    private LocalDate coopEnd;

    @Size(max = 255, message = "营业执照对象键不能超过 255 个字符")
    private String licenseKey;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}
