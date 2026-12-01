package com.lxj.brandcollateral.store.dto;

import java.util.List;

public record StoreOptions(List<SupplierOption> suppliers, List<TagGroup> tagGroups, List<GoodsRef> goods) {
}
