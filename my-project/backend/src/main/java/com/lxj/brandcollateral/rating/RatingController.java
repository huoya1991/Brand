package com.lxj.brandcollateral.rating;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.rating.dto.EvaluableOrderRow;
import com.lxj.brandcollateral.rating.dto.EvaluationRow;
import com.lxj.brandcollateral.rating.dto.LeaderboardRow;
import com.lxj.brandcollateral.rating.dto.RatingQuery;
import com.lxj.brandcollateral.rating.dto.RatingReplyRequest;
import com.lxj.brandcollateral.rating.dto.RatingSubmitRequest;
import com.lxj.brandcollateral.rating.service.RatingService;
import com.lxj.brandcollateral.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping("/leaderboard")
    @PreAuthorize("hasAuthority('rating:view')")
    public R<List<LeaderboardRow>> leaderboard(@RequestParam(required = false) String keyword) {
        return R.ok(ratingService.leaderboard(keyword));
    }

    @GetMapping("/suppliers/{supplierId}/orders")
    @PreAuthorize("hasAuthority('rating:view')")
    public R<PageResult<EvaluableOrderRow>> supplierOrders(@PathVariable Long supplierId, RatingQuery query,
                                                           @AuthenticationPrincipal LoginUser user) {
        return R.ok(ratingService.supplierOrders(supplierId, query, user));
    }

    @GetMapping("/orders/{orderId}/evaluations")
    @PreAuthorize("hasAuthority('rating:view')")
    public R<List<EvaluationRow>> orderEvaluations(@PathVariable Long orderId) {
        return R.ok(ratingService.orderEvaluations(orderId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('rating:submit')")
    public R<Long> submit(@Valid @RequestBody RatingSubmitRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(ratingService.submit(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('rating:submit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody RatingSubmitRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        ratingService.update(id, request, user);
        return R.ok();
    }

    @PostMapping("/{id}/reply")
    @PreAuthorize("hasAuthority('rating:reply')")
    public R<Void> reply(@PathVariable Long id, @Valid @RequestBody RatingReplyRequest request,
                         @AuthenticationPrincipal LoginUser user) {
        ratingService.reply(id, request, user);
        return R.ok();
    }
}
