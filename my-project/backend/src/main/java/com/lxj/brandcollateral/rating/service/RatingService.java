package com.lxj.brandcollateral.rating.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.rating.dto.EvaluableOrderRow;
import com.lxj.brandcollateral.rating.dto.EvaluationRow;
import com.lxj.brandcollateral.rating.dto.LeaderboardRow;
import com.lxj.brandcollateral.rating.dto.RatingQuery;
import com.lxj.brandcollateral.rating.dto.RatingReplyRequest;
import com.lxj.brandcollateral.rating.dto.RatingSubmitRequest;
import com.lxj.brandcollateral.rating.entity.Evaluation;
import com.lxj.brandcollateral.rating.entity.EvaluationReply;
import com.lxj.brandcollateral.rating.mapper.EvaluationMapper;
import com.lxj.brandcollateral.rating.mapper.EvaluationReplyMapper;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.supplier.entity.Supplier;
import com.lxj.brandcollateral.supplier.mapper.SupplierMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class RatingService {

    private static final int MAX_PAGE_SIZE = 50;

    private final EvaluationMapper evaluationMapper;
    private final EvaluationReplyMapper replyMapper;
    private final SupplierMapper supplierMapper;

    public RatingService(EvaluationMapper evaluationMapper,
                         EvaluationReplyMapper replyMapper,
                         SupplierMapper supplierMapper) {
        this.evaluationMapper = evaluationMapper;
        this.replyMapper = replyMapper;
        this.supplierMapper = supplierMapper;
    }

    /**
     * 供应商评价排行：按综合评分降序，无评价的供应商排在最后。
     */
    public List<LeaderboardRow> leaderboard(String keyword) {
        LambdaQueryWrapper<Supplier> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Supplier::getShortName, kw)
                    .or().like(Supplier::getFullName, kw)
                    .or().like(Supplier::getSupplierNo, kw));
        }
        List<Supplier> suppliers = supplierMapper.selectList(wrapper);

        Map<Long, Map<String, Object>> aggMap = new HashMap<>();
        for (Map<String, Object> row : evaluationMapper.aggregateBySupplier()) {
            Object idVal = getIgnoreCase(row, "supplierId");
            if (idVal instanceof Number n) {
                aggMap.put(n.longValue(), row);
            }
        }

        List<LeaderboardRow> rows = new ArrayList<>();
        for (Supplier s : suppliers) {
            Map<String, Object> agg = aggMap.get(s.getId());
            BigDecimal score = null;
            long evalCount = 0;
            LocalDateTime lastEval = null;
            if (agg != null) {
                BigDecimal avg = toBigDecimal(getIgnoreCase(agg, "avgScore"));
                score = avg == null ? null : avg.setScale(2, RoundingMode.HALF_UP);
                evalCount = toLong(getIgnoreCase(agg, "evalCount"));
                lastEval = toDateTime(getIgnoreCase(agg, "lastEvaluatedAt"));
            }
            String name = StringUtils.hasText(s.getShortName()) ? s.getShortName() : s.getFullName();
            rows.add(new LeaderboardRow(s.getId(), s.getSupplierNo(), name, s.getFullName(),
                    score, gradeOf(score), evalCount, lastEval));
        }

        rows.sort((a, b) -> {
            boolean aNull = a.score() == null;
            boolean bNull = b.score() == null;
            if (aNull != bNull) {
                return aNull ? 1 : -1;
            }
            if (!aNull) {
                int c = b.score().compareTo(a.score());
                if (c != 0) {
                    return c;
                }
            }
            int c2 = Long.compare(b.evalCount(), a.evalCount());
            if (c2 != 0) {
                return c2;
            }
            String an = a.supplierNo() == null ? "" : a.supplierNo();
            String bn = b.supplierNo() == null ? "" : b.supplierNo();
            return an.compareTo(bn);
        });
        return rows;
    }

    /**
     * 供应商已完结订单（用于评价明细，含未评价）。
     */
    public PageResult<EvaluableOrderRow> supplierOrders(Long supplierId, RatingQuery query, LoginUser user) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);
        String keyword = StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null;

        Page<Map<String, Object>> result = evaluationMapper.selectSupplierOrders(
                new Page<>(pageNo, size), supplierId, keyword, user.getId());
        List<EvaluableOrderRow> rows = result.getRecords().stream().map(m -> new EvaluableOrderRow(
                toLong(getIgnoreCase(m, "orderId")),
                asString(getIgnoreCase(m, "orderNo")),
                asString(getIgnoreCase(m, "orderName")),
                asString(getIgnoreCase(m, "storeNo")),
                asString(getIgnoreCase(m, "storeName")),
                toBigDecimal(getIgnoreCase(m, "totalFee")),
                toDateTime(getIgnoreCase(m, "completedAt")),
                toLong(getIgnoreCase(m, "evalCount")),
                toLong(getIgnoreCase(m, "myCount")) > 0)).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public List<EvaluationRow> orderEvaluations(Long orderId) {
        List<Map<String, Object>> list = evaluationMapper.selectOrderEvaluations(orderId);
        List<EvaluationRow> rows = new ArrayList<>(list.size());
        for (Map<String, Object> m : list) {
            rows.add(new EvaluationRow(
                    toLong(getIgnoreCase(m, "id")),
                    toLong(getIgnoreCase(m, "supplierId")),
                    toLong(getIgnoreCase(m, "evaluatorId")),
                    asString(getIgnoreCase(m, "evaluatorName")),
                    asString(getIgnoreCase(m, "evaluatorRole")),
                    toBigDecimal(getIgnoreCase(m, "overallScore")),
                    toBigDecimal(getIgnoreCase(m, "deliveryScore")),
                    toBigDecimal(getIgnoreCase(m, "qualityScore")),
                    asString(getIgnoreCase(m, "content")),
                    (int) toLong(getIgnoreCase(m, "modifyCount")),
                    toDateTime(getIgnoreCase(m, "createdAt")),
                    toDateTime(getIgnoreCase(m, "updatedAt")),
                    asString(getIgnoreCase(m, "replyContent")),
                    toDateTime(getIgnoreCase(m, "replyAt"))));
        }
        return rows;
    }

    @Transactional
    public Long submit(RatingSubmitRequest request, LoginUser user) {
        Map<String, Object> order = evaluationMapper.selectOrder(request.getOrderId());
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        if (!"COMPLETED".equals(asString(getIgnoreCase(order, "status")))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅已完结订单可评价");
        }
        Long supplierId = toLong(getIgnoreCase(order, "supplierId"));
        if (supplierId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "订单未关联供应商，无法评价");
        }
        if (evaluationMapper.countByOrderEvaluator(request.getOrderId(), user.getId()) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该订单您已评价，请勿重复提交");
        }

        Evaluation evaluation = new Evaluation();
        evaluation.setOrderId(request.getOrderId());
        evaluation.setSupplierId(supplierId);
        evaluation.setEvaluatorId(user.getId());
        evaluation.setEvaluatorRole(user.getRoleCode());
        evaluation.setOverallScore(request.getOverallScore());
        evaluation.setDeliveryScore(request.getDeliveryScore());
        evaluation.setQualityScore(request.getQualityScore());
        evaluation.setContent(request.getContent().trim());
        evaluation.setWeight(BigDecimal.ONE);
        evaluation.setStatus("published");
        evaluation.setModifyCount(0);
        evaluationMapper.insert(evaluation);

        recalcSupplierScore(supplierId);
        return evaluation.getId();
    }

    @Transactional
    public void update(Long id, RatingSubmitRequest request, LoginUser user) {
        Evaluation evaluation = evaluationMapper.selectById(id);
        if (evaluation == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "评价不存在");
        }
        if (!user.getId().equals(evaluation.getEvaluatorId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能修改本人提交的评价");
        }
        int modified = evaluation.getModifyCount() == null ? 0 : evaluation.getModifyCount();
        if (modified >= 1) {
            throw new BizException(ErrorCode.CONFLICT, "评价仅可修改一次");
        }
        evaluation.setOverallScore(request.getOverallScore());
        evaluation.setDeliveryScore(request.getDeliveryScore());
        evaluation.setQualityScore(request.getQualityScore());
        evaluation.setContent(request.getContent().trim());
        evaluation.setModifyCount(modified + 1);
        evaluationMapper.updateById(evaluation);

        recalcSupplierScore(evaluation.getSupplierId());
    }

    @Transactional
    public void reply(Long evaluationId, RatingReplyRequest request, LoginUser user) {
        Evaluation evaluation = evaluationMapper.selectById(evaluationId);
        if (evaluation == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "评价不存在");
        }
        if ("supplier".equals(user.getRoleCode())
                && !evaluation.getSupplierId().equals(user.getSupplierId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权回复该评价");
        }
        EvaluationReply reply = replyMapper.selectOne(Wrappers.<EvaluationReply>lambdaQuery()
                .eq(EvaluationReply::getEvaluationId, evaluationId).last("LIMIT 1"));
        String content = request.getContent().trim();
        if (reply == null) {
            reply = new EvaluationReply();
            reply.setEvaluationId(evaluationId);
            reply.setSupplierId(evaluation.getSupplierId());
            reply.setContent(content);
            reply.setRepliedAt(LocalDateTime.now());
            replyMapper.insert(reply);
        } else {
            reply.setContent(content);
            reply.setRepliedAt(LocalDateTime.now());
            replyMapper.updateById(reply);
        }
    }

    /**
     * 供应商综合评分按每笔评价简单平均，并回写等级。
     */
    private void recalcSupplierScore(Long supplierId) {
        BigDecimal avg = evaluationMapper.avgBySupplier(supplierId);
        BigDecimal score = avg == null ? null : avg.setScale(2, RoundingMode.HALF_UP);
        evaluationMapper.updateSupplierScore(supplierId, score, gradeOf(score));
    }

    private String gradeOf(BigDecimal score) {
        if (score == null) {
            return null;
        }
        double v = score.doubleValue();
        if (v >= 4.5) {
            return "excellent";
        }
        if (v >= 4.0) {
            return "good";
        }
        if (v >= 3.5) {
            return "normal";
        }
        return "improve";
    }

    private Object getIgnoreCase(Map<String, Object> map, String key) {
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal b) {
            return b;
        }
        if (value instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        return new BigDecimal(value.toString());
    }

    private LocalDateTime toDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime ldt) {
            return ldt;
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime();
        }
        if (value instanceof java.util.Date d) {
            return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault());
        }
        String text = value.toString().replace(' ', 'T');
        try {
            return LocalDateTime.parse(text);
        } catch (Exception e) {
            return null;
        }
    }
}
