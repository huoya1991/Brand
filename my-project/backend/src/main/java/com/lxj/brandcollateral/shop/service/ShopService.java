package com.lxj.brandcollateral.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.common.file.FileStorageService;
import com.lxj.brandcollateral.goods.entity.Goods;
import com.lxj.brandcollateral.goods.mapper.GoodsImageMapper;
import com.lxj.brandcollateral.goods.mapper.GoodsMapper;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.shop.dto.CartAddRequest;
import com.lxj.brandcollateral.shop.dto.CartBatchRequest;
import com.lxj.brandcollateral.shop.dto.CartItemRow;
import com.lxj.brandcollateral.shop.dto.CartRequisition;
import com.lxj.brandcollateral.shop.dto.CartUpdateRequest;
import com.lxj.brandcollateral.shop.dto.OrderCreateRequest;
import com.lxj.brandcollateral.shop.dto.OrderResult;
import com.lxj.brandcollateral.shop.dto.ShopCatalog;
import com.lxj.brandcollateral.shop.dto.ShopDish;
import com.lxj.brandcollateral.shop.dto.ShopUploadResult;
import com.lxj.brandcollateral.shop.entity.Cart;
import com.lxj.brandcollateral.shop.entity.CartItem;
import com.lxj.brandcollateral.shop.entity.OrderItem;
import com.lxj.brandcollateral.shop.entity.Orders;
import com.lxj.brandcollateral.shop.mapper.CartItemMapper;
import com.lxj.brandcollateral.shop.mapper.CartMapper;
import com.lxj.brandcollateral.shop.mapper.OrderItemMapper;
import com.lxj.brandcollateral.shop.mapper.OrdersMapper;
import com.lxj.brandcollateral.shop.mapper.ShopMapper;
import com.lxj.brandcollateral.store.entity.StoreGoodsRel;
import com.lxj.brandcollateral.store.mapper.StoreGoodsRelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ShopService {

    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final BigDecimal SHIP_FEE_MIN = new BigDecimal("35");
    private static final BigDecimal SHIP_FEE = new BigDecimal("13");

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final StoreGoodsRelMapper storeGoodsRelMapper;
    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ShopMapper shopMapper;
    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ObjectMapper objectMapper;
    private final FileStorageService fileStorageService;

    public ShopService(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper,
                       StoreGoodsRelMapper storeGoodsRelMapper, CartMapper cartMapper,
                       CartItemMapper cartItemMapper, ShopMapper shopMapper,
                       OrdersMapper ordersMapper, OrderItemMapper orderItemMapper,
                       ObjectMapper objectMapper, FileStorageService fileStorageService) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.storeGoodsRelMapper = storeGoodsRelMapper;
        this.cartMapper = cartMapper;
        this.cartItemMapper = cartItemMapper;
        this.shopMapper = shopMapper;
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.objectMapper = objectMapper;
        this.fileStorageService = fileStorageService;
    }

    public ShopCatalog catalog(LoginUser user) {
        LambdaQueryWrapper<Goods> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Goods::getShelfStatus, "onshelf")
                .notInSql(Goods::getId, "SELECT child_id FROM goods_sub_rel");

        if ("store".equals(user.getRoleCode())) {
            String storeNo = user.getStoreNo();
            if (!StringUtils.hasText(storeNo)) {
                return new ShopCatalog(List.of(), packages(user, Set.of()));
            }
            List<Long> related = storeGoodsRelMapper.selectList(Wrappers.<StoreGoodsRel>lambdaQuery()
                            .eq(StoreGoodsRel::getStoreNo, storeNo))
                    .stream().map(StoreGoodsRel::getGoodsId).toList();
            if (related.isEmpty()) {
                return new ShopCatalog(List.of(), packages(user, Set.of()));
            }
            wrapper.in(Goods::getId, related);
        }
        wrapper.orderByDesc(Goods::getUpdatedAt).orderByDesc(Goods::getId);

        List<Goods> list = goodsMapper.selectList(wrapper);
        List<Long> ids = list.stream().map(Goods::getId).toList();
        Map<Long, String> imageMap = firstImageMap(ids);
        Set<Long> cartGoods = cartGoodsIds(user);

        List<ShopCatalog.ShopGoods> goods = new ArrayList<>();
        for (Goods g : list) {
            goods.add(toShopGoods(g, imageMap.get(g.getId()), cartGoods.contains(g.getId()), true));
        }
        return new ShopCatalog(goods, packages(user, cartGoods));
    }

    @Transactional
    public void addToCart(LoginUser user, CartAddRequest request) {
        Goods goods = goodsMapper.selectById(request.getGoodsId());
        if (goods == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物料不存在");
        }
        validateSize(goods, request);
        Cart cart = ensureCart(user);
        BigDecimal qty = request.getQty() == null || request.getQty().signum() <= 0
                ? BigDecimal.ONE : request.getQty();
        CartItem existing = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId())
                .eq(CartItem::getGoodsId, goods.getId()).last("LIMIT 1"));
        if (existing != null) {
            existing.setQty(qty);
            existing.setWidthMm(request.getWidth());
            existing.setHeightMm(request.getHeight());
            existing.setUnitPrice(goods.getPrice());
            existing.setCustomText(trimToNull(request.getCustomText()));
            existing.setRemark(trimToNull(request.getRemark()));
            existing.setFileKey(trimToNull(request.getFileKey()));
            cartItemMapper.updateById(existing);
        } else {
            CartItem item = new CartItem();
            item.setCartId(cart.getId());
            item.setGoodsId(goods.getId());
            item.setQty(qty);
            item.setWidthMm(request.getWidth());
            item.setHeightMm(request.getHeight());
            item.setUnitPrice(goods.getPrice());
            item.setCustomText(trimToNull(request.getCustomText()));
            item.setRemark(trimToNull(request.getRemark()));
            item.setFileKey(trimToNull(request.getFileKey()));
            cartItemMapper.insert(item);
        }
    }

    @Transactional
    public void addBatch(LoginUser user, CartBatchRequest request) {
        if (request.getItems() == null) {
            return;
        }
        for (CartBatchRequest.Line line : request.getItems()) {
            if (line.getGoodsId() == null) {
                continue;
            }
            CartAddRequest req = new CartAddRequest();
            req.setGoodsId(line.getGoodsId());
            req.setQty(line.getQty());
            req.setWidth(line.getWidth());
            req.setHeight(line.getHeight());
            req.setCustomText(line.getCustomText());
            req.setRemark(line.getRemark());
            req.setFileKey(line.getFileKey());
            addToCart(user, req);
        }
    }

    @Transactional
    public void removeFromCart(LoginUser user, Long goodsId) {
        Cart cart = findCart(user);
        if (cart == null) {
            return;
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId())
                .eq(CartItem::getGoodsId, goodsId));
    }

    public long cartCount(LoginUser user) {
        Cart cart = findCart(user);
        if (cart == null) {
            return 0;
        }
        return cartItemMapper.selectCount(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId()));
    }

    public List<ShopDish> dishes(LoginUser user, String keyword) {
        String storeNo = "store".equals(user.getRoleCode()) ? user.getStoreNo() : null;
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return shopMapper.selectDishes(storeNo, kw).stream().map(m -> new ShopDish(
                toLong(v(m, "id")), str(v(m, "storeNo")), str(v(m, "storeName")),
                str(v(m, "nameCn")), str(v(m, "nameEn")), toDecimal(v(m, "price")))).toList();
    }

    public ShopUploadResult uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择要上传的图片");
        }
        if (!IMAGE_TYPES.contains(file.getContentType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "二维码仅支持 JPG / PNG 格式");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单张图片不能超过 5MB");
        }
        FileStorageService.StoredFile stored = fileStorageService.store(file, "shop");
        return new ShopUploadResult(stored.objectKey(), "/uploads/" + stored.objectKey());
    }

    public List<CartItemRow> cartItems(LoginUser user) {
        Cart cart = findCart(user);
        if (cart == null) {
            return List.of();
        }
        List<CartItem> items = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId()).orderByAsc(CartItem::getId));
        if (items.isEmpty()) {
            return List.of();
        }
        List<Long> goodsIds = items.stream().map(CartItem::getGoodsId).distinct().toList();
        Map<Long, Goods> goodsMap = goodsMapper.selectBatchIds(goodsIds).stream()
                .collect(Collectors.toMap(Goods::getId, g -> g));
        Map<Long, String> imgMap = firstImageMap(goodsIds);
        List<CartItemRow> rows = new ArrayList<>();
        for (CartItem it : items) {
            Goods g = goodsMap.get(it.getGoodsId());
            if (g == null) {
                continue;
            }
            BigDecimal price = it.getUnitPrice() == null ? g.getPrice() : it.getUnitPrice();
            String fileUrl = it.getFileKey() == null ? null : "/uploads/" + it.getFileKey();
            Integer width = it.getWidthMm() != null ? it.getWidthMm() : g.getWidthMm();
            Integer height = it.getHeightMm() != null ? it.getHeightMm() : g.getHeightMm();
            rows.add(new CartItemRow(g.getId(), g.getGoodsNo(), g.getGoodsName(), g.getMode(), g.getGoodsType(),
                    width, height, price, g.getUnit(), it.getQty(), it.getCustomText(),
                    it.getFileKey(), fileUrl, imgMap.get(g.getId())));
        }
        return rows;
    }

    @Transactional
    public void updateCartItem(LoginUser user, Long goodsId, CartUpdateRequest request) {
        Cart cart = findCart(user);
        if (cart == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "购物车中不存在该物料");
        }
        CartItem item = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId()).eq(CartItem::getGoodsId, goodsId).last("LIMIT 1"));
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "购物车中不存在该物料");
        }
        if (request.getQty() != null && request.getQty().signum() > 0) {
            item.setQty(request.getQty());
        }
        item.setCustomText(trimToNull(request.getCustomText()));
        cartItemMapper.updateById(item);
    }

    @Transactional
    public void batchDelete(LoginUser user, List<Long> goodsIds) {
        Cart cart = findCart(user);
        if (cart == null || goodsIds == null || goodsIds.isEmpty()) {
            return;
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getCartId, cart.getId()).in(CartItem::getGoodsId, goodsIds));
    }

    @Transactional
    public void clearCart(LoginUser user) {
        Cart cart = findCart(user);
        if (cart == null) {
            return;
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getCartId, cart.getId()));
    }

    public CartRequisition requisition(LoginUser user) {
        List<CartRequisition.StoreOption> pool = shopMapper.selectStorePool().stream()
                .map(m -> new CartRequisition.StoreOption(str(v(m, "storeNo")), str(v(m, "storeName")),
                        str(v(m, "ownerName")))).toList();
        if ("store".equals(user.getRoleCode())) {
            String storeNo = user.getStoreNo();
            List<CartRequisition.StoreOption> mine = pool.stream()
                    .filter(s -> s.storeNo() != null && s.storeNo().equals(storeNo)).toList();
            String owner = mine.isEmpty() || !StringUtils.hasText(mine.get(0).ownerName())
                    ? (user.getRealName() == null ? "" : user.getRealName()) : mine.get(0).ownerName();
            return new CartRequisition(true, mine, owner);
        }
        return new CartRequisition(false, pool, "");
    }

    @Transactional
    public OrderResult createOrder(LoginUser user, OrderCreateRequest request) {
        Cart cart = findCart(user);
        List<CartItem> items = cart == null ? List.of() : cartItemMapper.selectList(
                Wrappers.<CartItem>lambdaQuery().eq(CartItem::getCartId, cart.getId()).orderByAsc(CartItem::getId));
        if (items.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "购物车为空，无法生成订单");
        }
        List<Long> goodsIds = items.stream().map(CartItem::getGoodsId).distinct().toList();
        Map<Long, Goods> goodsMap = goodsMapper.selectBatchIds(goodsIds).stream()
                .collect(Collectors.toMap(Goods::getId, g -> g));
        Map<Long, String> imgMap = firstImageMap(goodsIds);

        BigDecimal material = BigDecimal.ZERO;
        int qtyTotal = 0;
        for (CartItem it : items) {
            Goods g = goodsMap.get(it.getGoodsId());
            BigDecimal price = it.getUnitPrice() != null ? it.getUnitPrice()
                    : (g == null ? BigDecimal.ZERO : g.getPrice());
            material = material.add(price.multiply(it.getQty()));
            qtyTotal += it.getQty().intValue();
        }
        BigDecimal ship = material.compareTo(SHIP_FEE_MIN) < 0 ? SHIP_FEE : BigDecimal.ZERO;
        BigDecimal total = material.add(ship);

        LocalDate today = LocalDate.now();
        String ymd = today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String compact = today.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String storeName = shopMapper.selectStorePool().stream()
                .filter(m -> request.getStoreNo().equals(str(v(m, "storeNo"))))
                .map(m -> str(v(m, "storeName"))).findFirst().orElse("");
        String orderName = compact + "-" + request.getStoreNo() + "-" + storeName + "-店铺订购";
        long seq = ordersMapper.selectCount(Wrappers.<Orders>lambdaQuery()
                .likeRight(Orders::getOrderNo, ymd)) + 19;
        String orderNo = ymd + "-" + String.format("%04d", seq);

        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setOrderName(orderName);
        order.setStoreNo(request.getStoreNo());
        order.setOrdererId(user.getId());
        order.setReqStoreNo(request.getStoreNo());
        order.setReqName(request.getReqName());
        order.setArriveDate(request.getArriveDate());
        order.setProjectType("STORE_ORDER");
        order.setProjectName(orderName);
        order.setOrderKind("normal");
        order.setNeedInstall(0);
        order.setStatus("PENDING_ACCEPT");
        order.setOrderStage("requisition");
        order.setMaterialFee(material);
        order.setShipFee(ship);
        order.setTotalFee(total);
        order.setRemark(trimToNull(request.getRemark()));
        order.setIdempotencyKey(trimToNull(request.getIdempotencyKey()));
        order.setVersion(0);
        order.setCreatedBy(user.getId());
        order.setUpdatedBy(user.getId());
        ordersMapper.insert(order);

        for (CartItem it : items) {
            Goods g = goodsMap.get(it.getGoodsId());
            BigDecimal price = it.getUnitPrice() != null ? it.getUnitPrice()
                    : (g == null ? BigDecimal.ZERO : g.getPrice());
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setGoodsId(it.getGoodsId());
            Integer width = it.getWidthMm() != null ? it.getWidthMm() : (g == null ? null : g.getWidthMm());
            Integer height = it.getHeightMm() != null ? it.getHeightMm() : (g == null ? null : g.getHeightMm());
            oi.setGoodsSnapshot(snapshot(g, imgMap, width, height));
            oi.setQty(it.getQty());
            oi.setUnitPrice(price);
            oi.setSubtotal(price.multiply(it.getQty()));
            oi.setCustomText(it.getCustomText());
            oi.setFileKey(it.getFileKey());
            oi.setRemark(it.getRemark());
            orderItemMapper.insert(oi);
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getCartId, cart.getId()));

        return new OrderResult(order.getId(), orderNo, orderName, material, ship, total, qtyTotal);
    }

    private String snapshot(Goods g, Map<Long, String> imgMap, Integer width, Integer height) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (g != null) {
            map.put("name", g.getGoodsName());
            map.put("code", g.getGoodsNo());
            map.put("price", g.getPrice());
            map.put("unit", g.getUnit());
            map.put("width", width);
            map.put("height", height);
            map.put("imageUrl", imgMap.get(g.getId()));
        }
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }

    private void validateSize(Goods goods, CartAddRequest request) {
        if (!"custom".equals(goods.getGoodsType())) {
            return;
        }
        validateOne("宽度", goods.getWidthOp(), goods.getWidthMm(), request.getWidth());
        validateOne("高度", goods.getHeightOp(), goods.getHeightMm(), request.getHeight());
    }

    private void validateOne(String label, String op, Integer required, Integer actual) {
        if (required == null || actual == null) {
            return;
        }
        String o = op == null ? "EQ" : op;
        boolean ok;
        String text;
        if ("GT".equals(o)) {
            ok = actual > required;
            text = label + "要求大于 " + required + "mm";
        } else if ("GE".equals(o)) {
            ok = actual >= required;
            text = label + "要求大于等于 " + required + "mm";
        } else {
            ok = actual.intValue() == required.intValue();
            text = label + "要求等于 " + required + "mm";
        }
        if (!ok) {
            throw new BizException(ErrorCode.BAD_REQUEST, text);
        }
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number n ? n.intValue() : Integer.parseInt(value.toString());
    }

    private ShopCatalog.ShopGoods toShopGoods(Goods g, String imageUrl, boolean inCart, boolean withChildren) {
        List<ShopCatalog.ShopChild> children = withChildren ? childrenOf(g.getId()) : List.of();
        return new ShopCatalog.ShopGoods(g.getId(), g.getGoodsNo(), g.getGoodsName(), g.getGoodsType(),
                g.getMode(), split(g.getArea()), split(g.getTags()), g.getPrice(), g.getUnit(), g.getRemark(),
                split(g.getCustomText()), imageUrl, inCart, children,
                g.getWidthMm(), g.getHeightMm(), g.getWidthOp(), g.getHeightOp());
    }

    private List<ShopCatalog.ShopChild> childrenOf(Long parentId) {
        return goodsMapper.selectChildren(parentId).stream().map(m -> new ShopCatalog.ShopChild(
                toLong(v(m, "id")), str(v(m, "goodsNo")), str(v(m, "goodsName")), str(v(m, "goodsType")),
                toDecimal(v(m, "price")), str(v(m, "unit")), List.of(),
                toInt(v(m, "widthMm")), toInt(v(m, "heightMm")),
                str(v(m, "widthOp")), str(v(m, "heightOp")))).toList();
    }

    /**
     * 已上架推荐包。命中规则（Q-06，三条件取「或」）：
     * 未配置战队与店模式时对全体报货人员可见；已配置时按当前报货人员的战队 / 店模式 / 门店标签匹配，
     * 任一命中即展示；未绑定门店的账号不做范围限制。
     */
    private List<ShopCatalog.ShopPackage> packages(LoginUser user, Set<Long> cartGoods) {
        List<Map<String, Object>> pkgs = shopMapper.selectShelfPackages();
        if (pkgs.isEmpty()) {
            return List.of();
        }
        List<Long> ids = pkgs.stream().map(m -> toLong(v(m, "id"))).toList();

        Map<Long, List<ShopCatalog.ShopGoods>> goodsMap = new HashMap<>();
        for (Map<String, Object> row : shopMapper.selectPackageGoods(ids)) {
            Long pid = toLong(v(row, "packageId"));
            Long gid = toLong(v(row, "id"));
            goodsMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(new ShopCatalog.ShopGoods(
                    gid, str(v(row, "goodsNo")), str(v(row, "goodsName")), str(v(row, "goodsType")),
                    str(v(row, "mode")), split(str(v(row, "area"))), split(str(v(row, "tags"))),
                    toDecimal(v(row, "price")), str(v(row, "unit")), null,
                    split(str(v(row, "customText"))), null, cartGoods.contains(gid), List.of(),
                    toInt(v(row, "widthMm")), toInt(v(row, "heightMm")),
                    str(v(row, "widthOp")), str(v(row, "heightOp"))));
        }

        StoreScope scope = storeScope(user);
        List<ShopCatalog.ShopPackage> result = new ArrayList<>();
        for (Map<String, Object> p : pkgs) {
            List<String> tags = split(str(v(p, "tags")));
            if (!hitScope(scope, readList(str(v(p, "teamCodes"))), readList(str(v(p, "storeModes"))), tags)) {
                continue;
            }
            Long pid = toLong(v(p, "id"));
            List<ShopCatalog.ShopGoods> goods = goodsMap.getOrDefault(pid, List.of());
            BigDecimal refPrice = goods.stream().map(ShopCatalog.ShopGoods::price)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            result.add(new ShopCatalog.ShopPackage(pid, str(v(p, "name")), tags, goods.size(), refPrice, goods));
        }
        return result;
    }

    private record StoreScope(String team, String mode, List<String> tags) {
    }

    private StoreScope storeScope(LoginUser user) {
        String storeNo = user.getStoreNo();
        if (!StringUtils.hasText(storeNo)) {
            return null;
        }
        Map<String, Object> row = shopMapper.selectStoreScope(storeNo);
        if (row == null) {
            return null;
        }
        return new StoreScope(str(v(row, "team")), str(v(row, "storeMode")),
                shopMapper.selectStoreTagNames(storeNo));
    }

    private boolean hitScope(StoreScope scope, List<String> teams, List<String> modes, List<String> tags) {
        if (teams.isEmpty() && modes.isEmpty()) {
            return true;
        }
        if (scope == null) {
            // 未绑定门店的账号（集团/市场部等）不做范围限制，便于查看与代报货
            return true;
        }
        if (scope.team() != null && teams.contains(scope.team())) {
            return true;
        }
        if (scope.mode() != null && modes.contains(scope.mode())) {
            return true;
        }
        return tags.stream().anyMatch(scope.tags()::contains);
    }

    private List<String> readList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<Long, String> firstImageMap(List<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (Map<String, Object> row : goodsImageMapper.selectByGoodsIds(ids)) {
            Long gid = toLong(v(row, "goodsId"));
            if (!map.containsKey(gid)) {
                map.put(gid, "/uploads/" + v(row, "objectKey"));
            }
        }
        return map;
    }

    private Set<Long> cartGoodsIds(LoginUser user) {
        Cart cart = findCart(user);
        if (cart == null) {
            return new HashSet<>();
        }
        return cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                        .eq(CartItem::getCartId, cart.getId()))
                .stream().map(CartItem::getGoodsId).collect(Collectors.toSet());
    }

    private Cart findCart(LoginUser user) {
        String storeNo = user.getStoreNo() == null ? "" : user.getStoreNo();
        return cartMapper.selectOne(Wrappers.<Cart>lambdaQuery()
                .eq(Cart::getUserId, user.getId())
                .eq(Cart::getStoreNo, storeNo).last("LIMIT 1"));
    }

    private Cart ensureCart(LoginUser user) {
        Cart cart = findCart(user);
        if (cart != null) {
            return cart;
        }
        cart = new Cart();
        cart.setUserId(user.getId());
        cart.setStoreNo(user.getStoreNo() == null ? "" : user.getStoreNo());
        cartMapper.insert(cart);
        return cart;
    }

    private List<String> split(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        return Arrays.stream(text.split("[,，、]"))
                .map(String::trim).filter(StringUtils::hasText).collect(Collectors.toList());
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Object v(Map<String, Object> map, String key) {
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getKey().equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private String str(Object value) {
        return value == null ? null : value.toString();
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        return value instanceof Number n ? n.longValue() : Long.parseLong(value.toString());
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal b) {
            return b;
        }
        return new BigDecimal(value.toString());
    }
}
