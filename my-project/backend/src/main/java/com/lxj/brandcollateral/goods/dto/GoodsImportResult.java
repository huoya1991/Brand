package com.lxj.brandcollateral.goods.dto;

import java.util.List;

/**
 * Excel 批量导入结果。
 */
public record GoodsImportResult(int success, int failed, List<String> errors) {
}
