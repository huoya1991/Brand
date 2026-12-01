package com.lxj.brandcollateral.goods;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.goods.dto.AuditRequest;
import com.lxj.brandcollateral.goods.dto.GoodsDetail;
import com.lxj.brandcollateral.goods.dto.GoodsImageRow;
import com.lxj.brandcollateral.goods.dto.GoodsImportResult;
import com.lxj.brandcollateral.goods.dto.GoodsOptions;
import com.lxj.brandcollateral.goods.dto.GoodsQuery;
import com.lxj.brandcollateral.goods.dto.GoodsRow;
import com.lxj.brandcollateral.goods.dto.GoodsSaveRequest;
import com.lxj.brandcollateral.goods.dto.GoodsStats;
import com.lxj.brandcollateral.goods.dto.RelStoreRequest;
import com.lxj.brandcollateral.goods.dto.RelSubRequest;
import com.lxj.brandcollateral.goods.service.GoodsExcelService;
import com.lxj.brandcollateral.goods.service.GoodsService;
import com.lxj.brandcollateral.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;
    private final GoodsExcelService goodsExcelService;

    public GoodsController(GoodsService goodsService, GoodsExcelService goodsExcelService) {
        this.goodsService = goodsService;
        this.goodsExcelService = goodsExcelService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('goods:view')")
    public R<PageResult<GoodsRow>> page(GoodsQuery query) {
        return R.ok(goodsService.page(query));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('goods:view')")
    public R<GoodsStats> stats() {
        return R.ok(goodsService.stats());
    }

    @GetMapping("/options")
    @PreAuthorize("hasAuthority('goods:view')")
    public R<GoodsOptions> options() {
        return R.ok(goodsService.options());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('goods:view')")
    public R<GoodsDetail> detail(@PathVariable Long id) {
        return R.ok(goodsService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('goods:create')")
    public R<Long> create(@Valid @RequestBody GoodsSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        return R.ok(goodsService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('goods:edit')")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody GoodsSaveRequest request,
                          @AuthenticationPrincipal LoginUser user) {
        goodsService.update(id, request, user);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('goods:delete')")
    public R<Void> delete(@PathVariable Long id) {
        goodsService.delete(id);
        return R.ok();
    }

    @PutMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('goods:audit')")
    public R<Void> audit(@PathVariable Long id, @RequestBody AuditRequest request,
                         @AuthenticationPrincipal LoginUser user) {
        goodsService.audit(id, request, user);
        return R.ok();
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('goods:shelf')")
    public R<Void> publish(@PathVariable Long id) {
        goodsService.publish(id);
        return R.ok();
    }

    @PutMapping("/{id}/offline")
    @PreAuthorize("hasAuthority('goods:shelf')")
    public R<Void> offline(@PathVariable Long id) {
        goodsService.offline(id);
        return R.ok();
    }

    @PutMapping("/batch/pass")
    @PreAuthorize("hasAuthority('goods:audit')")
    public R<Integer> batchPass(@AuthenticationPrincipal LoginUser user) {
        return R.ok(goodsService.batchPass(user));
    }

    @PutMapping("/batch/publish")
    @PreAuthorize("hasAuthority('goods:shelf')")
    public R<Integer> batchPublish() {
        return R.ok(goodsService.batchPublish());
    }

    @PutMapping("/batch/offline")
    @PreAuthorize("hasAuthority('goods:shelf')")
    public R<Integer> batchOffline() {
        return R.ok(goodsService.batchOffline());
    }

    @PutMapping("/{id}/stores")
    @PreAuthorize("hasAuthority('goods:relate-store')")
    public R<Void> relateStores(@PathVariable Long id, @RequestBody RelStoreRequest request,
                                @AuthenticationPrincipal LoginUser user) {
        goodsService.relateStores(id, request.getStoreNos(), user);
        return R.ok();
    }

    @PutMapping("/{id}/children")
    @PreAuthorize("hasAuthority('goods:relate-sub')")
    public R<Void> relateChildren(@PathVariable Long id, @RequestBody RelSubRequest request) {
        goodsService.relateChildren(id, request.getChildIds());
        return R.ok();
    }

    @PostMapping("/images")
    @PreAuthorize("hasAuthority('goods:create')")
    public R<GoodsImageRow> uploadImage(@RequestParam("file") MultipartFile file) {
        return R.ok(goodsService.uploadImage(file));
    }

    @GetMapping("/import/template")
    @PreAuthorize("hasAuthority('goods:import')")
    public ResponseEntity<byte[]> importTemplate() {
        byte[] data = goodsExcelService.buildTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("goods-import-template.xlsx", StandardCharsets.UTF_8).build());
        return new ResponseEntity<>(data, headers, HttpStatus.OK);
    }

    @PostMapping("/import")
    @PreAuthorize("hasAuthority('goods:import')")
    public R<GoodsImportResult> importExcel(@RequestParam("file") MultipartFile file,
                                            @AuthenticationPrincipal LoginUser user) {
        return R.ok(goodsExcelService.importExcel(file, user));
    }
}
