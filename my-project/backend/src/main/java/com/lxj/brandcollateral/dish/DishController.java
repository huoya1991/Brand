package com.lxj.brandcollateral.dish;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.dish.dto.DishDetail;
import com.lxj.brandcollateral.dish.dto.DishQuery;
import com.lxj.brandcollateral.dish.dto.DishRow;
import com.lxj.brandcollateral.dish.dto.DishSaveRequest;
import com.lxj.brandcollateral.dish.dto.StoreOption;
import com.lxj.brandcollateral.dish.service.DishService;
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
@RequestMapping("/api/dishes")
public class DishController {

    private final DishService dishService;

    public DishController(DishService dishService) {
        this.dishService = dishService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('dish:view')")
    public R<PageResult<DishRow>> page(DishQuery query) {
        return R.ok(dishService.page(query));
    }

    @GetMapping("/store-options")
    @PreAuthorize("hasAuthority('dish:view')")
    public R<List<StoreOption>> storeOptions() {
        return R.ok(dishService.storeOptions());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:view')")
    public R<DishDetail> detail(@PathVariable Long id) {
        return R.ok(dishService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('dish:create')")
    public R<Long> create(@Valid @RequestBody DishSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(dishService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody DishSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        dishService.update(id, request, user);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:delete')")
    public R<Void> delete(@PathVariable Long id) {
        dishService.delete(id);
        return R.ok();
    }
}
