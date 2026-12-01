package com.lxj.brandcollateral.goods.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class GoodsSaveRequest {

    @NotBlank(message = "物料名称不能为空")
    @Size(max = 128, message = "物料名称不能超过 128 个字符")
    private String name;

    @Size(max = 64, message = "模式不能超过 64 个字符")
    private String mode;

    @Size(max = 64, message = "使用区域不能超过 64 个字符")
    private String area;

    @Size(max = 255, message = "物料标签不能超过 255 个字符")
    private String tags;

    private String goodsType;

    @Size(max = 64, message = "材质不能超过 64 个字符")
    private String mat;

    @Size(max = 64, message = "工艺不能超过 64 个字符")
    private String craft;

    @Size(max = 64, message = "工厂材质不能超过 64 个字符")
    private String fmat;

    @Size(max = 64, message = "工厂工艺不能超过 64 个字符")
    private String fcraft;

    private Integer width;
    private String widthOp;
    private Integer height;
    private String heightOp;
    private Integer weight;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0", message = "价格不能为负数")
    private BigDecimal price;

    @NotBlank(message = "单位不能为空")
    private String unit;

    private BigDecimal moq;
    private Integer days;
    private BigDecimal disc;

    @Size(max = 128, message = "专用色不能超过 128 个字符")
    private String color;

    private Boolean install;
    private Boolean superVip;
    private Boolean chk;

    @Size(max = 500, message = "产品参数不能超过 500 个字符")
    private String param;

    @Size(max = 32, message = "归属不能超过 32 个字符")
    private String belong;

    private List<String> ctexts;
    private Boolean cfile;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;

    private List<String> images;
}
