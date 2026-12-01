package com.lxj.brandcollateral.order;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.order.dto.OrderDetail;
import com.lxj.brandcollateral.order.dto.OrderFilterOptions;
import com.lxj.brandcollateral.order.dto.OrderQuery;
import com.lxj.brandcollateral.order.dto.OrderRow;
import com.lxj.brandcollateral.order.service.OrderService;
import com.lxj.brandcollateral.security.LoginUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
