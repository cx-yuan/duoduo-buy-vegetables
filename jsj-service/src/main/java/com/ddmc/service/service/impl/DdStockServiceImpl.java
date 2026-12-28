package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.stock.StockAdjustCommand;
import com.ddmc.service.dto.stock.StockChangeResultVo;
import com.ddmc.service.dto.stock.StockInboundCommand;
import com.ddmc.service.dto.stock.StockInitCommand;
import com.ddmc.service.dto.stock.StockListQuery;
import com.ddmc.service.dto.stock.StockListVo;
import com.ddmc.service.dto.stock.StockLogListVo;
import com.ddmc.service.dto.stock.StockLogQuery;
import com.ddmc.service.dto.stock.StockWarningCommand;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.mapper.DdProductStockLogMapper;
import com.ddmc.service.mapper.DdProductStockMapper;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.model.DdProductStockLog;
import com.ddmc.service.service.IDdProductService;
import com.ddmc.service.service.IDdProductStockLogService;
import com.ddmc.service.service.IDdProductStockService;
import com.ddmc.service.service.IDdStockService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 库存管理聚合服务实现（jsj-service）
 *
 * <p>业务不变量：</p>
 * <ul>
 *     <li>库存以SKU为最小管理单位，一个SKU对应一条库存记录（uk_stock_sku），同一SKU只能初始化一次</li>
 *     <li>库存变动与流水写入在同一事务中完成，任意一步失败整体回滚</li>
 *     <li>并发控制：所有写操作按固定顺序加行锁（商品行 → SKU行 → 库存行），读取最新已提交数据后再校验</li>
 *     <li>变动前后数量均来自数据库真实库存，保证 变动前库存 + 变动数量 = 变动后库存，且库存不为负</li>
 *     <li>库存预警仅修改阈值，不生成库存数量变动流水；盘点数量无变化时不生成虚假流水</li>
 *     <li>停用SKU仍保留库存与历史流水，允许盘点调整等维护，不允许用于后续新订单购买</li>
 *     <li>流水只允许查询，不提供修改/删除能力</li>
 * </ul>
 */
@Service
@Slf4j
public class DdStockServiceImpl implements IDdStockService {

    /** 变动类型：库存初始化 */
    public static final int CHANGE_TYPE_INIT = 1;
    /** 变动类型：商品入库 */
    public static final int CHANGE_TYPE_INBOUND = 2;
    /** 变动类型：盘点调整 */
    public static final int CHANGE_TYPE_ADJUST = 3;
    /** 变动类型：下单扣减 */
    public static final int CHANGE_TYPE_ORDER_DEDUCT = 4;
    /** 变动类型：取消返还 */
    public static final int CHANGE_TYPE_CANCEL_RETURN = 5;
    /** 变动类型：退款返还 */
    public static final int CHANGE_TYPE_REFUND_RETURN = 6;

    /** 库存状态：未初始化 */
    public static final int STOCK_STATUS_UNINITIALIZED = 0;
    /** 库存状态：缺货 */
    public static final int STOCK_STATUS_OUT_OF_STOCK = 1;
    /** 库存状态：库存预警 */
    public static final int STOCK_STATUS_WARNING = 2;
    /** 库存状态：库存正常 */
    public static final int STOCK_STATUS_NORMAL = 3;

    /** 库存/预警数量上限，避免整数溢出与异常大数 */
    private static final int MAX_QUANTITY = 99999999;
    private static final int MAX_REMARK_LENGTH = 255;

    @Resource
    private IDdProductStockService ddProductStockService;
    @Resource
    private IDdProductStockLogService ddProductStockLogService;
    @Resource
    private IDdProductService ddProductService;

    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductSkuMapper ddProductSkuMapper;
    @Resource
    private DdProductStockMapper ddProductStockMapper;
    @Resource
    private DdProductStockLogMapper ddProductStockLogMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;

    // ==================== 查询 ====================

