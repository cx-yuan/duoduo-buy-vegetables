package com.ddmc.service.service;

import com.ddmc.service.dto.stock.StockAdjustCommand;
import com.ddmc.service.dto.stock.StockChangeResultVo;
import com.ddmc.service.dto.stock.StockInboundCommand;
import com.ddmc.service.dto.stock.StockInitCommand;
import com.ddmc.service.dto.stock.StockListQuery;
import com.ddmc.service.dto.stock.StockListVo;
import com.ddmc.service.dto.stock.StockLogListVo;
import com.ddmc.service.dto.stock.StockLogQuery;
import com.ddmc.service.dto.stock.StockWarningCommand;

import java.util.List;

/**
 * 库存管理聚合服务（库存记录 + 库存流水，统一事务与并发控制）
 */
public interface IDdStockService {

    /** 库存流水操作人类型：后台用户（sys_user） */
    int OPERATOR_TYPE_ADMIN = 1;
    /** 库存流水操作人类型：消费者（user） */
    int OPERATOR_TYPE_CONSUMER = 2;

    /**
     * 预处理库存列表查询条件：解析所选分类及其下级分类ID。
     * <p>内部执行分类查询，必须在开启分页（PageHelper.startPage）之前调用。</p>
     */
    void prepareQuery(StockListQuery query);

    /**
     * 查询库存列表（以SKU为主，未初始化库存的SKU同样返回；仅执行列表SQL，分页由调用方控制）
     */
    List<StockListVo> selectStockList(StockListQuery query);

    /**
     * 查询库存流水列表（只读）
     */
    List<StockLogListVo> selectStockLogList(StockLogQuery query);

    /**
     * 库存初始化（生成初始化流水；同一SKU只能初始化一次）
     */
    StockChangeResultVo initStock(StockInitCommand command);

    /**
     * 商品入库（基于真实库存计算，生成入库流水）
     */
    StockChangeResultVo inbound(StockInboundCommand command);

    /**
     * 盘点调整（基于事务内真实库存计算差值，差值为0不生成流水，禁止负库存）
     */
    StockChangeResultVo adjust(StockAdjustCommand command);

    /**
     * 设置/修改库存预警数量（仅修改阈值，不生成库存数量变动流水）
     */
    boolean updateWarning(StockWarningCommand command);

    /**
     * 通用库存变动（供后续订单扣减4 / 取消返还5 / 退款返还6 复用，不对外开放接口）：
     * 加锁读取真实库存后计算变动前后数量并写入流水，保证 变动前 + 变动数量 = 变动后，且库存不为负。
     *
     * @param skuId          SKU ID
     * @param changeType     变动类型：4下单扣减，5取消返还，6退款返还
     * @param changeQuantity 变动数量（增加为正数，减少为负数）
     * @param orderId        关联订单ID（可空）
     * @param remark         变动原因
     * @param operatorId     操作人ID
     */
    StockChangeResultVo applyStockChange(Long skuId, Integer changeType, Integer changeQuantity,
                                         Long orderId, String remark, Long operatorId);

    /**
     * 通用库存变动（显式指定操作人类型，避免后台用户ID与消费者ID混用）：
     * 下单扣减/消费者取消返还/退款返还按消费者身份记录操作人，后台发起的退款返还等按后台身份记录。
     *
     * @param operatorType 操作人类型：1后台用户，2消费者
     */
    StockChangeResultVo applyStockChange(Long skuId, Integer changeType, Integer changeQuantity,
                                         Long orderId, String remark, Long operatorId, Integer operatorType);
}
