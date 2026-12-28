package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.review.AdminReviewDetailVo;
import com.ddmc.service.dto.review.AdminReviewListVo;
import com.ddmc.service.dto.review.AdminReviewQuery;
import com.ddmc.service.dto.review.ReviewStatusCommand;
import com.ddmc.service.mapper.DdProductReviewMapper;
import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.service.IReviewManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 后台商品评价管理服务实现（A15）
 *
 * <p>仅可修改评价展示状态（0隐藏/1显示），隐藏不等于删除；不提供修改评分/内容/评价人/关联订单或删除评价接口；
 * 商品及规格信息取订单明细历史快照，商品后续下架或删除仍可追溯。</p>
 */
@Service
@Slf4j
public class ReviewManageServiceImpl implements IReviewManageService {

    private static final int REVIEW_STATUS_HIDDEN = 0;
    private static final int REVIEW_STATUS_VISIBLE = 1;

    @Resource
    private DdProductReviewMapper ddProductReviewMapper;

    @Override
    public List<AdminReviewListVo> selectReviewList(AdminReviewQuery query) {
        AdminReviewQuery condition = normalizeQuery(query);
        List<AdminReviewListVo> list = ddProductReviewMapper.selectAdminReviewList(condition);
        if (list == null) {
            return new ArrayList<>();
        }
        // 空页直接返回原 Page 对象（保留 PageHelper total）
        return list;
    }

    @Override
    public AdminReviewDetailVo selectReviewDetail(Long reviewId) {
        if (reviewId == null) {
            throw new BusinessException("评价ID不能为空");
        }
        AdminReviewDetailVo detail = ddProductReviewMapper.selectAdminReviewDetail(reviewId);
        if (detail == null) {
            throw new BusinessException("评价记录不存在");
        }
        detail.setConsumerPhone(maskPhone(detail.getConsumerPhone()));
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(ReviewStatusCommand command) {
        if (command == null || command.getReviewId() == null) {
            throw new BusinessException("评价ID不能为空");
        }
        if (command.getOperatorId() == null) {
            throw new BusinessException("未获取到操作人信息");
        }
        Integer status = command.getStatus();
        // 小数/字符串/布尔等非法类型已在 ReviewStatusCommand 字段级严格反序列化阶段拒绝，此处再校验必填与取值
        if (status == null || (status != REVIEW_STATUS_HIDDEN && status != REVIEW_STATUS_VISIBLE)) {
            throw new BusinessException("展示状态不合法，仅支持隐藏或显示");
        }
        DdProductReview existing = ddProductReviewMapper.selectById(command.getReviewId());
        if (existing == null) {
            throw new BusinessException("评价记录不存在");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return true;
        }
        Date now = new Date();
        int rows = ddProductReviewMapper.update(null, Wrappers.<DdProductReview>lambdaUpdate()
                .eq(DdProductReview::getId, existing.getId())
                .set(DdProductReview::getStatus, status)
                .set(DdProductReview::getUpdateBy, command.getOperatorId())
                .set(DdProductReview::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("评价展示状态更新失败，请重试");
        }
        log.info("商品评价展示状态变更, reviewId={}, status={}, operatorId={}",
                existing.getId(), status, command.getOperatorId());
        return true;
    }

    private AdminReviewQuery normalizeQuery(AdminReviewQuery query) {
        AdminReviewQuery condition = query == null ? new AdminReviewQuery() : query;
        String spuName = condition.getSpuName() == null ? null : condition.getSpuName().trim();
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setSpuName(StringUtils.hasText(spuName) ? spuName : null);
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
        if (condition.getScore() != null && (condition.getScore() < 1 || condition.getScore() > 5)) {
            throw new BusinessException("评分筛选不合法，仅支持1至5");
        }
        if (condition.getStatus() != null
                && condition.getStatus() != REVIEW_STATUS_HIDDEN
                && condition.getStatus() != REVIEW_STATUS_VISIBLE) {
            throw new BusinessException("展示状态筛选不合法");
        }
        String beginTime = condition.getBeginTime() == null ? null : condition.getBeginTime().trim();
        String endTime = condition.getEndTime() == null ? null : condition.getEndTime().trim();
        if (StringUtils.hasText(beginTime) && beginTime.length() == 10) {
            beginTime = beginTime + " 00:00:00";
        }
        if (StringUtils.hasText(endTime) && endTime.length() == 10) {
            endTime = endTime + " 23:59:59";
        }
        condition.setBeginTime(StringUtils.hasText(beginTime) ? beginTime : null);
        condition.setEndTime(StringUtils.hasText(endTime) ? endTime : null);
        return condition;
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return null;
        }
        String value = phone.trim();
        if (value.length() < 7) {
            return "***";
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }
}
