package com.lxj.brandcollateral.supplier;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.supplier.dto.EnabledRequest;
import com.lxj.brandcollateral.supplier.dto.SupplierDetail;
import com.lxj.brandcollateral.supplier.dto.SupplierQuery;
import com.lxj.brandcollateral.supplier.dto.SupplierRow;
import com.lxj.brandcollateral.supplier.dto.SupplierSaveRequest;
import com.lxj.brandcollateral.supplier.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('supplier:view')")
    public R<PageResult<SupplierRow>> page(SupplierQuery query) {
        return R.ok(supplierService.page(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('supplier:view')")
    public R<SupplierDetail> detail(@PathVariable Long id) {
        return R.ok(supplierService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('supplier:create')")
    public R<Long> create(@Valid @RequestBody SupplierSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(supplierService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('supplier:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody SupplierSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        supplierService.update(id, request, user);
        return R.ok();
    }

    @PutMapping("/{id}/enabled")
    @PreAuthorize("hasAuthority('supplier:enable')")
    public R<Void> updateEnabled(@PathVariable Long id, @RequestBody EnabledRequest request) {
        supplierService.updateEnabled(id, request.enabled());
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('supplier:delete')")
    public R<Void> delete(@PathVariable Long id) {
        supplierService.delete(id);
        return R.ok();
    }
}