    @Override
    public void prepareQuery(StockListQuery query) {
        if (query == null) {
            return;
        }
        // categoryIds 只由服务层按分类树计算，忽略前端直接传入的值
        query.setCategoryIds(query.getCategoryId() == null
                ? null : ddProductService.resolveCategoryIds(query.getCategoryId()));
    }

    @Override
    public List<StockListVo> selectStockList(StockListQuery query) {
        return ddProductStockMapper.selectStockList(query == null ? new StockListQuery() : query);
    }

    @Override
    public List<StockLogListVo> selectStockLogList(StockLogQuery query) {
        return ddProductStockLogMapper.selectStockLogList(query == null ? new StockLogQuery() : query);
    }

    // ==================== 库存初始化 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public StockChangeResultVo initStock(StockInitCommand command) {
        if (command == null) {
            throw new BusinessException("库存初始化参数不能为空");
        }
        Long skuId = command.getSkuId();
        if (skuId == null) {
            throw new BusinessException("SKU不能为空");
        }
        Integer stockQuantity = command.getStockQuantity();
        if (stockQuantity == null || stockQuantity < 0) {
            throw new BusinessException("初始库存数量不能为空且不能小于0");
        }
        if (stockQuantity > MAX_QUANTITY) {
            throw new BusinessException("库存数量不能超过" + MAX_QUANTITY);
        }
        int warningQuantity = command.getWarningQuantity() == null ? 0 : command.getWarningQuantity();
        validateWarningQuantity(warningQuantity);
        String remark = normalizeRemark(command.getRemark(), false);

        // 统一加锁顺序：商品行 -> SKU行 -> 库存行，读取最新数据后再校验
        DdProductSku sku = lockSkuWithSpu(skuId);
        DdProductStock existingStock = ddProductStockMapper.lockBySkuId(skuId);
        if (existingStock != null) {
            throw new BusinessException("该SKU已初始化库存，请勿重复初始化");
        }
        long pendingReturn = pendingUnpaidQuantity(skuId);
        if ((long) stockQuantity + pendingReturn > MAX_QUANTITY) {
            throw new BusinessException("初始库存数量与待支付订单可返还数量合计不能超过" + MAX_QUANTITY
                    + "（待支付订单占用返还容量" + pendingReturn + "）");
        }

        Long operatorId = command.getOperatorId();
        DdProductStock stock = new DdProductStock();
        stock.setSkuId(sku.getId());
        stock.setStockQuantity(stockQuantity);
        stock.setWarningQuantity(warningQuantity);
        stock.setIsDelete(0);
        stock.setCreateBy(operatorId);
        stock.setUpdateBy(operatorId);
        try {
            if (!ddProductStockService.save(stock)) {
                throw new BusinessException("库存初始化失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            // 并发重复初始化由唯一索引 uk_stock_sku 兜底
            log.warn("库存初始化触发唯一约束冲突, skuId={}", skuId, e);
            throw new BusinessException("该SKU已初始化库存，请勿重复初始化");
        }

        writeLog(skuId, null, CHANGE_TYPE_INIT, stockQuantity, 0, stockQuantity,
                StringUtils.hasText(remark) ? remark : "库存初始化", operatorId, OPERATOR_TYPE_ADMIN);
        return buildResult(skuId, 0, stockQuantity, stockQuantity, warningQuantity, true);
    }

    // ==================== 商品入库 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public StockChangeResultVo inbound(StockInboundCommand command) {
        if (command == null) {
            throw new BusinessException("入库参数不能为空");
        }
        Long skuId = command.getSkuId();
        if (skuId == null) {
            throw new BusinessException("SKU不能为空");
        }
        Integer quantity = command.getQuantity();
        if (quantity == null || quantity <= 0) {
            throw new BusinessException("入库数量必须为正整数");
        }
        if (quantity > MAX_QUANTITY) {
            throw new BusinessException("入库数量不能超过" + MAX_QUANTITY);
        }
        String remark = normalizeRemark(command.getRemark(), true);

        lockSkuWithSpu(skuId);
        DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
        if (stock == null) {
            throw new BusinessException("该SKU尚未初始化库存，请先初始化库存");
        }
        int before = safeInt(stock.getStockQuantity());
        long afterLong = (long) before + quantity;
        long pendingReturn = pendingUnpaidQuantity(skuId);
        // 待支付订单可能取消并返还库存，入库时必须为其保留返还容量，避免后续取消订单因超过上限失败
        if (afterLong + pendingReturn > MAX_QUANTITY) {
            throw new BusinessException("入库后库存与待支付订单可返还数量合计不能超过" + MAX_QUANTITY
                    + "（待支付订单占用返还容量" + pendingReturn + "）");
        }
        int after = (int) afterLong;
        int warning = safeInt(stock.getWarningQuantity());

        updateStockQuantity(stock.getId(), after, command.getOperatorId());
        writeLog(skuId, null, CHANGE_TYPE_INBOUND, quantity, before, after, remark,
                command.getOperatorId(), OPERATOR_TYPE_ADMIN);
        return buildResult(skuId, before, quantity, after, warning, true);
    }

