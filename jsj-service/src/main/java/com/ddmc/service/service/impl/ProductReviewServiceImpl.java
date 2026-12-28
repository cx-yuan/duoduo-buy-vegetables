package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.review.MyReviewItemVo;
import com.ddmc.service.dto.review.MyReviewPageVo;
import com.ddmc.service.dto.review.MyReviewQuery;
import com.ddmc.service.dto.review.OrderReviewInfoVo;
import com.ddmc.service.dto.review.OrderReviewItemVo;
import com.ddmc.service.dto.review.ReviewSubmitCommand;
import com.ddmc.service.dto.review.ReviewSubmitResultVo;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdProductReviewMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.service.IProductReviewService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.RefundConstants;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 消费者商品评价服务实现（C13）
 *
 * <p>评价规则：</p>
 * <ul>
 *     <li>仅本人已完成(4)且已支付(1)的订单可评价；存在待审核/审核通过退款申请或已退款订单不可评价</li>
 *     <li>每条订单明细仅允许评价一次（即使评价被管理员隐藏也不可重复提交）</li>
 *     <li>提交事务使用订单行锁串行化同一订单的评价操作，并结合 uk_review_order_item 唯一索引兜底并发</li>
 *     <li>评分 1-5 整数；内容最多 1000 字符，允许仅评分；新增评价默认展示状态为 1（显示）</li>
 *     <li>评价不因后续退款自动删除或隐藏；不提供追评、回复、图片、点赞等扩展</li>
 * </ul>
 */
@Service
@Slf4j
public class ProductReviewServiceImpl implements IProductReviewService {

    /** 评价展示状态：隐藏 */
    private static final int REVIEW_STATUS_HIDDEN = 0;
    /** 评价展示状态：显示 */
    private static final int REVIEW_STATUS_VISIBLE = 1;
    private static final int MIN_SCORE = 1;
    private static final int MAX_SCORE = 5;
    private static final int MAX_CONTENT_LENGTH = 1000;

    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdProductReviewMapper ddProductReviewMapper;

    // ==================== 订单待评价商品及评价资格 ====================

    @Override
    public OrderReviewInfoVo getOrderReviewInfo(Long userId, Long orderId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        DdOrder order = ddOrderMapper.selectOne(Wrappers.<DdOrder>lambdaQuery()
                .eq(DdOrder::getId, orderId)
                .eq(DdOrder::getUserId, userId)
                .last("limit 1"));
        if (order == null) {
            throw new BusinessException("订单不存在或无权查看");
        }
        DdRefund activeRefund = ddRefundMapper.selectActiveByOrderId(order.getId());
        String blockReason = resolveOrderReviewBlockReason(order, activeRefund);
        boolean eligible = blockReason == null;
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        List<OrderReviewItemVo> itemVos = new ArrayList<>();
        int reviewedCount = 0;
        if (items != null && !items.isEmpty()) {
            List<Long> itemIds = new ArrayList<>();
            for (DdOrderItem item : items) {
                if (item.getId() != null) {
                    itemIds.add(item.getId());
                }
            }
            Map<Long, DdProductReview> reviewMap = loadReviewMap(itemIds);
            for (DdOrderItem item : items) {
                OrderReviewItemVo vo = new OrderReviewItemVo();
                vo.setOrderItemId(item.getId());
                vo.setSpuId(item.getSpuId());
                vo.setSkuId(item.getSkuId());
                vo.setSpuName(item.getSpuName());
                vo.setSkuName(item.getSkuName());
                vo.setSpecText(item.getSpecText());
                vo.setUnitName(item.getUnitName());
                vo.setImageUrl(item.getImageUrl());
                vo.setUnitPriceCent(item.getUnitPriceCent());
                vo.setQuantity(item.getQuantity());
                vo.setAmountCent(item.getAmountCent());
                DdProductReview review = reviewMap.get(item.getId());
                boolean reviewed = review != null;
                vo.setReviewed(reviewed);
                if (reviewed) {
                    reviewedCount++;
                    vo.setReviewId(review.getId());
                    vo.setReviewScore(review.getScore());
                    vo.setReviewStatus(review.getStatus());
                    vo.setReviewContent(review.getContent());
                    vo.setReviewTime(review.getCreateTime());
                }
                vo.setCanReview(eligible && !reviewed);
                if (!reviewed) {
                    vo.setBlockReason(eligible ? null : blockReason);
                }
                itemVos.add(vo);
            }
        }
        int totalCount = itemVos.size();
        int unreviewedCount = totalCount - reviewedCount;
        OrderReviewInfoVo info = new OrderReviewInfoVo();
        info.setOrderId(order.getId());
        info.setOrderNo(order.getOrderNo());
        info.setOrderStatus(order.getOrderStatus());
        info.setPayStatus(order.getPayStatus());
        info.setReviewEligible(eligible);
        info.setBlockReason(blockReason);
        info.setTotalItemCount(totalCount);
        info.setReviewedItemCount(reviewedCount);
        info.setUnreviewedItemCount(unreviewedCount);
        info.setAllReviewed(totalCount > 0 && unreviewedCount == 0);
        info.setCanReview(eligible && unreviewedCount > 0);
        info.setItems(itemVos);
        return info;
    }

