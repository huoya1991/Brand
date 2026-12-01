package com.lxj.brandcollateral.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.system.dto.DeptNode;
import com.lxj.brandcollateral.system.dto.DeptSaveRequest;
import com.lxj.brandcollateral.system.dto.DeptUserCount;
import com.lxj.brandcollateral.system.entity.SysDept;
import com.lxj.brandcollateral.system.mapper.SysDeptMapper;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class DeptService {

    private static final Set<String> STATUS = Set.of("enabled", "disabled");

    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    public DeptService(SysDeptMapper deptMapper, SysUserMapper userMapper) {
        this.deptMapper = deptMapper;
        this.userMapper = userMapper;
    }

    public List<DeptNode> tree() {
        List<SysDept> depts = deptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getDeleted, 0)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        Map<Long, Long> userCounts = new HashMap<>();
        for (DeptUserCount item : userMapper.selectDeptUserCounts()) {
            userCounts.put(item.deptId(), item.total());
        }
        Map<Long, DeptNode> nodes = new LinkedHashMap<>();
        for (SysDept dept : depts) {
            DeptNode node = new DeptNode();
            node.setId(dept.getId());
            node.setParentId(dept.getParentId());
            node.setDeptCode(dept.getDeptCode());
            node.setDeptName(dept.getDeptName());
            node.setLeader(dept.getLeader());
            node.setPhone(dept.getPhone());
            node.setSort(dept.getSort());
            node.setStatus(dept.getStatus());
            node.setRemark(dept.getRemark());
            node.setUserCount(userCounts.getOrDefault(dept.getId(), 0L));
            nodes.put(dept.getId(), node);
        }
        for (DeptNode node : nodes.values()) {
            DeptNode parent = nodes.get(node.getParentId());
            if (parent == null) {
                node.setParentId(0L);
            } else {
                parent.getChildren().add(node);
            }
        }
        return nodes.values().stream().filter(node -> node.getParentId() == 0L).toList();
    }

    public Long create(DeptSaveRequest request) {
        checkParent(request.getParentId(), null);
        checkCode(request.getDeptCode(), null);
        SysDept dept = new SysDept();
        applyFields(dept, request);
        dept.setDeleted(0);
        deptMapper.insert(dept);
        return dept.getId();
    }

    public void update(Long id, DeptSaveRequest request) {
        SysDept dept = requireDept(id);
        if (Objects.equals(request.getParentId(), id)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上级部门不能是自身");
        }
        checkParent(request.getParentId(), id);
        checkCode(request.getDeptCode(), id);
        applyFields(dept, request);
        deptMapper.updateById(dept);
    }

    @Transactional
    public void delete(Long id) {
        requireDept(id);
        if (deptMapper.selectCount(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getParentId, id).eq(SysDept::getDeleted, 0)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "请先删除下级部门");
        }
        if (userMapper.countByDeptId(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该部门下存在用户，请先调整用户部门");
        }
        deptMapper.deleteById(id);
    }

    private void applyFields(SysDept dept, DeptSaveRequest request) {
        dept.setParentId(request.getParentId() == null ? 0L : request.getParentId());
        dept.setDeptCode(trimToNull(request.getDeptCode()));
        dept.setDeptName(request.getDeptName().trim());
        dept.setLeader(trimToNull(request.getLeader()));
        dept.setPhone(trimToNull(request.getPhone()));
        dept.setSort(request.getSort() == null ? 0 : request.getSort());
        dept.setStatus(normalizeStatus(request.getStatus()));
        dept.setRemark(trimToNull(request.getRemark()));
    }

    private void checkCode(String deptCode, Long excludeId) {
        if (!StringUtils.hasText(deptCode)) {
            return;
        }
        long count = deptMapper.selectCount(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getDeptCode, deptCode.trim())
                .ne(excludeId != null, SysDept::getId, excludeId));
        if (count > 0) {
            throw new BizException(ErrorCode.CONFLICT, "部门编码已存在");
        }
    }

    private void checkParent(Long parentId, Long selfId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        SysDept parent = requireDept(parentId);
        Long cursor = parent.getParentId();
        while (cursor != null && cursor != 0L) {
            if (Objects.equals(cursor, selfId)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "上级部门不能是自身的下级部门");
            }
            SysDept node = deptMapper.selectById(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return "enabled";
        }
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "部门状态不合法");
        }
        return status;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private SysDept requireDept(Long id) {
        SysDept dept = deptMapper.selectById(id);
        if (dept == null || Objects.equals(dept.getDeleted(), 1)) {
            throw new BizException(ErrorCode.NOT_FOUND, "部门不存在");
        }
        return dept;
    }
}
