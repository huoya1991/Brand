package com.lxj.brandcollateral.store.dto;

import java.util.List;

public record TagGroup(Long typeId, String typeName, List<TagValue> tags) {
}
