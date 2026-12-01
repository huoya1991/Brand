package com.lxj.brandcollateral.shop;

import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.shop.dto.CartAddRequest;
import com.lxj.brandcollateral.shop.dto.CartBatchRequest;
import com.lxj.brandcollateral.shop.dto.CartBatchDeleteRequest;
import com.lxj.brandcollateral.shop.dto.CartItemRow;
import com.lxj.brandcollateral.shop.dto.CartRequisition;
import com.lxj.brandcollateral.shop.dto.CartUpdateRequest;
import com.lxj.brandcollateral.shop.dto.OrderCreateRequest;
import com.lxj.brandcollateral.shop.dto.OrderResult;
import com.lxj.brandcollateral.shop.dto.ShopCatalog;
import com.lxj.brandcollateral.shop.dto.ShopDish;
import com.lxj.brandcollateral.shop.dto.ShopUploadResult;
import com.lxj.brandcollateral.shop.service.ShopService;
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
@RequestMapping("/api/shop")
public class ShopController {

    private final ShopService shopService;

    public ShopController(ShopService shopService) {
        this.shopService = shopService;
    }

    @GetMapping("/catalog")
    @PreAuthorize("hasAuthority('shop:view')")
    public R<ShopCatalog> catalog(@AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.catalog(user));
    }

    @GetMapping("/cart/count")
    @PreAuthorize("hasAuthority('shop:view')")
    public R<Long> cartCount(@AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.cartCount(user));
    }

    @PostMapping("/cart")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> addToCart(@Valid @RequestBody CartAddRequest request,
                             @AuthenticationPrincipal LoginUser user) {
        shopService.addToCart(user, request);
        return R.ok();
    }

    @PostMapping("/cart/batch")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> addBatch(@RequestBody CartBatchRequest request,
                            @AuthenticationPrincipal LoginUser user) {
        shopService.addBatch(user, request);
        return R.ok();
    }

    @DeleteMapping("/cart/{goodsId}")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> removeFromCart(@PathVariable Long goodsId,
                                  @AuthenticationPrincipal LoginUser user) {
        shopService.removeFromCart(user, goodsId);
        return R.ok();
    }

    @GetMapping("/dishes")
    @PreAuthorize("hasAuthority('shop:view')")
    public R<List<ShopDish>> dishes(@RequestParam(required = false) String keyword,
                                    @AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.dishes(user, keyword));
    }

    @PostMapping("/upload")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<ShopUploadResult> upload(@RequestParam("file") MultipartFile file) {
        return R.ok(shopService.uploadImage(file));
    }

    @GetMapping("/cart")
    @PreAuthorize("hasAuthority('shop:view')")
    public R<List<CartItemRow>> cartItems(@AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.cartItems(user));
    }

    @PutMapping("/cart/{goodsId}")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> updateCartItem(@PathVariable Long goodsId, @RequestBody CartUpdateRequest request,
                                  @AuthenticationPrincipal LoginUser user) {
        shopService.updateCartItem(user, goodsId, request);
        return R.ok();
    }

    @PostMapping("/cart/batch-delete")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> batchDelete(@RequestBody CartBatchDeleteRequest request,
                               @AuthenticationPrincipal LoginUser user) {
        shopService.batchDelete(user, request.getGoodsIds());
        return R.ok();
    }

    @PostMapping("/cart/clear")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<Void> clearCart(@AuthenticationPrincipal LoginUser user) {
        shopService.clearCart(user);
        return R.ok();
    }

    @GetMapping("/requisition")
    @PreAuthorize("hasAuthority('shop:view')")
    public R<CartRequisition> requisition(@AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.requisition(user));
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAuthority('shop:cart')")
    public R<OrderResult> createOrder(@Valid @RequestBody OrderCreateRequest request,
                                      @AuthenticationPrincipal LoginUser user) {
        return R.ok(shopService.createOrder(user, request));
    }
}
