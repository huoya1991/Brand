package com.lxj.brandcollateral.common.api;

import java.util.List;

/**
 * 通用分页响应结构，各模块列表接口共用。
 */
public record PageResult<T>(long total, List<T> list) {
}
