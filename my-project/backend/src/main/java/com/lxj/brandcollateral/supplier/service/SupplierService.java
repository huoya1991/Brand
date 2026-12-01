package com.lxj.brandcollateral.supplier.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.supplier.dto.SupplierDetail;
import com.lxj.brandcollateral.supplier.dto.SupplierQuery;
import com.lxj.brandcollateral.supplier.dto.SupplierRow;
import com.lxj.brandcollateral.supplier.dto.SupplierSaveRequest;
import com.lxj.brandcollateral.supplier.entity.Supplier;
import com.lxj.brandcollateral.supplier.mapper.SupplierMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class SupplierService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int NO_RETRY = 3;
    private static final Set<String> COOP_STATUS = Set.of("cooperating", "expired");

    private final SupplierMapper supplierMapper;

    public SupplierService(SupplierMapper supplierMapper) {
        this.supplierMapper = supplierMapper;
    }

    public PageResult<SupplierRow> page(SupplierQuery query) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Supplier> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Supplier::getSupplierNo, keyword)
                    .or().like(Supplier::getFullName, keyword)
                    .or().like(Supplier::getShortName, keyword));
        }
        wrapper.eq(StringUtils.hasText(query.getCategory()), Supplier::getCategory, query.getCategory())
                .eq(StringUtils.hasText(query.getCoopStatus()), Supplier::getCoopStatus, query.getCoopStatus())
                .eq(query.getEnabled() != null, Supplier::getEnabled,
                        Boolean.TRUE.equals(query.getEnabled()) ? 1 : 0)
                .orderByDesc(Supplier::getUpdatedAt)
                .orderByDesc(Supplier::getId);

        Page<Supplier> result = supplierMapper.selectPage(new Page<>(pageNo, size), wrapper);
        List<SupplierRow> rows = result.getRecords().stream().map(s -> new SupplierRow(
                s.getId(), s.getSupplierNo(), s.getFullName(), s.getShortName(), s.getCategory(),
                s.getContactName(), s.getContactPhone(), s.getCoopStatus(), s.getCoopStart(), s.getCoopEnd(),
                isEnabled(s), s.getScore(), s.getGrade(), s.getAddress(), s.getUpdatedAt())).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public SupplierDetail detail(Long id) {
        Supplier s = requireSupplier(id);
        return new SupplierDetail(s.getId(), s.getSupplierNo(), s.getFullName(), s.getShortName(),
                s.getCategory(), s.getContactName(), s.getContactPhone(), s.getAddress(), s.getCoopStatus(),
                s.getCoopStart(), s.getCoopEnd(), isEnabled(s), s.getScore(), s.getGrade(),
                s.getLicenseKey(), s.getRemark(), s.getCreatedAt(), s.getUpdatedAt());
    }

    /**
     * 编号由系统按 GYS-XXXX 顺序生成；并发写入时依赖唯一索引兜底并重试。
     */
    @Transactional
    public Long create(SupplierSaveRequest request, LoginUser user) {
        checkFullNameUnique(request.getFullName().trim(), -1L);
        Supplier supplier = new Supplier();
        applyFields(supplier, request);
        supplier.setEnabled(1);
        supplier.setCreatedBy(user.getId());
        supplier.setUpdatedBy(user.getId());
        for (int attempt = 0; attempt < NO_RETRY; attempt++) {
            supplier.setSupplierNo(nextSupplierNo());
            try {
                supplierMapper.insert(supplier);
                return supplier.getId();
            } catch (DuplicateKeyException e) {
                // 编号被并发占用，重新取号
            }
        }
        throw new BizException(ErrorCode.CONFLICT, "供应商编号生成冲突，请重试");
    }

    @Transactional
    public void update(Long id, SupplierSaveRequest request, LoginUser user) {
        Supplier supplier = requireSupplier(id);
        checkFullNameUnique(request.getFullName().trim(), id);
        applyFields(supplier, request);
        supplier.setUpdatedBy(user.getId());
        supplierMapper.updateById(supplier);
    }

    public void updateEnabled(Long id, Boolean enabled) {
        if (enabled == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "启用状态不能为空");
        }
        Supplier supplier = requireSupplier(id);
        supplier.setEnabled(Boolean.TRUE.equals(enabled) ? 1 : 0);
        supplierMapper.updateById(supplier);
    }

    /**
     * 已被门店或账号引用的供应商只允许停用，避免历史数据失去归属。
     */
    @Transactional
    public void delete(Long id) {
        requireSupplier(id);
        if (supplierMapper.countReferencedStores(id) > 0 || supplierMapper.countReferencedUsers(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该供应商已被门店或账号引用，请改为停用");
        }
        supplierMapper.deleteById(id);
    }

    private String nextSupplierNo() {
        long seq = supplierMapper.maxSupplierNoSeq() + 1;
        return "GYS-" + String.format("%04d", seq);
    }

    private void applyFields(Supplier supplier, SupplierSaveRequest request) {
        supplier.setFullName(request.getFullName().trim());
        supplier.setShortName(request.getShortName().trim());
        supplier.setCategory(trimToNull(request.getCategory()));
        supplier.setContactName(trimToNull(request.getContactName()));
        supplier.setContactPhone(trimToNull(request.getContactPhone()));
        supplier.setAddress(trimToNull(request.getAddress()));
        supplier.setCoopStart(request.getCoopStart());
        supplier.setCoopEnd(request.getCoopEnd());
        supplier.setLicenseKey(trimToNull(request.getLicenseKey()));
        supplier.setRemark(trimToNull(request.getRemark()));
        supplier.setCoopStatus(normalizeCoopStatus(request.getCoopStatus()));
        checkCoopRange(request.getCoopStart(), request.getCoopEnd());
    }

    private String normalizeCoopStatus(String coopStatus) {
        if (!StringUtils.hasText(coopStatus)) {
            return "cooperating";
        }
        if (!COOP_STATUS.contains(coopStatus)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "合作状态不合法");
        }
        return coopStatus;
    }

    private void checkCoopRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "合作结束日期不能早于起始日期");
        }
    }

    private boolean isEnabled(Supplier supplier) {
        return supplier.getEnabled() != null && supplier.getEnabled() == 1;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private void checkFullNameUnique(String fullName, Long excludeId) {
        if (supplierMapper.countByFullName(fullName, excludeId) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "供应商全称已存在");
        }
    }

    private Supplier requireSupplier(Long id) {
        Supplier supplier = supplierMapper.selectById(id);
        if (supplier == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "供应商不存在");
        }
        return supplier;
    }
}
