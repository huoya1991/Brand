package com.lxj.brandcollateral.order;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.order.dto.OrderDetail;
import com.lxj.brandcollateral.order.dto.OrderFilterOptions;
import com.lxj.brandcollateral.order.dto.OrderLogisticsView;
import com.lxj.brandcollateral.order.dto.OrderProgressItem;
import com.lxj.brandcollateral.order.dto.OrderQuery;
import com.lxj.brandcollateral.order.dto.OrderReceiptRequest;
import com.lxj.brandcollateral.order.dto.OrderRejectRequest;
import com.lxj.brandcollateral.order.dto.OrderRow;
import com.lxj.brandcollateral.order.dto.OrderShipRequest;
import com.lxj.brandcollateral.order.dto.OrderUpdateRequest;
import com.lxj.brandcollateral.order.dto.OrderUploadResult;
import com.lxj.brandcollateral.order.service.OrderService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('order:view')")
    public R<PageResult<OrderRow>> page(OrderQuery query, @AuthenticationPrincipal LoginUser user) {
        return R.ok(orderService.page(user, query));
    }

    @GetMapping("/filter-options")
    @PreAuthorize("hasAuthority('order:view')")
    public R<OrderFilterOptions> filterOptions() {
        return R.ok(orderService.filterOptions());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('order:view')")
    public R<OrderDetail> detail(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        return R.ok(orderService.detail(user, id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('order:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody OrderUpdateRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        orderService.update(id, request, user);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('order:delete')")
    public R<Void> delete(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        orderService.delete(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('order:accept')")
    public R<Void> accept(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        orderService.accept(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/produce")
    @PreAuthorize("hasAuthority('order:produce')")
    public R<Void> produce(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        orderService.produce(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/production-complete")
    @PreAuthorize("hasAuthority('order:produce')")
    public R<Void> finishProduction(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        orderService.finishProduction(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasAuthority('order:ship')")
    public R<Void> ship(@PathVariable Long id, @Valid @RequestBody OrderShipRequest request,
                        @AuthenticationPrincipal LoginUser user) {
        orderService.ship(id, request, user);
        return R.ok();
    }

    @PostMapping("/{id}/after-sale")
    @PreAuthorize("hasAuthority('order:add-logistics')")
    public R<Void> handleAfterSale(@PathVariable Long id, @Valid @RequestBody OrderShipRequest request,
                                   @AuthenticationPrincipal LoginUser user) {
        orderService.handleAfterSale(id, request, user);
        return R.ok();
    }

    @PostMapping("/{id}/sign")
    @PreAuthorize("hasAuthority('order:sign')")
    public R<Void> sign(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        orderService.sign(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('order:sign')")
    public R<Void> reject(@PathVariable Long id, @Valid @RequestBody OrderRejectRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        orderService.reject(id, request.reason(), user);
        return R.ok();
    }

    @PostMapping("/{id}/receipt")
    @PreAuthorize("hasAuthority('order:upload-receipt')")
    public R<Void> uploadReceipt(@PathVariable Long id, @Valid @RequestBody OrderReceiptRequest request,
                                 @AuthenticationPrincipal LoginUser user) {
        orderService.uploadReceipt(id, request, user);
        return R.ok();
    }

    @PostMapping("/upload")
    @PreAuthorize("hasAuthority('order:upload-receipt')")
    public R<OrderUploadResult> upload(@RequestParam("file") MultipartFile file) {
        String objectKey = orderService.storeReceiptFile(file);
        return R.ok(new OrderUploadResult(objectKey, file.getOriginalFilename()));
    }

    @GetMapping("/{id}/logistics")
    @PreAuthorize("hasAuthority('order:view')")
    public R<List<OrderLogisticsView>> logistics(@PathVariable Long id,
                                                 @AuthenticationPrincipal LoginUser user) {
        return R.ok(orderService.logistics(id, user));
    }

    @GetMapping("/{id}/progress")
    @PreAuthorize("hasAuthority('order:view')")
    public R<List<OrderProgressItem>> progress(@PathVariable Long id,
                                               @AuthenticationPrincipal LoginUser user) {
        return R.ok(orderService.progress(id, user));
    }
}
