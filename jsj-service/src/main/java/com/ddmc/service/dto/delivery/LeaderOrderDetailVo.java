package com.ddmc.service.dto.delivery;

import com.ddmc.service.dto.order.OrderDetailVo;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端订单详情（L04，只读；消费者敏感信息脱敏）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderOrderDetailVo {

    /** 订单快照详情（含商品快照、自提点快照、金额及业务时间） */
    private OrderDetailVo order;

    /** 消费者昵称 */
    private String consumerNickname;

    /** 消费者手机号（脱敏） */
    private String consumerPhone;

    /** 消费者头像 */
    private String consumerAvatar;
}
