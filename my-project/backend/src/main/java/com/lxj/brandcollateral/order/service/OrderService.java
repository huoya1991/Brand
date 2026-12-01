package com.lxj.brandcollateral.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.common.file.FileStorageService;
import com.lxj.brandcollateral.order.dto.OrderDetail;
import com.lxj.brandcollateral.order.dto.OrderFilterOptions;
import com.lxj.brandcollateral.order.dto.OrderItemView;
import com.lxj.brandcollateral.order.dto.OrderLogisticsView;
import com.lxj.brandcollateral.order.dto.OrderProgressItem;
import com.lxj.brandcollateral.order.dto.OrderQuery;
import com.lxj.brandcollateral.order.dto.OrderReceiptRequest;
import com.lxj.brandcollateral.order.dto.OrderRow;
import com.lxj.brandcollateral.order.dto.OrderShipRequest;
import com.lxj.brandcollateral.order.dto.OrderTraceView;
import com.lxj.brandcollateral.order.dto.OrderUpdateRequest;
import com.lxj.brandcollateral.order.entity.LogisticsTrace;
import com.lxj.brandcollateral.order.entity.OrderLogistics;
import com.lxj.brandcollateral.order.entity.OrderStatusLog;
import com.lxj.brandcollateral.order.entity.SignReceipt;
import com.lxj.brandcollateral.order.mapper.LogisticsTraceMapper;
import com.lxj.brandcollateral.order.mapper.OrderLogisticsMapper;
import com.lxj.brandcollateral.order.mapper.OrderStatusLogMapper;
import com.lxj.brandcollateral.order.mapper.SignReceiptMapper;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.shop.entity.OrderItem;
import com.lxj.brandcollateral.shop.entity.Orders;
import com.lxj.brandcollateral.shop.mapper.OrderItemMapper;
import com.lxj.brandcollateral.shop.mapper.OrdersMapper;
import com.lxj.brandcollateral.store.entity.Store;
import com.lxj.brandcollateral.store.mapper.StoreMapper;
import com.lxj.brandcollateral.supplier.entity.Supplier;
import com.lxj.brandcollateral.supplier.mapper.SupplierMapper;
import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 订单中心查询：列表按原型展示门店信息、项目名称、状态、下单人、到店时间、费用与需求人；
 * 数据范围按角色隔离（门店仅本店、供应商仅本厂）。
 */
