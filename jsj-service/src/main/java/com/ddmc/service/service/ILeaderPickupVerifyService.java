package com.ddmc.service.service;

import com.ddmc.service.dto.verify.LeaderVerifyLogDetailVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogListVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogQuery;
import com.ddmc.service.dto.verify.PickupVerifyOrderVo;
import com.ddmc.service.dto.verify.PickupVerifyResultVo;

import java.util.List;

/**
 * 团长端提货核销服务（L05）
 *
 * <p>团长身份由当前登录后台账号（sys_user.user_id）解析真实 dd_leader，不信任客户端团长ID；
 * 提货码查询/核销按团长账户进行限流；核销仅允许通过合法提货码将本人所属自提点的待自提订单 3->4，
 * 不允许仅传入订单ID绕过提货码校验。</p>
 */
public interface ILeaderPickupVerifyService {

    /**
     * 按提货码查询待核销订单（只读，不修改订单状态；校验归属、支付状态、待自提状态及配送批次已收货）
     */
    PickupVerifyOrderVo queryByPickupCode(Long sysUserId, String pickupCode);

    /**
     * 确认核销（提货码二次校验，并校验订单ID与实际提货码的对应关系，禁止仅传订单ID绕过提货码；
     * 订单 3->4 并保存 finish_time，同事务写入 dd_pickup_verify_log；
     * 重复核销幂等返回原核销记录，不覆盖原核销人、不重复生成记录）
     */
    PickupVerifyResultVo verifyPickupCode(Long sysUserId, String pickupCode, Long orderId);

    /**
     * 团长端核销记录列表（仅本人所属自提点，提货码脱敏；leaderId 由管理端在 startPage 之前解析）
     */
    List<LeaderVerifyLogListVo> selectVerifyLogs(Long leaderId, LeaderVerifyLogQuery query);

    /**
     * 团长端核销记录详情（核销信息 + 订单详情快照，校验记录所属自提点归属）
     */
    LeaderVerifyLogDetailVo selectVerifyLogDetail(Long sysUserId, Long logId);
}
