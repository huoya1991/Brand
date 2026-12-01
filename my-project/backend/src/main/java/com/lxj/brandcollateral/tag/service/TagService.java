package com.lxj.brandcollateral.tag.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.tag.dto.TagTypeView;
import com.lxj.brandcollateral.tag.dto.TagValueView;
import com.lxj.brandcollateral.tag.dto.TagSaveRequest;
import com.lxj.brandcollateral.tag.dto.TypeCountRow;
import com.lxj.brandcollateral.tag.dto.TypeSaveRequest;
import com.lxj.brandcollateral.tag.entity.Tag;
import com.lxj.brandcollateral.tag.entity.TagType;
import com.lxj.brandcollateral.tag.mapper.TagMapper;
import com.lxj.brandcollateral.tag.mapper.TagTypeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TagService {

    private static final Set<String> STATUS = Set.of("enabled", "disabled");

    private final TagTypeMapper typeMapper;
    private final TagMapper tagMapper;

    public TagService(TagTypeMapper typeMapper, TagMapper tagMapper) {
        this.typeMapper = typeMapper;
        this.tagMapper = tagMapper;
    }

    public List<TagTypeView> listTypes() {
        Map<Long, Long> counts = tagMapper.countGroupByType().stream()
                .collect(Collectors.toMap(TypeCountRow::getTypeId, TypeCountRow::getCount, (a, b) -> a));
        return typeMapper.selectList(Wrappers.<TagType>lambdaQuery()
                        .orderByAsc(TagType::getSort).orderByAsc(TagType::getId))
                .stream().map(type -> new TagTypeView(type.getId(), type.getTypeCode(), type.getTypeName(),
                        type.getOwnerRole(), type.getSort(), type.getStatus(),
                        counts.getOrDefault(type.getId(), 0L)))
                .toList();
    }

    public Long createType(TypeSaveRequest request) {
        String typeCode = request.getTypeCode().trim();
        if (typeMapper.selectCount(Wrappers.<TagType>lambdaQuery().eq(TagType::getTypeCode, typeCode)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "类型编码已存在");
        }
        TagType type = new TagType();
        type.setTypeCode(typeCode);
        applyTypeFields(type, request);
        type.setStatus("enabled");
        typeMapper.insert(type);
        return type.getId();
    }

    public void updateType(Long id, TypeSaveRequest request) {
        TagType type = requireType(id);
        String typeCode = request.getTypeCode().trim();
        if (!typeCode.equals(type.getTypeCode())
                && typeMapper.selectCount(Wrappers.<TagType>lambdaQuery().eq(TagType::getTypeCode, typeCode)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "类型编码已存在");
        }
        type.setTypeCode(typeCode);
        applyTypeFields(type, request);
        typeMapper.updateById(type);
    }

    public void updateTypeStatus(Long id, String status) {
        requireStatus(status);
        TagType type = requireType(id);
        type.setStatus(status);
        typeMapper.updateById(type);
    }

    public List<TagValueView> listTags(Long typeId, String keyword, String status) {
        return tagMapper.selectList(Wrappers.<Tag>lambdaQuery()
                        .eq(typeId != null, Tag::getTypeId, typeId)
                        .eq(StringUtils.hasText(status), Tag::getStatus, status)
                        .like(StringUtils.hasText(keyword), Tag::getTagName,
                                keyword == null ? "" : keyword.trim())
                        .orderByDesc(Tag::getId))
                .stream().map(tag -> new TagValueView(tag.getId(), tag.getTypeId(), tag.getTagName(),
                        tag.getStatus(), tag.getCreatedAt()))
                .toList();
    }

    public Long createTag(TagSaveRequest request, Long userId) {
        requireType(request.getTypeId());
        String name = request.getTagName().trim();
        if (tagMapper.countByTypeAndName(request.getTypeId(), name, -1L) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该类型下标签名称已存在");
        }
        Tag tag = new Tag();
        tag.setTypeId(request.getTypeId());
        tag.setTagName(name);
        tag.setCreatedBy(userId);
        tag.setStatus("enabled");
        tagMapper.insert(tag);
        return tag.getId();
    }

    public void updateTag(Long id, TagSaveRequest request) {
        Tag tag = requireTag(id);
        requireType(request.getTypeId());
        String name = request.getTagName().trim();
        if (tagMapper.countByTypeAndName(request.getTypeId(), name, id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该类型下标签名称已存在");
        }
        tag.setTypeId(request.getTypeId());
        tag.setTagName(name);
        tagMapper.updateById(tag);
    }

    public void updateTagStatus(Long id, String status) {
        requireStatus(status);
        Tag tag = requireTag(id);
        tag.setStatus(status);
        tagMapper.updateById(tag);
    }

    /**
     * 已被门店或商品引用的标签只允许停用，避免历史关联失效。
     */
    @Transactional
    public void deleteTag(Long id) {
        requireTag(id);
        if (tagMapper.countUsage(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "标签已被门店或商品使用，请改为停用");
        }
        tagMapper.hardDeleteById(id);
    }

    private void applyTypeFields(TagType type, TypeSaveRequest request) {
        type.setTypeName(request.getTypeName().trim());
        type.setOwnerRole(StringUtils.hasText(request.getOwnerRole()) ? request.getOwnerRole().trim() : null);
        type.setSort(request.getSort() == null ? 0 : request.getSort());
    }

    private void requireStatus(String status) {
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态值不合法");
        }
    }

    private TagType requireType(Long id) {
        TagType type = typeMapper.selectById(id);
        if (type == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "标签类型不存在");
        }
        return type;
    }

    private Tag requireTag(Long id) {
        Tag tag = tagMapper.selectById(id);
        if (tag == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "标签不存在");
        }
        return tag;
    }
}
