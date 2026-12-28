package com.ddmc.service.mapper;


import com.ddmc.service.dto.feedback.AdminFeedbackDetailVo;
import com.ddmc.service.dto.feedback.AdminFeedbackListVo;
import com.ddmc.service.dto.feedback.AdminFeedbackQuery;
import com.ddmc.service.dto.feedback.FeedbackAbnormalSkuRow;
import com.ddmc.service.dto.feedback.FeedbackBatchOptionVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackDetailVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackListVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackQuery;
import com.ddmc.service.model.DdDeliveryFeedback;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 配送异常反馈表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdDeliveryFeedbackMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdDeliveryFeedbackMapper extends BaseMapper<DdDeliveryFeedback> {

    /**
     * 团长可反馈异常的配送批次选项（仅本人所属自提点，配送中/已收货）
     */
    List<FeedbackBatchOptionVo> selectLeaderFeedbackBatchOptions(@Param("leaderId") Long leaderId);

    /**
     * 统计批次内各SKU已反馈短缺+破损累计数量
     */
    List<FeedbackAbnormalSkuRow> selectAbnormalQuantityBySku(@Param("batchId") Long batchId);

    /**
     * 统计批次内指定SKU已反馈短缺+破损累计数量
     */
    int sumAbnormalQuantityBySku(@Param("batchId") Long batchId, @Param("skuId") Long skuId);

    /**
     * 统计完全相同的异常反馈记录数量（同批次/同反馈团长/同类型/同SKU/同数量/同说明，防止重复提交）
     */
    int countDuplicateFeedback(@Param("batchId") Long batchId,
                               @Param("leaderId") Long leaderId,
                               @Param("feedbackType") Integer feedbackType,
                               @Param("skuId") Long skuId,
                               @Param("quantity") Integer quantity,
                               @Param("content") String content);

    /**
     * 统计订单涉及SKU在所属批次的异常反馈数量（按 SKU + 异常类型聚合，用于核销页配送异常提醒）
     */
    List<com.ddmc.service.dto.feedback.OrderSkuFeedbackRow> selectOrderSkuFeedbackSummary(@Param("batchId") Long batchId,
                                                                                        @Param("skuIds") List<Long> skuIds);

    /**
     * 团长端配送异常反馈列表（仅本人所属自提点）
     */
    List<LeaderFeedbackListVo> selectLeaderFeedbackList(@Param("leaderId") Long leaderId,
                                                        @Param("query") LeaderFeedbackQuery query);

    /**
     * 团长端配送异常反馈详情（校验所属自提点归属）
     */
    LeaderFeedbackDetailVo selectLeaderFeedbackDetail(@Param("feedbackId") Long feedbackId,
                                                      @Param("leaderId") Long leaderId);

    /**
     * 后台配送异常反馈列表（批次编号/自提点/反馈团长/异常类型/反馈时间范围）
     */
    List<AdminFeedbackListVo> selectAdminFeedbackList(@Param("query") AdminFeedbackQuery query);

    /**
     * 后台配送异常反馈详情（批次/自提点/反馈团长/异常反馈信息）
     */
    AdminFeedbackDetailVo selectAdminFeedbackDetail(@Param("feedbackId") Long feedbackId);

}