    // ==================== 盘点调整 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public StockChangeResultVo adjust(StockAdjustCommand command) {
        if (command == null) {
            throw new BusinessException("盘点调整参数不能为空");
        }
        Long skuId = command.getSkuId();
        if (skuId == null) {
            throw new BusinessException("SKU不能为空");
        }
        Integer actualQuantity = command.getActualQuantity();
        if (actualQuantity == null || actualQuantity < 0) {
            throw new BusinessException("实际盘点数量不能为空且不能小于0");
        }
        if (actualQuantity > MAX_QUANTITY) {
            throw new BusinessException("实际盘点数量不能超过" + MAX_QUANTITY);
        }
        String remark = normalizeRemark(command.getRemark(), true);

        lockSkuWithSpu(skuId);
        DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
        if (stock == null) {
            throw new BusinessException("该SKU尚未初始化库存，请先初始化库存");
        }
        int before = safeInt(stock.getStockQuantity());
        int warning = safeInt(stock.getWarningQuantity());
        long pendingReturn = pendingUnpaidQuantity(skuId);
        // 盘点后的库存必须为待支付订单保留可返还容量，禁止截断返还数量
        if ((long) actualQuantity + pendingReturn > MAX_QUANTITY) {
            throw new BusinessException("盘点后库存与待支付订单可返还数量合计不能超过" + MAX_QUANTITY
                    + "（待支付订单占用返还容量" + pendingReturn + "）");
        }
        int changeQuantity = actualQuantity - before;
        if (changeQuantity == 0) {
            // 库存没有实际变化时不生成虚假变动流水
            return buildResult(skuId, before, 0, before, warning, false);
        }