    // ==================== 提交评价 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public ReviewSubmitResultVo submitReview(Long userId, ReviewSubmitCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (command == null || command.getOrderItemId() == null) {
            throw new BusinessException("请选择要评价的商品");
        }
        Integer score = command.getScore();
        // 小数/字符串/布尔等非法类型已在 ReviewSubmitReq 字段级严格反序列化阶段拒绝，此处再校验必填与取值范围
        if (score == null || score < MIN_SCORE || score > MAX_SCORE) {
            throw new BusinessException("评分必须为1至5的整数");
        }
        String content = command.getContent() == null ? "" : command.getContent().trim();
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("评价内容长度不能超过" + MAX_CONTENT_LENGTH + "个字符");
        }
        String finalContent = StringUtils.hasText(content) ? content : null;

        // 1. 根据订单明细定位订单并加订单行锁（同一订单评价串行化；校验订单归属当前用户）
        DdOrderItem itemSnapshot = ddOrderItemMapper.selectById(command.getOrderItemId());
        if (itemSnapshot == null || itemSnapshot.getOrderId() == null) {
            throw new BusinessException("订单商品不存在或无权评价");
        }
        DdOrder order = ddOrderMapper.lockByIdAndUserId(itemSnapshot.getOrderId(), userId);
        if (order == null) {
            throw new BusinessException("订单不存在或无权操作");
        }
        // 2. 持有订单行锁后重新读取订单明细，确认归属该订单且存在（不信任客户端传入的 spu/sku）
        DdOrderItem item = ddOrderItemMapper.selectById(command.getOrderItemId());
        if (item == null || !Objects.equals(item.getOrderId(), order.getId())) {
            throw new BusinessException("订单商品不存在或无权评价");
        }
        // 3. 校验订单状态、支付状态及售后状态
        DdRefund activeRefund = ddRefundMapper.selectActiveByOrderId(order.getId());
        String blockReason = resolveOrderReviewBlockReason(order, activeRefund);
        if (blockReason != null) {
            throw new BusinessException(blockReason);
        }
        // 4. 每条订单明细仅允许评价一次（包含历史被隐藏评价；唯一索引兜底并发）
        if (ddProductReviewMapper.countByOrderItemId(item.getId()) > 0) {
            throw new BusinessException("该商品已评价，请勿重复评价");
        }
        Date now = new Date();
        DdProductReview review = new DdProductReview();
        review.setOrderItemId(item.getId());
        review.setUserId(userId);
        review.setSpuId(item.getSpuId());
        review.setSkuId(item.getSkuId());
        review.setScore(score);
        review.setContent(finalContent);
        review.setStatus(REVIEW_STATUS_VISIBLE);
        review.setCreateBy(userId);
        review.setUpdateBy(userId);
        review.setCreateTime(now);
        review.setUpdateTime(now);
        review.setIsDelete(0);
        try {
            int rows = ddProductReviewMapper.insert(review);
            if (rows <= 0 || review.getId() == null) {
                throw new BusinessException("评价提交失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            log.warn("评价提交触发唯一约束冲突, orderItemId={}", item.getId());
            throw new BusinessException("该商品已评价，请勿重复评价");
        }
        log.info("消费者提交商品评价, reviewId={}, orderItemId={}, userId={}, score={}",
                review.getId(), item.getId(), userId, score);
        ReviewSubmitResultVo result = new ReviewSubmitResultVo();
        result.setReviewId(review.getId());
        result.setOrderItemId(item.getId());
        result.setScore(score);
        result.setStatus(review.getStatus());
        result.setCreateTime(now);
        return result;
    }

    // ==================== 我的评价 ====================

    @Override
    public MyReviewPageVo selectMyReviews(Long userId, MyReviewQuery query) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        int pageNum = query == null || query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query == null || query.getPageSize() == null || query.getPageSize() < 1
                ? OrderConstants.DEFAULT_PAGE_SIZE : query.getPageSize();
        if (pageSize > OrderConstants.MAX_PAGE_SIZE) {
            pageSize = OrderConstants.MAX_PAGE_SIZE;
        }
        Page<MyReviewItemVo> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<MyReviewItemVo> result = ddProductReviewMapper.selectMyReviewPage(page, userId);
        List<MyReviewItemVo> records = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        long total = result == null ? 0L : result.getTotal();
        MyReviewPageVo vo = new MyReviewPageVo();
        vo.setList(records);
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        return vo;
    }

    @Override
    public MyReviewItemVo selectMyReviewDetail(Long userId, Long reviewId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (reviewId == null) {
            throw new BusinessException("评价ID不能为空");
        }
        MyReviewItemVo detail = ddProductReviewMapper.selectMyReviewDetail(reviewId, userId);
        if (detail == null) {
            throw new BusinessException("评价不存在或无权查看");
        }
        return detail;
    }

    // ==================== 内部方法 ====================

    /**
     * 订单评价资格拦截原因；返回 null 表示可评价
     */
    private String resolveOrderReviewBlockReason(DdOrder order, DdRefund activeRefund) {
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_PENDING_PAY)) {
            return "订单未支付，暂不可评价";
        }
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_CANCELED)) {
            return "订单已取消，不可评价";
        }
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_REFUNDED)
                || Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_REFUNDED)) {
            return "订单已退款，不可评价";
        }
        if (!Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_PAID)) {
            return "订单未支付，暂不可评价";
        }
        if (activeRefund != null && RefundConstants.isActive(activeRefund.getStatus())) {
            return "订单存在进行中的退款申请，暂不可评价";
        }
        if (!Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_COMPLETED)) {
            return "订单完成后可评价";
        }
        return null;
    }

    private Map<Long, DdProductReview> loadReviewMap(List<Long> orderItemIds) {
        Map<Long, DdProductReview> map = new HashMap<>();
        if (orderItemIds == null || orderItemIds.isEmpty()) {
            return map;
        }
        List<DdProductReview> reviews = ddProductReviewMapper.selectByOrderItemIds(orderItemIds);
        if (reviews != null) {
            for (DdProductReview review : reviews) {
                if (review.getOrderItemId() != null) {
                    map.put(review.getOrderItemId(), review);
                }
            }
        }
        return map;
    }
}
