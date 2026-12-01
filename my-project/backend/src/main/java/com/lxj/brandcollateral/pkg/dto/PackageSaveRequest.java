package com.lxj.brandcollateral.pkg.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class PackageSaveRequest {

    @NotBlank(message = "推荐包名称不能为空")
    @Size(max = 128, message = "推荐包名称不能超过 128 个字符")
    private String name;

    private List<String> tags;
    private List<String> teamCodes;
    private List<String> storeModes;
    private List<Long> goodsIds;
}
