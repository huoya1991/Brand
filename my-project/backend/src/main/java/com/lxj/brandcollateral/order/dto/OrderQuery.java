package com.lxj.brandcollateral.order.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 订单中心查询条件，page/size 由前端传入并按上限截断。
 */
@Data
public class OrderQuery {
    private Integer page = 1;
    private Integer size = 10;
    /** 店名 / 店号关键字 */
    private String storeKeyword;
    private List<String> projectTypes;
    private List<String> statuses;
    private List<String> teams;
    /** 门店类型：DIRECT 直营 / FRANCHISE 加盟，取自门店数据 */
    private List<String> franchiseTypes;
    /** 供应商 ID，取自供应商管理 */
    private List<Long> supplierIds;
    private String orderKind;
    private Boolean needInstall;
    /** 下单人姓名关键字 */
    private String ordererKeyword;
    /** 商品名称关键字（按订单明细快照查询） */
    private String goodsKeyword;
    private LocalDate createdFrom;
    private LocalDate createdTo;
}
