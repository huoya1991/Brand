package com.lxj.brandcollateral.goods.dto;

import lombok.Data;

@Data
public class AuditRequest {
    private boolean approve;
    private String rejectNote;
}