@Service
public class OrderService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> SUPPLIER_ROLES = Set.of("supplier", "factory");

    private static final String STATUS_PENDING_ACCEPT = "PENDING_ACCEPT";
    private static final String STATUS_ACCEPTED = "ACCEPTED";
    private static final String STATUS_PRODUCING = "PRODUCING";
    private static final String STATUS_PENDING_SHIP = "PENDING_SHIP";
    private static final String STATUS_SHIPPED = "SHIPPED";
    private static final String STATUS_PENDING_SIGN = "PENDING_SIGN";
    private static final String STATUS_PENDING_SIGN_RECEIPT = "PENDING_SIGN_RECEIPT";
    private static final String STATUS_PENDING_AFTER_CONFIRM = "PENDING_AFTER_CONFIRM";
    private static final String STATUS_PENDING_AFTER_HANDLE = "PENDING_AFTER_HANDLE";
    private static final String STATUS_PENDING_SUPPLIER_RECON = "PENDING_SUPPLIER_RECON";
    private static final String STAGE_FULFILLMENT = "fulfillment";
    private static final String STAGE_RECON = "recon";

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final StoreMapper storeMapper;
    private final SupplierMapper supplierMapper;
    private final SysUserMapper sysUserMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;
    private final OrderLogisticsMapper orderLogisticsMapper;
    private final LogisticsTraceMapper logisticsTraceMapper;
    private final SignReceiptMapper signReceiptMapper;
    private final FileStorageService fileStorageService;
    private final ObjectMapper objectMapper;

    public OrderService(OrdersMapper ordersMapper, OrderItemMapper orderItemMapper,
                        StoreMapper storeMapper, SupplierMapper supplierMapper,
                        SysUserMapper sysUserMapper, OrderStatusLogMapper orderStatusLogMapper,
                        OrderLogisticsMapper orderLogisticsMapper, LogisticsTraceMapper logisticsTraceMapper,
                        SignReceiptMapper signReceiptMapper, FileStorageService fileStorageService,
                        ObjectMapper objectMapper) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.storeMapper = storeMapper;
        this.supplierMapper = supplierMapper;
        this.sysUserMapper = sysUserMapper;
        this.orderStatusLogMapper = orderStatusLogMapper;
        this.orderLogisticsMapper = orderLogisticsMapper;
        this.logisticsTraceMapper = logisticsTraceMapper;
        this.signReceiptMapper = signReceiptMapper;
        this.fileStorageService = fileStorageService;
        this.objectMapper = objectMapper;
    }

    public OrderFilterOptions filterOptions() {
        return new OrderFilterOptions(storeMapper.selectTeams(), storeMapper.selectSupplierOptions());
    }

    /** 接单前编辑订单（下单人或超级管理员） */
    public void update(Long id, OrderUpdateRequest request, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireEditable(order, user);
        order.setReqName(trimToNull(request.reqName()));
        order.setArriveDate(request.arriveDate());
        order.setRemark(trimToNull(request.remark()));
        order.setUpdatedBy(user.getId());
        ordersMapper.updateById(order);
    }

    /** 接单前删除订单（逻辑删除） */
    public void delete(Long id, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireEditable(order, user);
        ordersMapper.deleteById(order.getId());
    }

    public void accept(Long id, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireStatus(order, STATUS_PENDING_ACCEPT, "当前订单状态不可接单");
        transition(order, STATUS_ACCEPTED, STAGE_FULFILLMENT, "供应商接单", null, user);
    }

    public void produce(Long id, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireStatus(order, STATUS_ACCEPTED, "当前订单状态不可开始生产");
        transition(order, STATUS_PRODUCING, STAGE_FULFILLMENT, "开始生产", null, user);
    }

    public void finishProduction(Long id, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireStatus(order, STATUS_PRODUCING, "当前订单状态不可完成生产");
        transition(order, STATUS_PENDING_SHIP, STAGE_FULFILLMENT, "生产完成", null, user);
    }

    public void ship(Long id, OrderShipRequest request, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireStatus(order, STATUS_PENDING_SHIP, "当前订单状态不可发货");
        addLogistics(order, request, user, "已发货");
        transition(order, STATUS_SHIPPED, STAGE_FULFILLMENT, "发货", shipRemark(request), user);
    }

    /** 售后处理：供应商重新发货，原订单回到已发货，不重复计费 */
    public void handleAfterSale(Long id, OrderShipRequest request, LoginUser user) {
        Orders order = requireOrder(id, user);
        if (!Set.of(STATUS_PENDING_AFTER_CONFIRM, STATUS_PENDING_AFTER_HANDLE).contains(order.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前订单状态不可进行售后处理");
        }
        addLogistics(order, request, user, "售后补发已发货");
        transition(order, STATUS_SHIPPED, STAGE_FULFILLMENT, "售后补发发货", shipRemark(request), user);
    }

    public void sign(Long id, LoginUser user) {
        Orders order = requireOrder(id, user);
        if (!Set.of(STATUS_SHIPPED, STATUS_PENDING_SIGN).contains(order.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前订单状态不可签收");
        }
        transition(order, STATUS_PENDING_SIGN_RECEIPT, STAGE_FULFILLMENT, "门店签收", null, user);
    }

    /** 门店签收驳回：物料破损/缺件/错发，转售后确认 */
    public void reject(Long id, String reason, LoginUser user) {
        Orders order = requireOrder(id, user);
        if (!Set.of(STATUS_SHIPPED, STATUS_PENDING_SIGN).contains(order.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前订单状态不可驳回");
        }
        transition(order, STATUS_PENDING_AFTER_CONFIRM, STAGE_FULFILLMENT, "门店驳回", reason, user);
    }

    /** 上传签收单后进入供应商对账环节 */
    public void uploadReceipt(Long id, OrderReceiptRequest request, LoginUser user) {
        Orders order = requireOrder(id, user);
        requireStatus(order, STATUS_PENDING_SIGN_RECEIPT, "当前订单状态不可上传签收单");
        signReceiptMapper.update(null, Wrappers.<SignReceipt>lambdaUpdate()
                .eq(SignReceipt::getOrderId, id).set(SignReceipt::getIsLatest, 0));
        SignReceipt receipt = new SignReceipt();
        receipt.setOrderId(id);
        receipt.setSource("self");
        receipt.setFileKey(request.fileKey());
        receipt.setSignedAt(LocalDateTime.now());
        receipt.setIsLatest(1);
        receipt.setUploaderId(user.getId());
        signReceiptMapper.insert(receipt);
        transition(order, STATUS_PENDING_SUPPLIER_RECON, STAGE_RECON, "上传签收单",
                request.fileName(), user);
    }

    public List<OrderLogisticsView> logistics(Long id, LoginUser user) {
        requireOrder(id, user);
        List<OrderLogistics> records = orderLogisticsMapper.selectList(Wrappers.<OrderLogistics>lambdaQuery()
                .eq(OrderLogistics::getOrderId, id).orderByDesc(OrderLogistics::getCreatedAt));
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> ids = records.stream().map(OrderLogistics::getId).toList();
        Map<Long, List<LogisticsTrace>> traceMap = logisticsTraceMapper.selectList(
                        Wrappers.<LogisticsTrace>lambdaQuery().in(LogisticsTrace::getLogisticsId, ids)
                                .orderByAsc(LogisticsTrace::getTraceTime))
                .stream().collect(Collectors.groupingBy(LogisticsTrace::getLogisticsId));
        return records.stream().map(item -> new OrderLogisticsView(item.getId(), item.getShipMode(),
                item.getExpressCompany(), item.getTrackingNo(), item.getPickupTime(), item.getStatus(),
                item.getRemark(), item.getCreatedAt(),
                traceMap.getOrDefault(item.getId(), List.of()).stream()
                        .map(t -> new OrderTraceView(t.getTraceTime(), t.getContent())).toList())).toList();
    }

    public List<OrderProgressItem> progress(Long id, LoginUser user) {
        requireOrder(id, user);
        return orderStatusLogMapper.selectList(Wrappers.<OrderStatusLog>lambdaQuery()
                        .eq(OrderStatusLog::getOrderId, id).orderByAsc(OrderStatusLog::getCreatedAt))
                .stream().map(log -> new OrderProgressItem(log.getFromStatus(), log.getToStatus(),
                        log.getAction(), log.getOperatorName(), log.getRemark(), log.getCreatedAt()))
                .toList();
    }

    public String storeReceiptFile(org.springframework.web.multipart.MultipartFile file) {
        return fileStorageService.store(file, "receipts").objectKey();
    }

    private Orders requireOrder(Long id, LoginUser user) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        checkDataScope(order, user);
        return order;
    }

    /** 接单前（待接单/已接单）仅下单人本人或超级管理员可编辑、删除 */
    private void requireEditable(Orders order, LoginUser user) {
        if (!Set.of(STATUS_PENDING_ACCEPT, STATUS_ACCEPTED).contains(order.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "订单已进入履约环节，不可编辑或删除");
        }
        if (!"admin".equals(user.getRoleCode()) && !Objects.equals(order.getOrdererId(), user.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅下单人可编辑或删除该订单");
        }
    }

    private void requireStatus(Orders order, String expected, String message) {
        if (!expected.equals(order.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
    }

    private void transition(Orders order, String toStatus, String stage, String action, String remark,
                            LoginUser user) {
        String fromStatus = order.getStatus();
        order.setStatus(toStatus);
        order.setOrderStage(stage);
        order.setUpdatedBy(user.getId());
        ordersMapper.updateById(order);

        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(order.getId());
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setAction(action);
        log.setOperatorId(user.getId());
        log.setOperatorName(user.getRealName());
        log.setRemark(remark);
        orderStatusLogMapper.insert(log);
    }

    private void addLogistics(Orders order, OrderShipRequest request, LoginUser user, String traceContent) {
        if ("express".equals(request.shipMode())) {
            if (!StringUtils.hasText(request.expressCompany())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "请选择物流方式");
            }
        }
        OrderLogistics logistics = new OrderLogistics();
        logistics.setOrderId(order.getId());
        logistics.setShipMode(request.shipMode());
        logistics.setExpressCompany(trimToNull(request.expressCompany()));
        logistics.setTrackingNo(StringUtils.hasText(request.trackingNo()) ? request.trackingNo().trim()
                : "SF" + System.currentTimeMillis());
        logistics.setPickupTime(request.pickupTime());
        logistics.setStatus("shipped");
        logistics.setRemark(trimToNull(request.remark()));
        logistics.setCreatedBy(user.getId());
        orderLogisticsMapper.insert(logistics);

        LogisticsTrace trace = new LogisticsTrace();
        trace.setLogisticsId(logistics.getId());
        trace.setTraceTime(LocalDateTime.now());
        trace.setContent("express".equals(request.shipMode())
                ? traceContent + "（" + request.expressCompany() + " " + logistics.getTrackingNo() + "）"
                : traceContent + "（自配送）");
        logisticsTraceMapper.insert(trace);
    }

    private String shipRemark(OrderShipRequest request) {
        if (!StringUtils.hasText(request.remark())) {
            return null;
        }
        return request.remark().trim();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    public PageResult<OrderRow> page(LoginUser user, OrderQuery query) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Orders> wrapper = Wrappers.lambdaQuery();
        applyDataScope(wrapper, user);

        if (!applyFilters(wrapper, query)) {
            return new PageResult<>(0, List.of());
        }

        wrapper.orderByDesc(Orders::getCreatedAt).orderByDesc(Orders::getId);
        Page<Orders> result = ordersMapper.selectPage(new Page<>(pageNo, size), wrapper);
        List<Orders> records = result.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(result.getTotal(), List.of());
        }

        Map<String, Store> storeMap = storeMap(records);
        Map<Long, String> userMap = ordererMap(records);
        Map<Long, List<OrderItem>> itemMap = itemMap(records);
        Map<Long, String> supplierMap = supplierNameMap(storeMap.values());

        List<OrderRow> rows = new ArrayList<>();
        for (Orders o : records) {
            Store store = storeMap.get(o.getStoreNo());
            Store reqStore = storeMap.get(o.getReqStoreNo());
            List<OrderItem> items = itemMap.getOrDefault(o.getId(), List.of());
            BigDecimal qty = items.stream().map(OrderItem::getQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Long supplierId = store == null ? null : store.getSupplierId();
            rows.add(new OrderRow(o.getId(), o.getOrderNo(), o.getOrderName(), o.getProjectType(),
                    o.getOrderKind(), o.getStatus(), o.getStoreNo(),
                    store == null ? null : store.getStoreName(),
                    store == null ? null : store.getTeam(),
                    store == null ? null : store.getOpArea(),
                    store == null ? null : store.getStoreStatus(),
                    store == null ? null : store.getFranchiseType(),
                    supplierId, supplierMap.get(supplierId),
                    userMap.get(o.getOrdererId()), o.getCreatedAt(), o.getArriveDate(),
                    o.getMaterialFee(), o.getShipFee(), o.getTotalFee(),
                    o.getReqStoreNo(), reqStore == null ? null : reqStore.getStoreName(),
                    o.getReqName(), items.size(), qty));
        }
        return new PageResult<>(result.getTotal(), rows);
    }

    public OrderDetail detail(LoginUser user, Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        checkDataScope(order, user);

        Map<String, Store> storeMap = storeMap(List.of(order));
        Store store = storeMap.get(order.getStoreNo());
        Store reqStore = storeMap.get(order.getReqStoreNo());
        Map<Long, String> userMap = ordererMap(List.of(order));

        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()).orderByAsc(OrderItem::getId));
        BigDecimal qty = items.stream().map(OrderItem::getQty).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<OrderItemView> views = items.stream().map(this::toItemView).toList();
        Long supplierId = store == null ? null : store.getSupplierId();
        return new OrderDetail(order.getId(), order.getOrderNo(), order.getOrderName(),
                order.getProjectType(), order.getProjectName(), order.getOrderKind(), order.getStatus(),
                order.getOrderStage(), order.getNeedInstall(), order.getStoreNo(),
                store == null ? null : store.getStoreName(),
                store == null ? null : store.getTeam(),
                store == null ? null : store.getOpArea(),
                store == null ? null : store.getStoreStatus(),
                store == null ? null : store.getFranchiseType(),
                supplierNameMap(storeMap.values()).get(supplierId),
                userMap.get(order.getOrdererId()), order.getCreatedAt(), order.getArriveDate(),
                order.getMaterialFee(), order.getShipFee(), order.getTotalFee(),
                order.getReqStoreNo(), reqStore == null ? null : reqStore.getStoreName(),
                order.getReqName(), order.getRemark(), items.size(), qty, views);
    }

    /**
     * 应用筛选条件；返回 false 表示前置条件无匹配门店/下单人/商品，无需再查订单。
     */
    private boolean applyFilters(LambdaQueryWrapper<Orders> wrapper, OrderQuery query) {
        if (query.getStatuses() != null && !query.getStatuses().isEmpty()) {
            wrapper.in(Orders::getStatus, query.getStatuses());
        }
        if (query.getProjectTypes() != null && !query.getProjectTypes().isEmpty()) {
            wrapper.in(Orders::getProjectType, query.getProjectTypes());
        }
        if (StringUtils.hasText(query.getOrderKind())) {
            wrapper.eq(Orders::getOrderKind, query.getOrderKind().trim());
        }
        if (query.getNeedInstall() != null) {
            wrapper.eq(Orders::getNeedInstall, Boolean.TRUE.equals(query.getNeedInstall()) ? 1 : 0);
        }
        if (query.getCreatedFrom() != null) {
            wrapper.ge(Orders::getCreatedAt, query.getCreatedFrom().atStartOfDay());
        }
        if (query.getCreatedTo() != null) {
            wrapper.le(Orders::getCreatedAt, query.getCreatedTo().atTime(23, 59, 59));
        }

        String storeKeyword = StringUtils.hasText(query.getStoreKeyword()) ? query.getStoreKeyword().trim() : null;
        List<String> teams = query.getTeams() == null ? List.of()
                : query.getTeams().stream().filter(StringUtils::hasText).toList();
        List<String> franchiseTypes = query.getFranchiseTypes() == null ? List.of()
                : query.getFranchiseTypes().stream().filter(StringUtils::hasText).toList();
        List<Long> supplierIds = query.getSupplierIds() == null ? List.of()
                : query.getSupplierIds().stream().filter(java.util.Objects::nonNull).toList();
        if (storeKeyword != null || !teams.isEmpty() || !franchiseTypes.isEmpty() || !supplierIds.isEmpty()) {
            LambdaQueryWrapper<Store> storeWrapper = Wrappers.lambdaQuery();
            storeWrapper.select(Store::getStoreNo);
            if (storeKeyword != null) {
                storeWrapper.and(w -> w.like(Store::getStoreName, storeKeyword)
                        .or().like(Store::getStoreNo, storeKeyword));
            }
            if (!teams.isEmpty()) {
                storeWrapper.in(Store::getTeam, teams);
            }
            if (!franchiseTypes.isEmpty()) {
                storeWrapper.in(Store::getFranchiseType, franchiseTypes);
            }
            if (!supplierIds.isEmpty()) {
                storeWrapper.in(Store::getSupplierId, supplierIds);
            }
            List<String> storeNos = storeMapper.selectList(storeWrapper).stream()
                    .map(Store::getStoreNo).toList();
            if (storeNos.isEmpty()) {
                return false;
            }
            wrapper.in(Orders::getStoreNo, storeNos);
        }

        if (StringUtils.hasText(query.getOrdererKeyword())) {
            String keyword = query.getOrdererKeyword().trim();
            List<Long> ordererIds = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                            .select(SysUser::getId).like(SysUser::getRealName, keyword))
                    .stream().map(SysUser::getId).toList();
            if (ordererIds.isEmpty()) {
                return false;
            }
            wrapper.in(Orders::getOrdererId, ordererIds);
        }

        if (StringUtils.hasText(query.getGoodsKeyword())) {
            String keyword = query.getGoodsKeyword().trim();
            List<Long> orderIds = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                            .select(OrderItem::getOrderId).like(OrderItem::getGoodsSnapshot, keyword))
                    .stream().map(OrderItem::getOrderId).distinct().toList();
            if (orderIds.isEmpty()) {
                return false;
            }
            wrapper.in(Orders::getId, orderIds);
        }
        return true;
    }

    private void applyDataScope(LambdaQueryWrapper<Orders> wrapper, LoginUser user) {
        if ("store".equals(user.getRoleCode()) && StringUtils.hasText(user.getStoreNo())) {
            String storeNo = user.getStoreNo();
            wrapper.and(w -> w.eq(Orders::getStoreNo, storeNo).or().eq(Orders::getReqStoreNo, storeNo));
        } else if (SUPPLIER_ROLES.contains(user.getRoleCode()) && user.getSupplierId() != null) {
            wrapper.eq(Orders::getSupplierId, user.getSupplierId());
        }
    }

    private void checkDataScope(Orders order, LoginUser user) {
        if ("store".equals(user.getRoleCode()) && StringUtils.hasText(user.getStoreNo())) {
            String storeNo = user.getStoreNo();
            if (!storeNo.equals(order.getStoreNo()) && !storeNo.equals(order.getReqStoreNo())) {
                throw new BizException(ErrorCode.FORBIDDEN, "无权查看该订单");
            }
        } else if (SUPPLIER_ROLES.contains(user.getRoleCode())
                && (user.getSupplierId() == null || !user.getSupplierId().equals(order.getSupplierId()))) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看该订单");
        }
    }

    private Map<String, Store> storeMap(List<Orders> orders) {
        Set<String> storeNos = new HashSet<>();
        for (Orders o : orders) {
            if (StringUtils.hasText(o.getStoreNo())) {
                storeNos.add(o.getStoreNo());
            }
            if (StringUtils.hasText(o.getReqStoreNo())) {
                storeNos.add(o.getReqStoreNo());
            }
        }
        if (storeNos.isEmpty()) {
            return new HashMap<>();
        }
        return storeMapper.selectList(Wrappers.<Store>lambdaQuery().in(Store::getStoreNo, storeNos))
                .stream().collect(Collectors.toMap(Store::getStoreNo, s -> s, (a, b) -> a));
    }

    /** 门店负责供应商名称（供应商管理数据源） */
    private Map<Long, String> supplierNameMap(Collection<Store> stores) {
        List<Long> ids = stores.stream().map(Store::getSupplierId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return supplierMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(Supplier::getId,
                s -> StringUtils.hasText(s.getShortName()) ? s.getShortName() : s.getFullName(),
                (a, b) -> a));
    }

    private Map<Long, String> ordererMap(List<Orders> orders) {        List<Long> ids = orders.stream().map(Orders::getOrdererId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName, (a, b) -> a));
    }

    private Map<Long, List<OrderItem>> itemMap(List<Orders> orders) {
        List<Long> ids = orders.stream().map(Orders::getId).toList();
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                        .in(OrderItem::getOrderId, ids).orderByAsc(OrderItem::getId))
                .stream().collect(Collectors.groupingBy(OrderItem::getOrderId));
    }

    private OrderItemView toItemView(OrderItem item) {
        Map<String, Object> snapshot = readSnapshot(item.getGoodsSnapshot());
        return new OrderItemView(item.getGoodsId(), str(snapshot.get("code")), str(snapshot.get("name")),
                toInt(snapshot.get("width")), toInt(snapshot.get("height")), str(snapshot.get("unit")),
                item.getUnitPrice(), item.getQty(), item.getSubtotal(), item.getCustomText(), item.getRemark(),
                str(snapshot.get("imageUrl")),
                item.getFileKey() == null ? null : "/uploads/" + item.getFileKey());
    }

    private Map<String, Object> readSnapshot(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String str(Object value) {
        return value == null ? null : value.toString();
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number n ? n.intValue() : Integer.parseInt(value.toString());
    }
}
