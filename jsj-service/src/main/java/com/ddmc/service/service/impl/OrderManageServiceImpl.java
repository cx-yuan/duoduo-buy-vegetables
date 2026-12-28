package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.order.AdminOrderDetailVo;
import com.ddmc.service.dto.order.AdminOrderListQuery;
import com.ddmc.service.dto.order.AdminOrderListVo;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.service.IOrderManageService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.PickupCodeSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 后台订单管理服务实现（A10，只读查询）
 *
 * <p>后台仅提供订单查询与详情查看，不开放新增、修改、删除、任意修改状态或强制支付能力；
 * 订单商品、自提点信息全部读取下单时快照，不随商品/自提点后续修改变化。</p>
 */
@Service
@Slf4j
public class OrderManageServiceImpl implements IOrderManageService {

    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper userSensitiveInfoMapper;
    @Resource
    private DdPickupVerifyLogMapper ddPickupVerifyLogMapper;

    @Override
    public List<AdminOrderListVo> selectOrderList(AdminOrderListQuery query) {
        AdminOrderListQuery condition = query == null ? new AdminOrderListQuery() : query;
        normalizeQueryTime(condition);
        List<AdminOrderListVo> list = ddOrderMapper.selectAdminOrderList(condition);
        if (list == null) {
            return new ArrayList<>();
        }
        for (AdminOrderListVo vo : list) {
            vo.setConsumerPhone(maskPhone(vo.getConsumerPhone()));
        }
        return list;
    }

    @Override
    public AdminOrderDetailVo selectOrderDetail(Long orderId) {
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        DdOrder order = ddOrderMapper.selectOne(Wrappers.<DdOrder>lambdaQuery()
                .eq(DdOrder::getId, orderId)
                .last("limit 1"));
        if (order == null) {
            throw new BusinessException("订单不存在或已删除");
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        AdminOrderDetailVo vo = new AdminOrderDetailVo();
        vo.setOrder(buildOrderDetail(order, items));
        vo.setConsumerId(order.getUserId());
        User user = order.getUserId() == null ? null : userMapper.selectById(order.getUserId());
        if (user != null) {
            vo.setConsumerNickname(user.getNickname());
            vo.setConsumerAvatar(user.getAvatar());
            vo.setConsumerStatus(user.getStatus());
        } else {
            vo.setConsumerNickname("用户已删除");
        }
        UserSensitiveInfo sensitiveInfo = order.getUserId() == null ? null
                : userSensitiveInfoMapper.selectOne(new LambdaQueryWrapper<UserSensitiveInfo>()
                .eq(UserSensitiveInfo::getUserId, order.getUserId())
                .last("limit 1"));
        if (sensitiveInfo != null) {
            vo.setConsumerPhone(maskPhone(sensitiveInfo.getPhone()));
        }
        return vo;
    }

    private void normalizeQueryTime(AdminOrderListQuery query) {
        if (query == null) {
            return;
        }
        String beginTime = query.getBeginTime() == null ? null : query.getBeginTime().trim();
        String endTime = query.getEndTime() == null ? null : query.getEndTime().trim();
        if (StringUtils.hasText(beginTime) && beginTime.length() == 10) {
            beginTime = beginTime + " 00:00:00";
        }
        if (StringUtils.hasText(endTime) && endTime.length() == 10) {
            endTime = endTime + " 23:59:59";
        }
        query.setBeginTime(StringUtils.hasText(beginTime) ? beginTime : null);
        query.setEndTime(StringUtils.hasText(endTime) ? endTime : null);
        if (query.getOrderNo() != null) {
            query.setOrderNo(query.getOrderNo().trim());
        }
        if (query.getPickupDate() != null) {
            query.setPickupDate(query.getPickupDate().trim());
        }
    }

    private OrderDetailVo buildOrderDetail(DdOrder order, List<DdOrderItem> items) {
        OrderDetailVo vo = new OrderDetailVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setPayStatus(order.getPayStatus());
        vo.setTotalQuantity(order.getTotalQuantity());
        vo.setTotalAmountCent(order.getTotalAmountCent());
        vo.setPaidAmountCent(order.getPaidAmountCent());
        vo.setRefundAmountCent(order.getRefundAmountCent());
        vo.setPickupPointId(order.getPickupPointId());
        vo.setPickupPointName(order.getPickupPointName());
        vo.setPickupPointAddress(order.getPickupPointAddress());
        vo.setPickupContactName(order.getPickupContactName());
        vo.setPickupContactPhone(order.getPickupContactPhone());
        String pickupDateText = formatPickupDate(order.getPickupDate());
        vo.setPickupDate(pickupDateText);
        // 后台普通订单查询不展示未核销的完整提货码，统一脱敏展示
        vo.setPickupCode(PickupCodeSupport.mask(order.getPickupCode()));
        // 已完成订单展示真实核销时间（来自 dd_pickup_verify_log）
        DdPickupVerifyLog verifyLog = ddPickupVerifyLogMapper.selectOne(Wrappers.<DdPickupVerifyLog>lambdaQuery()
                .eq(DdPickupVerifyLog::getOrderId, order.getId())
                .last("limit 1"));
        vo.setVerifyTime(verifyLog == null ? null : verifyLog.getVerifyTime());
        vo.setVerified(verifyLog != null);
        vo.setRemark(order.getRemark());
        vo.setCancelReason(order.getCancelReason());
        vo.setPayTime(order.getPayTime());
        vo.setDeliveryTime(order.getDeliveryTime());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCreateTime(order.getCreateTime());
        vo.setUpdateTime(order.getUpdateTime());
        String today = LocalDate.now(OrderConstants.CHINA_ZONE).format(OrderConstants.DATE_FORMATTER);
        vo.setCanPay(OrderConstants.canPay(order.getOrderStatus(), order.getPayStatus(), pickupDateText, today));
        vo.setCanCancel(OrderConstants.canCancel(order.getOrderStatus(), order.getPayStatus()));
        if (OrderConstants.isPayExpired(order.getOrderStatus(), order.getPayStatus(), pickupDateText, today)) {
            vo.setPayBlockReason("订单已超过支付时间，请取消订单后重新下单");
        }
        List<OrderItemVo> itemVos = new ArrayList<>();
        if (items != null) {
            for (DdOrderItem item : items) {
                OrderItemVo itemVo = new OrderItemVo();
                itemVo.setId(item.getId());
                itemVo.setSpuId(item.getSpuId());
                itemVo.setSkuId(item.getSkuId());
                itemVo.setSpuName(item.getSpuName());
                itemVo.setSkuName(item.getSkuName());
                itemVo.setSpecText(item.getSpecText());
                itemVo.setUnitName(item.getUnitName());
                itemVo.setImageUrl(item.getImageUrl());
                itemVo.setUnitPriceCent(item.getUnitPriceCent());
                itemVo.setQuantity(item.getQuantity());
                itemVo.setAmountCent(item.getAmountCent());
                itemVos.add(itemVo);
            }
        }
        vo.setItems(itemVos);
        return vo;
    }

    private String formatPickupDate(Date date) {
        if (date == null) {
            return null;
        }
        LocalDate localDate;
        if (date instanceof java.sql.Date) {
            localDate = ((java.sql.Date) date).toLocalDate();
        } else {
            localDate = date.toInstant().atZone(OrderConstants.CHINA_ZONE).toLocalDate();
        }
        return localDate.format(OrderConstants.DATE_FORMATTER);
    }

    /**
     * 手机号脱敏：保留前3位与后4位
     */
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
