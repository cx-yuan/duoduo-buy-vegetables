package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.pickup.SelectPickupPointReq;
import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.ddmc.service.service.IPickupPointManageService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消费者端自提点（C02）
 *
 * <p>所有接口均需登录（默认鉴权拦截），消费者ID统一从服务端 UserContext 获取，不接受前端传入。</p>
 */
@RestController
@RequestMapping("/api/pickup-point")
public class PickupPointController {

    @Resource
    private IPickupPointManageService pickupPointManageService;

    /**
     * 可选自提点列表（未删除、已启用且所属团长有效），支持名称/地区/地址关键词搜索
     */
    @GetMapping("/list")
    public Result<List<ConsumerPickupPointVo>> list(@RequestParam(value = "keyword", required = false) String keyword) {
        Long userId = requireUserId();
        return Result.ok(pickupPointManageService.selectAvailablePickupPoints(userId, keyword));
    }

    /**
     * 当前已选常用自提点（已选点被停用时仍返回，available=false，由前端提示重新选择）
     */
    @GetMapping("/current")
    public Result<ConsumerPickupPointVo> current() {
        return Result.ok(pickupPointManageService.selectCurrentPickupPoint(requireUserId()));
    }

    /**
     * 选择/切换常用自提点（服务端再次校验自提点可用性）
     */
    @PostMapping("/select")
    public Result<ConsumerPickupPointVo> select(@RequestBody SelectPickupPointReq req) {
        Long userId = requireUserId();
        if (req == null || req.getPickupPointId() == null) {
            throw new ServiceException("请选择自提点");
        }
        pickupPointManageService.selectPickupPoint(userId, req.getPickupPointId());
        return Result.ok(pickupPointManageService.selectCurrentPickupPoint(userId));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
