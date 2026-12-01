package com.lxj.brandcollateral.pkg;

import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.pkg.dto.PackageDetail;
import com.lxj.brandcollateral.pkg.dto.PackageGoodsView;
import com.lxj.brandcollateral.pkg.dto.PackageRow;
import com.lxj.brandcollateral.pkg.dto.PackageSaveRequest;
import com.lxj.brandcollateral.pkg.service.PackageService;
import com.lxj.brandcollateral.security.LoginUser;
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

import java.util.List;

@RestController
@RequestMapping("/api/packages")
public class PackageController {

    private final PackageService packageService;

    public PackageController(PackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('package:view')")
    public R<List<PackageRow>> list() {
        return R.ok(packageService.list());
    }

    @GetMapping("/goods-pool")
    @PreAuthorize("hasAuthority('package:view')")
    public R<List<PackageGoodsView>> pool() {
        return R.ok(packageService.pool());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('package:view')")
    public R<PackageDetail> detail(@PathVariable Long id) {
        return R.ok(packageService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('package:create')")
    public R<Long> create(@Valid @RequestBody PackageSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(packageService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('package:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody PackageSaveRequest request) {
        packageService.update(id, request);
        return R.ok();
    }

    @PutMapping("/{id}/shelf")
    @PreAuthorize("hasAuthority('package:shelf')")
    public R<Void> shelf(@PathVariable Long id, @RequestBody PackageShelfRequest request) {
        packageService.shelf(id, request.on());
        return R.ok();
    }

    public record PackageShelfRequest(boolean on) {
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('package:edit')")
    public R<Void> delete(@PathVariable Long id) {
        packageService.delete(id);
        return R.ok();
    }
}
