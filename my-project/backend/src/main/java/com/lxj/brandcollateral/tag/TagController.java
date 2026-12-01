package com.lxj.brandcollateral.tag;

import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.tag.dto.StatusRequest;
import com.lxj.brandcollateral.tag.dto.TagSaveRequest;
import com.lxj.brandcollateral.tag.dto.TagTypeView;
import com.lxj.brandcollateral.tag.dto.TagValueView;
import com.lxj.brandcollateral.tag.dto.TypeSaveRequest;
import com.lxj.brandcollateral.tag.service.TagService;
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

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping("/types")
    @PreAuthorize("hasAuthority('tag:view')")
    public R<List<TagTypeView>> types() {
        return R.ok(tagService.listTypes());
    }

    @PostMapping("/types")
    @PreAuthorize("hasAuthority('tag:create')")
    public R<Long> createType(@Valid @RequestBody TypeSaveRequest request) {
        return R.ok(tagService.createType(request));
    }

    @PutMapping("/types/{id}")
    @PreAuthorize("hasAuthority('tag:edit')")
    public R<Void> updateType(@PathVariable Long id, @Valid @RequestBody TypeSaveRequest request) {
        tagService.updateType(id, request);
        return R.ok();
    }

    @PutMapping("/types/{id}/status")
    @PreAuthorize("hasAuthority('tag:edit')")
    public R<Void> updateTypeStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        tagService.updateTypeStatus(id, request.status());
        return R.ok();
    }

    @GetMapping("/values")
    @PreAuthorize("hasAuthority('tag:view')")
    public R<List<TagValueView>> values(@RequestParam(required = false) Long typeId,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String status) {
        return R.ok(tagService.listTags(typeId, keyword, status));
    }

    @PostMapping("/values")
    @PreAuthorize("hasAuthority('tag:create')")
    public R<Long> createValue(@Valid @RequestBody TagSaveRequest request,
                               @AuthenticationPrincipal LoginUser user) {
        return R.ok(tagService.createTag(request, user.getId()));
    }

    @PutMapping("/values/{id}")
    @PreAuthorize("hasAuthority('tag:edit')")
    public R<Void> updateValue(@PathVariable Long id, @Valid @RequestBody TagSaveRequest request) {
        tagService.updateTag(id, request);
        return R.ok();
    }

    @PutMapping("/values/{id}/status")
    @PreAuthorize("hasAuthority('tag:edit')")
    public R<Void> updateValueStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        tagService.updateTagStatus(id, request.status());
        return R.ok();
    }

    @DeleteMapping("/values/{id}")
    @PreAuthorize("hasAuthority('tag:delete')")
    public R<Void> deleteValue(@PathVariable Long id) {
        tagService.deleteTag(id);
        return R.ok();
    }
}
