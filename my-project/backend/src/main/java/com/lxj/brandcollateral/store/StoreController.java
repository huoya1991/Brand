package com.lxj.brandcollateral.store;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.store.dto.GoodsRef;
import com.lxj.brandcollateral.store.dto.GoodsUpdateRequest;
import com.lxj.brandcollateral.store.dto.PointImageView;
import com.lxj.brandcollateral.store.dto.SpecialSizeRequest;
import com.lxj.brandcollateral.store.dto.StoreDetail;
import com.lxj.brandcollateral.store.dto.StoreInfoRequest;
import com.lxj.brandcollateral.store.dto.StoreOptions;
import com.lxj.brandcollateral.store.dto.StoreQuery;
import com.lxj.brandcollateral.store.dto.StoreRow;
import com.lxj.brandcollateral.store.dto.StoreSaveRequest;
import com.lxj.brandcollateral.store.dto.TagUpdateRequest;
import com.lxj.brandcollateral.store.service.StoreService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
public class StoreController {

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:view')")
    public R<PageResult<StoreRow>> page(StoreQuery query, @AuthenticationPrincipal LoginUser user) {
        return R.ok(storeService.page(query, user));
    }

    @GetMapping("/options")
    @PreAuthorize("hasAuthority('store:view')")
    public R<StoreOptions> options(@AuthenticationPrincipal LoginUser user,
                                   @RequestParam(required = false) String keyword) {
        return R.ok(storeService.options(user, keyword));
    }

    @GetMapping("/goods-options")
    @PreAuthorize("hasAuthority('store:view')")
    public R<List<GoodsRef>> goodsOptions(@RequestParam(required = false) String keyword) {
        return R.ok(storeService.goodsOptions(keyword));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('store:view')")
    public R<StoreDetail> detail(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        return R.ok(storeService.detail(id, user));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('store:create')")
    public R<Long> create(@Valid @RequestBody StoreSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(storeService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody StoreSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        storeService.update(id, request, user);
        return R.ok();
    }

    @PutMapping("/{id}/tags")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> saveTags(@PathVariable Long id, @RequestBody TagUpdateRequest request,
                            @AuthenticationPrincipal LoginUser user) {
        storeService.saveTags(id, request.tagIds(), user);
        return R.ok();
    }

    @PutMapping("/{id}/special-size")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> saveDimension(@PathVariable Long id, @Valid @RequestBody SpecialSizeRequest request,
                                 @AuthenticationPrincipal LoginUser user) {
        storeService.saveDimension(id, request, user);
        return R.ok();
    }

    @PutMapping("/{id}/info")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> saveInfo(@PathVariable Long id, @RequestBody StoreInfoRequest request,
                            @AuthenticationPrincipal LoginUser user) {
        storeService.saveInfo(id, request, user);
        return R.ok();
    }

    @PutMapping("/{id}/goods")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> saveGoods(@PathVariable Long id, @RequestBody GoodsUpdateRequest request,
                             @AuthenticationPrincipal LoginUser user) {
        storeService.saveGoods(id, request.goodsIds(), user);
        return R.ok();
    }

    @PostMapping("/{id}/point-images")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<PointImageView> uploadPointImage(@PathVariable Long id,
                                              @RequestParam("file") MultipartFile file,
                                              @AuthenticationPrincipal LoginUser user) {
        return R.ok(storeService.uploadPointImage(id, file, user));
    }

    @DeleteMapping("/{id}/point-images/{imageId}")
    @PreAuthorize("hasAuthority('store:edit')")
    public R<Void> deletePointImage(@PathVariable Long id, @PathVariable Long imageId,
                                    @AuthenticationPrincipal LoginUser user) {
        storeService.deletePointImage(id, imageId, user);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('store:delete')")
    public R<Void> delete(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        storeService.delete(id, user);
        return R.ok();
    }
}