        updateStockQuantity(stock.getId(), actualQuantity, command.getOperatorId());
        writeLog(skuId, null, CHANGE_TYPE_ADJUST, changeQuantity, before, actualQuantity, remark,
                command.getOperatorId(), OPERATOR_TYPE_ADMIN);
        return buildResult(skuId, before, changeQuantity, actualQuantity, warning, true);
    }

    // ==================== 库存预警 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateWarning(StockWarningCommand command) {
        if (command == null) {
            throw new BusinessException("预警设置参数不能为空");
        }
        Long skuId = command.getSkuId();
        if (skuId == null) {
            throw new BusinessException("SKU不能为空");
        }
        Integer warningQuantity = command.getWarningQuantity();
        if (warningQuantity == null || warningQuantity < 0) {
            throw new BusinessException("库存预警数量不能为空且不能小于0");
        }
        validateWarningQuantity(warningQuantity);

        lockSkuWithSpu(skuId);
        DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
        if (stock == null) {
            throw new BusinessException("该SKU尚未初始化库存，请先初始化库存后再设置预警值");
        }
        if (Objects.equals(stock.getWarningQuantity(), warningQuantity)) {
            return true;
        }
        // 仅修改预警阈值，不生成库存数量变动流水
        ddProductStockService.update(Wrappers.<DdProductStock>lambdaUpdate()
                .eq(DdProductStock::getId, stock.getId())
                .set(DdProductStock::getWarningQuantity, warningQuantity)
                .set(DdProductStock::getUpdateBy, command.getOperatorId()));
        return true;
    }

    // ==================== 通用库存变动（供订单/退款模块复用） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StockChangeResultVo applyStockChange(Long skuId, Integer changeType, Integer changeQuantity,
                                                Long orderId, String remark, Long operatorId) {
        // 兼容旧调用：订单相关变动（4下单扣减/5取消返还/6退款返还）默认按消费者身份记录操作人
        Integer defaultType = changeType != null
                && (changeType == CHANGE_TYPE_ORDER_DEDUCT || changeType == CHANGE_TYPE_CANCEL_RETURN
                || changeType == CHANGE_TYPE_REFUND_RETURN)
                ? OPERATOR_TYPE_CONSUMER : OPERATOR_TYPE_ADMIN;
        return applyStockChange(skuId, changeType, changeQuantity, orderId, remark, operatorId, defaultType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StockChangeResultVo applyStockChange(Long skuId, Integer changeType, Integer changeQuantity,
                                                Long orderId, String remark, Long operatorId, Integer operatorType) {
        if (skuId == null) {
            throw new BusinessException("SKU不能为空");
        }
        if (changeType == null || changeType < CHANGE_TYPE_ORDER_DEDUCT || changeType > CHANGE_TYPE_REFUND_RETURN) {
            throw new BusinessException("库存变动类型不合法，仅支持下单扣减、取消返还、退款返还");
        }
        if (changeQuantity == null || changeQuantity == 0) {
            throw new BusinessException("库存变动数量不能为0");
        }
        if (Math.abs((long) changeQuantity) > MAX_QUANTITY) {
            throw new BusinessException("库存变动数量超出上限");
        }
        if (operatorType == null || (operatorType != OPERATOR_TYPE_ADMIN && operatorType != OPERATOR_TYPE_CONSUMER)) {
            throw new BusinessException("库存流水操作人类型不合法");
        }
        String finalRemark = StringUtils.hasText(remark) ? remark.trim() : "库存变动";
        if (finalRemark.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException("变动原因长度不能超过" + MAX_REMARK_LENGTH + "个字符");
        }

        lockSkuWithSpu(skuId);
        DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
        if (stock == null) {
            throw new BusinessException("该SKU尚未初始化库存");
        }
        int before = safeInt(stock.getStockQuantity());
        int warning = safeInt(stock.getWarningQuantity());
        long afterLong = (long) before + changeQuantity;
        if (afterLong < 0) {
            throw new BusinessException("库存不足，当前可售库存为" + before);
        }
        if (afterLong > MAX_QUANTITY) {
            throw new BusinessException("库存数量超出上限（" + MAX_QUANTITY + "）");
        }
        int after = (int) afterLong;

        updateStockQuantity(stock.getId(), after, operatorId);
        writeLog(skuId, orderId, changeType, changeQuantity, before, after, finalRemark, operatorId, operatorType);
        return buildResult(skuId, before, changeQuantity, after, warning, true);
    }

    // ==================== 内部方法 ====================

    /**
     * 按固定顺序加锁并返回最新已提交的SKU：商品行 -> SKU行。
     * 与商品编辑使用同一把商品行锁，避免一边删除/修改SKU，另一边创建库存记录。
     */
    private DdProductSku lockSkuWithSpu(Long skuId) {
        // 先读取SKU拿到spuId（仅用于定位加锁对象，不作为校验依据）
        DdProductSku snapshot = ddProductSkuMapper.selectById(skuId);
        if (snapshot == null) {
            throw new BusinessException("SKU不存在或已删除");
        }
        DdProductSpu spu = ddProductSpuMapper.lockById(snapshot.getSpuId());
        if (spu == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        // 持有商品行锁后，以锁定读获取最新SKU数据，避免使用过期快照
        DdProductSku sku = ddProductSkuMapper.lockById(skuId);
        if (sku == null) {
            throw new BusinessException("SKU不存在或已删除");
        }
        return sku;
    }

    private void updateStockQuantity(Long stockId, int quantity, Long operatorId) {
        boolean updated = ddProductStockService.update(Wrappers.<DdProductStock>lambdaUpdate()
                .eq(DdProductStock::getId, stockId)
                .set(DdProductStock::getStockQuantity, quantity)
                .set(DdProductStock::getUpdateBy, operatorId));
        if (!updated) {
            // 写库存失败必须抛出异常，保证库存流水与库存变动同事务整体回滚
            throw new BusinessException("库存更新失败，请重试");
        }
    }

    private void writeLog(Long skuId, Long orderId, int changeType, int changeQuantity,
                          int beforeQuantity, int afterQuantity, String remark, Long operatorId,
                          Integer operatorType) {
        DdProductStockLog stockLog = new DdProductStockLog();
        stockLog.setSkuId(skuId);
        stockLog.setOrderId(orderId);
        stockLog.setChangeType(changeType);
        stockLog.setChangeQuantity(changeQuantity);
        stockLog.setBeforeQuantity(beforeQuantity);
        stockLog.setAfterQuantity(afterQuantity);
        stockLog.setRemark(remark);
        stockLog.setOperatorType(operatorType == null ? OPERATOR_TYPE_ADMIN : operatorType);
        stockLog.setIsDelete(0);
        stockLog.setCreateBy(operatorId);
        stockLog.setUpdateBy(operatorId);
        if (!ddProductStockLogService.save(stockLog)) {
            // 写流水失败必须抛出异常，保证库存变动整体回滚
            throw new BusinessException("库存流水记录失败，请重试");
        }
    }

    /**
     * 统计该SKU待支付未支付订单占用的可返还库存数量（订单取消时需返还，库存增长操作必须为其保留容量）
     */
    private long pendingUnpaidQuantity(Long skuId) {
        if (skuId == null) {
            return 0L;
        }
        long pending = ddOrderItemMapper.sumPendingUnpaidQuantityBySkuId(skuId);
        return Math.max(0L, pending);
    }

    private StockChangeResultVo buildResult(Long skuId, int before, int change, int after,
                                            int warningQuantity, boolean changed) {
        StockChangeResultVo vo = new StockChangeResultVo();
        vo.setSkuId(skuId);
        vo.setBeforeQuantity(before);
        vo.setChangeQuantity(change);
        vo.setAfterQuantity(after);
        vo.setStockStatus(resolveStockStatus(after, warningQuantity));
        vo.setChanged(changed);
        return vo;
    }

    private int resolveStockStatus(int stockQuantity, int warningQuantity) {
        if (stockQuantity <= 0) {
            return STOCK_STATUS_OUT_OF_STOCK;
        }
        return stockQuantity <= warningQuantity ? STOCK_STATUS_WARNING : STOCK_STATUS_NORMAL;
    }

    private void validateWarningQuantity(int warningQuantity) {
        if (warningQuantity < 0) {
            throw new BusinessException("库存预警数量不能小于0");
        }
        if (warningQuantity > MAX_QUANTITY) {
            throw new BusinessException("库存预警数量不能超过" + MAX_QUANTITY);
        }
    }

    private String normalizeRemark(String remark, boolean required) {
        String value = remark == null ? "" : remark.trim();
        if (required && !StringUtils.hasText(value)) {
            throw new BusinessException("变动原因不能为空");
        }
        if (value.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException("变动原因长度不能超过" + MAX_REMARK_LENGTH + "个字符");
        }
        return value;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}
