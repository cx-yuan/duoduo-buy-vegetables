package com.ddmc.service.service;

import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.ddmc.service.dto.pickup.LeaderPickupPointUpdateCommand;
import com.ddmc.service.dto.pickup.PickupPointListQuery;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.dto.pickup.PickupPointSaveCommand;
import com.ddmc.service.dto.pickup.PickupPointStatusCommand;
import com.ddmc.service.model.DdPickupPoint;

import java.util.List;

/**
 * 社区自提点管理服务（平台管理 A08、团长端 L02、消费者端 C02 共用业务逻辑）
 */
public interface IPickupPointManageService {

    // ==================== 平台管理员（A08） ====================

    /**
     * 查询自提点列表（仅执行列表SQL，分页由调用方控制）
     */
    List<PickupPointListVo> selectPickupPointList(PickupPointListQuery query);

    /**
     * 查询自提点详情
     */
    PickupPointListVo selectPickupPointDetail(Long id);

    /**
     * 新增或编辑自提点，返回自提点ID
     */
    Long savePickupPoint(PickupPointSaveCommand command);

    /**
     * 启用/停用自提点（停用不影响已有订单履约，仅不可被新选择/用于新订单）
     */
    boolean changeStatus(PickupPointStatusCommand command);

    // ==================== 社区团长（L02） ====================

    /**
     * 查询当前登录团长负责的全部自提点（按 sys_user.user_id 解析团长，不信任前端传入团长ID）
     */
    List<PickupPointListVo> selectLeaderPickupPoints(Long sysUserId);

    /**
     * 团长维护自提点联系方式（仅允许修改联系人、联系电话、营业时间，并校验自提点归属）
     */
    boolean updateLeaderPickupPoint(LeaderPickupPointUpdateCommand command);

    // ==================== 消费者（C02） ====================

    /**
     * 查询消费者可选用的自提点（未删除、已启用且所属团长有效），支持名称/地区/地址关键词搜索
     */
    List<ConsumerPickupPointVo> selectAvailablePickupPoints(Long userId, String keyword);

    /**
     * 查询消费者当前已选常用自提点（停用后仍返回并标记 available=false，用于提示重新选择）
     */
    ConsumerPickupPointVo selectCurrentPickupPoint(Long userId);

    /**
     * 保存/切换消费者常用自提点（再次校验自提点可用性；同一用户仅一条有效记录）
     */
    boolean selectPickupPoint(Long userId, Long pickupPointId);

    /**
     * 校验自提点可用性（未删除、已启用、团长启用、后台账号正常且社区团长角色有效），不可用时抛出业务异常；供后续订单结算复用
     */
    DdPickupPoint requireAvailablePickupPoint(Long pickupPointId);
}
