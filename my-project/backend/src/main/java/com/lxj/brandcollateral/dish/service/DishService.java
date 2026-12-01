package com.lxj.brandcollateral.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.dish.dto.DishDetail;
import com.lxj.brandcollateral.dish.dto.DishQuery;
import com.lxj.brandcollateral.dish.dto.DishRow;
import com.lxj.brandcollateral.dish.dto.DishSaveRequest;
import com.lxj.brandcollateral.dish.dto.StoreOption;
import com.lxj.brandcollateral.dish.entity.Dish;
import com.lxj.brandcollateral.dish.mapper.DishMapper;
import com.lxj.brandcollateral.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DishService {

    private static final int MAX_PAGE_SIZE = 50;

    private final DishMapper dishMapper;

    public DishService(DishMapper dishMapper) {
        this.dishMapper = dishMapper;
    }

    public PageResult<DishRow> page(DishQuery query) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Dish> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(Dish::getNameCn, kw).or().like(Dish::getNameEn, kw));
        }
        wrapper.eq(StringUtils.hasText(query.getStoreNo()), Dish::getStoreNo, query.getStoreNo())
                .orderByDesc(Dish::getUpdatedAt)
                .orderByDesc(Dish::getId);

        Page<Dish> result = dishMapper.selectPage(new Page<>(pageNo, size), wrapper);

        Map<String, String> storeNameMap = loadStoreNames(result.getRecords());
        List<DishRow> rows = result.getRecords().stream().map(d -> new DishRow(
                d.getId(), d.getStoreNo(), storeNameMap.getOrDefault(d.getStoreNo(), ""),
                d.getNameCn(), d.getNameEn(), d.getPrice(), d.getArchiveKey(), d.getUpdatedAt())).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public DishDetail detail(Long id) {
        Dish d = requireDish(id);
        Map<String, String> storeNameMap = loadStoreNames(List.of(d));
        return new DishDetail(d.getId(), d.getStoreNo(),
                storeNameMap.getOrDefault(d.getStoreNo(), ""),
                d.getNameCn(), d.getNameEn(), d.getPrice(), d.getArchiveKey(),
                d.getCreatedAt(), d.getUpdatedAt());
    }

    public List<StoreOption> storeOptions() {
        return dishMapper.selectAllStoreOptions().stream()
                .map(m -> new StoreOption((String) m.get("store_no"), (String) m.get("store_name")))
                .toList();
    }

    @Transactional
    public Long create(DishSaveRequest request, LoginUser user) {
        Dish dish = new Dish();
        applyFields(dish, request);
        dish.setStatus("enabled");
        dish.setCreatedBy(user.getId());
        dish.setUpdatedBy(user.getId());
        dishMapper.insert(dish);
        return dish.getId();
    }

    @Transactional
    public void update(Long id, DishSaveRequest request, LoginUser user) {
        Dish dish = requireDish(id);
        applyFields(dish, request);
        dish.setUpdatedBy(user.getId());
        dishMapper.updateById(dish);
    }

    @Transactional
    public void delete(Long id) {
        requireDish(id);
        dishMapper.deleteById(id);
    }

    private void applyFields(Dish dish, DishSaveRequest request) {
        dish.setStoreNo(request.getStoreNo().trim());
        dish.setNameCn(request.getNameCn().trim());
        dish.setNameEn(trimToNull(request.getNameEn()));
        dish.setPrice(request.getPrice());
        dish.setArchiveKey(trimToNull(request.getArchiveKey()));
    }

    private Map<String, String> loadStoreNames(List<Dish> dishes) {
        List<String> storeNos = dishes.stream().map(Dish::getStoreNo).distinct().toList();
        if (storeNos.isEmpty()) {
            return Map.of();
        }
        return dishMapper.selectStoreNames(storeNos).stream()
                .collect(Collectors.toMap(m -> (String) m.get("store_no"), m -> (String) m.get("store_name")));
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Dish requireDish(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜品不存在");
        }
        return dish;
    }
}
