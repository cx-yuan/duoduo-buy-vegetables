package com.ddmc.service.service.impl;

import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.verify.AdminVerifyLogDetailVo;
import com.ddmc.service.dto.verify.AdminVerifyLogListVo;
import com.ddmc.service.dto.verify.AdminVerifyLogQuery;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.service.IOrderManageService;
import com.ddmc.service.service.IPickupVerifyManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 后台提货核销记录查询服务实现（A13，只读）
 */
@Service
@Slf4j
public class PickupVerifyManageServiceImpl implements IPickupVerifyManageService {

    @Resource
    private DdPickupVerifyLogMapper ddPickupVerifyLogMapper;
    @Resource
    private IOrderManageService orderManageService;

    @Override
    public List<AdminVerifyLogListVo> selectVerifyLogList(AdminVerifyLogQuery query) {
        AdminVerifyLogQuery condition = normalizeQuery(query);
        List<AdminVerifyLogListVo> list = ddPickupVerifyLogMapper.selectAdminVerifyLogList(condition);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public AdminVerifyLogDetailVo selectVerifyLogDetail(Long logId) {
        if (logId == null) {
            throw new BusinessException("核销记录ID不能为空");
        }
        AdminVerifyLogDetailVo detail = ddPickupVerifyLogMapper.selectAdminVerifyLogDetail(logId);
        if (detail == null) {
            throw new BusinessException("核销记录不存在");
        }
        // 复用后台订单详情（订单快照、消费者信息、商品明细、自提点快照及业务时间；提货码已脱敏）
        detail.setOrderDetail(orderManageService.selectOrderDetail(detail.getOrderId()));
        return detail;
    }

    private AdminVerifyLogQuery normalizeQuery(AdminVerifyLogQuery query) {
        AdminVerifyLogQuery condition = query == null ? new AdminVerifyLogQuery() : query;
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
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
}
