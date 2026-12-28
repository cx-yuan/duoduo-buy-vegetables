package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.cart.CartItemVo;
import com.ddmc.service.dto.cart.CartListVo;
import com.ddmc.service.dto.order.OrderCancelCommand;
import com.ddmc.service.dto.order.OrderCreateCommand;
import com.ddmc.service.dto.order.OrderCreateItemCommand;
import com.ddmc.service.dto.order.OrderCreateResultVo;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.dto.order.OrderListItemVo;
import com.ddmc.service.dto.order.OrderListQuery;
import com.ddmc.service.dto.order.OrderPageVo;
import com.ddmc.service.dto.order.OrderPreviewItemVo;
import com.ddmc.service.dto.order.OrderPreviewVo;
import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.ddmc.service.dto.refund.OrderBatchInfoRow;
import com.ddmc.service.mapper.DdCartItemMapper;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.mapper.DdProductCategoryMapper;
import com.ddmc.service.mapper.DdProductReviewMapper;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.mapper.DdProductStockMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.model.DdCartItem;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.model.User;
import com.ddmc.service.service.ICartService;
import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.service.IDdStockService;
import com.ddmc.service.service.IOrderService;
import com.ddmc.service.service.IPickupPointManageService;
import com.ddmc.service.support.MoneySupport;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.RefundConstants;
import com.ddmc.service.support.RefundRuleSupport;
import com.ddmc.service.support.StockReturnLockSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * 消费者端订单服务实现（jsj-service）
 *
 * <p>下单事务约定：</p>
 * <ul>
 *     <li>createOrder 使用 READ_COMMITTED 隔离级别 + 显式行锁，避免 RR 旧快照导致并发调价/上下架/改规格/停用自提点后下单结果错误</li>
 *     <li>统一锁顺序：user -> dd_leader -> dd_pickup_point -> dd_product_category(按ID升序) -> dd_product_spu(升序)
 *         -> dd_product_sku(升序) -> dd_product_stock(升序)</li>
 *     <li>下单校验与金额计算全部基于锁定后的最新 SPU/SKU/库存/分类/自提点数据，不直接使用购物车查询结果作为最终依据</li>
 * </ul>
 */
@Service
@Slf4j
public class OrderServiceImpl implements IOrderService {

    /** 用户状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;
    /** 商品状态：已上架 */
    private static final int PUBLISH_STATUS_ONLINE = 1;
    /** SKU状态：启用 */
    private static final int SKU_STATUS_ENABLED = 1;
    /** 分类状态：启用 */
    private static final int CATEGORY_STATUS_ENABLED = 1;
    /** 自提点/团长状态：启用 */
    private static final int STATUS_ENABLED = 1;
    /** 最大购买数量（与购物车/商品详情保持一致） */
    private static final int MAX_QUANTITY = 999;
    /** 需重新确认的业务变化错误码（前端据此提示并刷新订单确认页） */
    public static final int CODE_RECONFIRM = 409;

    private static final Pattern REQUEST_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_.:-]{1,64}$");
    private static final String DEFAULT_SPEC_TEXT = "默认";
    /** 订单快照字段长度上限（与表结构保持一致，禁止截断） */
    private static final int MAX_SPU_NAME_LENGTH = 128;
    private static final int MAX_SKU_NAME_LENGTH = 128;
    private static final int MAX_SPEC_TEXT_LENGTH = 512;
    private static final int MAX_UNIT_NAME_LENGTH = 16;
    private static final int MAX_IMAGE_URL_LENGTH = 512;
    private static final int MAX_PICKUP_NAME_LENGTH = 128;
    private static final int MAX_PICKUP_ADDRESS_LENGTH = 512;
    private static final int MAX_PICKUP_CONTACT_LENGTH = 64;
    private static final int MAX_PICKUP_PHONE_LENGTH = 20;

    @Resource
    private UserMapper userMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdPickupVerifyLogMapper ddPickupVerifyLogMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private DdProductReviewMapper ddProductReviewMapper;
    @Resource
    private DdCartItemMapper ddCartItemMapper;
    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private DdProductCategoryMapper ddProductCategoryMapper;
    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductSkuMapper ddProductSkuMapper;
    @Resource
    private DdProductStockMapper ddProductStockMapper;
    @Resource
    private ICartService cartService;
    @Resource
    private IPickupPointManageService pickupPointManageService;
    @Resource
    private IDdStockService ddStockService;
    @Resource
    private IDdProductSkuSpecService ddProductSkuSpecService;
    @Resource
    private IDdProductSpecService ddProductSpecService;
    @Resource
    private IDdProductSpecValueService ddProductSpecValueService;
    @Resource
    private IDdProductImageService ddProductImageService;
    @Resource
    private StockReturnLockSupport stockReturnLockSupport;

    // ==================== 订单确认预览 ====================

    @Override
    public OrderPreviewVo previewOrder(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        OrderPreviewVo vo = new OrderPreviewVo();
        LocalDate pickupDate = nextPickupDate();
        vo.setPickupDate(pickupDate.format(OrderConstants.DATE_FORMATTER));

        ConsumerPickupPointVo pickupPoint = pickupPointManageService.selectCurrentPickupPoint(userId);
        vo.setPickupPoint(pickupPoint);
        boolean pickupUsable = pickupPoint != null && pickupPoint.getPickupPointId() != null
                && Boolean.TRUE.equals(pickupPoint.getAvailable());

        CartListVo cart = cartService.getCart(userId);
        List<OrderPreviewItemVo> previewItems = new ArrayList<>();
        int totalQuantity = 0;
        long totalAmount = 0L;
        if (cart != null && cart.getItems() != null) {
            for (CartItemVo item : cart.getItems()) {
                if (!Boolean.TRUE.equals(item.getValid()) || !Boolean.TRUE.equals(item.getChecked())) {
                    continue;
                }
                if (item.getSalePriceCent() == null || item.getSubtotalCent() == null) {
                    // 服务端校验兜底：价格异常商品不进入结算
                    continue;
                }
                OrderPreviewItemVo itemVo = new OrderPreviewItemVo();
                itemVo.setCartItemId(item.getCartItemId());
                itemVo.setSpuId(item.getSpuId());
                itemVo.setSkuId(item.getSkuId());
                itemVo.setSpuName(item.getSpuName());
                itemVo.setSkuName(item.getSkuName());
                itemVo.setSpecText(item.getSpecText());
                itemVo.setUnitName(item.getUnitName());
                itemVo.setImageUrl(item.getCoverImage());
                itemVo.setUnitPriceCent(item.getSalePriceCent());
                itemVo.setQuantity(item.getQuantity());
                itemVo.setAmountCent(item.getSubtotalCent());
                previewItems.add(itemVo);
                totalQuantity += item.getQuantity();
                totalAmount = MoneySupport.add(totalAmount, item.getSubtotalCent());
            }
        }
        vo.setItems(previewItems);
        vo.setTotalQuantity(totalQuantity);
        vo.setTotalAmountCent(totalAmount);

        String blockReason = null;
        if (pickupPoint == null || pickupPoint.getPickupPointId() == null) {
            blockReason = "请先选择自提点";
        } else if (!pickupUsable) {
            blockReason = "当前自提点已停用，请重新选择";
        } else if (previewItems.isEmpty()) {
            blockReason = "请先在购物车勾选有效商品";
        }
        vo.setCanSubmit(blockReason == null);
        vo.setSubmitBlockReason(blockReason);
        return vo;
    }

    // ==================== 创建订单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public OrderCreateResultVo createOrder(Long userId, OrderCreateCommand command) {
        try {
            return doCreateOrder(userId, command);
        } catch (BusinessException e) {
            if (e.getCode() != null) {
                // 409（需重新确认）等已明确错误码的业务异常原样抛出
                throw e;
            }
            // 明确业务拒绝（参数校验/库存不足/商品失效/幂等标识冲突等）：事务回滚、订单未创建，
            // 使用独立业务状态码供前端区分业务拒绝与结果未知
            throw new BusinessException(e.getMessage(), OrderConstants.ORDER_CREATE_REJECTED_CODE);
        }
    }

    private OrderCreateResultVo doCreateOrder(Long userId, OrderCreateCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (command == null) {
            throw new BusinessException("下单参数不能为空");
        }
        String clientRequestId = normalizeRequestId(command.getClientRequestId());
        Long pickupPointId = command.getPickupPointId();
        if (pickupPointId == null) {
            throw new BusinessException("请选择自提点");
        }
        String expectedPointName = trim(command.getExpectedPickupPointName());
        String expectedPointAddress = trim(command.getExpectedPickupPointAddress());
        String expectedContactName = trim(command.getExpectedPickupContactName());
        String expectedContactPhone = trim(command.getExpectedPickupContactPhone());
        if (!StringUtils.hasText(expectedPointName) || !StringUtils.hasText(expectedPointAddress)
                || !StringUtils.hasText(expectedContactName) || !StringUtils.hasText(expectedContactPhone)) {
            throw new BusinessException("自提点信息不能为空，请刷新订单确认页后重试");
        }
        String expectedPickupDate = trim(command.getExpectedPickupDate());
        if (!StringUtils.hasText(expectedPickupDate)) {
            throw new BusinessException("提货日期不能为空，请刷新订单确认页后重试");
        }
        if (command.getExpectedTotalQuantity() == null || command.getExpectedTotalQuantity() < 0) {
            throw new BusinessException("商品总数量不能为空");
        }
        if (command.getExpectedTotalAmountCent() == null || command.getExpectedTotalAmountCent() < 0) {
            throw new BusinessException("订单金额不能为空");
        }
        String remark = normalizeRemark(command.getRemark());
        Map<Long, OrderCreateItemCommand> expectedMap = normalizeExpectedItems(command.getItems());
        String requestHash = buildRequestHash(pickupPointId, expectedPointName, expectedPointAddress,
                expectedContactName, expectedContactPhone, expectedPickupDate,
                command.getExpectedTotalQuantity(), command.getExpectedTotalAmountCent(), remark, expectedMap);

        // 1. 统一先锁定用户行：串行化同一用户的下单/取消/购物车写操作
        requireActiveUserForUpdate(userId);

        // 2. 幂等校验：相同用户+请求标识，参数一致返回原订单，参数不一致拒绝
        DdOrder existing = ddOrderMapper.selectByUserAndRequestId(userId, clientRequestId);
        if (existing != null) {
            return resolveIdempotentResult(existing, requestHash);
        }

        // 3. 校验当前已选自提点与客户端确认一致；按统一锁顺序 leader -> pickup_point 锁定最新数据
        ConsumerPickupPointVo currentPoint = pickupPointManageService.selectCurrentPickupPoint(userId);
        if (currentPoint == null || currentPoint.getPickupPointId() == null) {
            throw new BusinessException("请先选择自提点");
        }
        if (!Objects.equals(currentPoint.getPickupPointId(), pickupPointId)) {
            throw new BusinessException("自提点已发生变化，请重新确认", CODE_RECONFIRM);
        }
        if (!Boolean.TRUE.equals(currentPoint.getAvailable())) {
            throw new BusinessException("当前自提点已停用，请重新选择", CODE_RECONFIRM);
        }
        DdPickupPoint pointSnapshot = ddPickupPointMapper.selectById(pickupPointId);
        if (pointSnapshot == null || pointSnapshot.getLeaderId() == null) {
            throw new BusinessException("自提点已停用或不可用，请重新选择", CODE_RECONFIRM);
        }
        DdLeader lockedLeader = ddLeaderMapper.lockById(pointSnapshot.getLeaderId());
        if (lockedLeader == null || !Objects.equals(lockedLeader.getStatus(), STATUS_ENABLED)) {
            throw new BusinessException("自提点所属团长已停用，请重新选择自提点", CODE_RECONFIRM);
        }
        DdPickupPoint lockedPoint = ddPickupPointMapper.lockById(pickupPointId);
        if (lockedPoint == null) {
            throw new BusinessException("自提点已停用或不可用，请重新选择", CODE_RECONFIRM);
        }
        if (!Objects.equals(lockedPoint.getLeaderId(), pointSnapshot.getLeaderId())) {
            throw new BusinessException("自提点信息已发生变化，请重新确认", CODE_RECONFIRM);
        }
        if (!Objects.equals(lockedPoint.getStatus(), STATUS_ENABLED)) {
            throw new BusinessException("当前自提点已停用，请重新选择", CODE_RECONFIRM);
        }
        // 自提点可用性：团长后台账号正常且拥有有效社区团长角色（READ_COMMITTED 读取最新已提交数据）
        if (ddLeaderMapper.countValidLeaderAccount(lockedLeader.getId()) <= 0) {
            throw new BusinessException("当前自提点不可用，请重新选择", CODE_RECONFIRM);
        }
        String lockedAddress = buildFullAddress(lockedPoint);
        if (!Objects.equals(lockedPoint.getPointName(), expectedPointName)
                || !Objects.equals(lockedAddress, expectedPointAddress)
                || !Objects.equals(lockedPoint.getContactName(), expectedContactName)
                || !Objects.equals(lockedPoint.getContactPhone(), expectedContactPhone)) {
            throw new BusinessException("自提点信息已发生变化，请重新确认", CODE_RECONFIRM);
        }
        validatePickupSnapshotLengths(lockedPoint, lockedAddress);

        // 4. 提货日期按中国时区由服务端计算（今日下单、次日自提），不接受客户端任意修改
        LocalDate pickupDate = nextPickupDate();
        String pickupDateText = pickupDate.format(OrderConstants.DATE_FORMATTER);
        if (!pickupDateText.equals(expectedPickupDate)) {
            throw new BusinessException("提货日期已发生变化，请重新确认", CODE_RECONFIRM);
        }

        // 5. 读取当前用户勾选的购物车记录，并按统一稳定顺序锁定最新商品/分类/库存数据
        List<DdCartItem> checkedItems = loadCheckedCartItems(userId);
        if (checkedItems.isEmpty()) {
            throw new BusinessException("请先在购物车勾选要结算的商品");
        }
        List<Long> checkedSkuIds = new ArrayList<>();
        for (DdCartItem item : checkedItems) {
            if (item.getSkuId() != null && !checkedSkuIds.contains(item.getSkuId())) {
                checkedSkuIds.add(item.getSkuId());
            }
        }
        checkedSkuIds.sort(Comparator.naturalOrder());

        // 发现待锁定的 SPU/分类（仅用于确定加锁对象，后续校验全部使用锁定后的最新数据）
        Set<Long> spuIdsToLock = new TreeSet<>();
        Map<Long, DdProductSku> skuSnapshots = new HashMap<>();
        for (Long skuId : checkedSkuIds) {
            DdProductSku skuSnapshot = ddProductSkuMapper.selectById(skuId);
            if (skuSnapshot != null) {
                skuSnapshots.put(skuId, skuSnapshot);
                if (skuSnapshot.getSpuId() != null) {
                    spuIdsToLock.add(skuSnapshot.getSpuId());
                }
            }
        }
        Map<Long, DdProductSpu> spuSnapshots = new HashMap<>();
        Set<Long> categoryIdsToLock = new TreeSet<>();
        for (Long spuId : spuIdsToLock) {
            DdProductSpu spuSnapshot = ddProductSpuMapper.selectById(spuId);
            if (spuSnapshot != null) {
                spuSnapshots.put(spuId, spuSnapshot);
                collectCategoryChainForLock(spuSnapshot.getCategoryId(), categoryIdsToLock);
            }
        }

        // 5.1 锁定分类链（按分类ID升序），与分类编辑/启停/删除的分类行锁串行
        Map<Long, DdProductCategory> lockedCategories = new HashMap<>();
        for (Long categoryId : categoryIdsToLock) {
            DdProductCategory category = ddProductCategoryMapper.lockById(categoryId);
            if (category != null) {
                lockedCategories.put(categoryId, category);
            }
        }
        // 5.2 锁定 SPU（升序）
        Map<Long, DdProductSpu> lockedSpus = new HashMap<>();
        for (Long spuId : spuIdsToLock) {
            DdProductSpu spu = ddProductSpuMapper.lockById(spuId);
            if (spu == null) {
                continue;
            }
            DdProductSpu snapshot = spuSnapshots.get(spuId);
            if (snapshot != null && !Objects.equals(snapshot.getCategoryId(), spu.getCategoryId())) {
                // 加锁前分类被管理员变更：原分类链未锁定，提示重新确认，避免基于未锁定分类下单
                throw new BusinessException("商品分类已发生变化，请重新确认", CODE_RECONFIRM);
            }
            lockedSpus.put(spuId, spu);
        }
        // 5.3 锁定 SKU（升序）
        Map<Long, DdProductSku> lockedSkus = new HashMap<>();
        for (Long skuId : checkedSkuIds) {
            DdProductSku sku = ddProductSkuMapper.lockById(skuId);
            if (sku != null) {
                lockedSkus.put(skuId, sku);
            }
        }
        // 5.4 锁定库存（升序）
        Map<Long, DdProductStock> lockedStocks = new HashMap<>();
        for (Long skuId : checkedSkuIds) {
            if (!lockedSkus.containsKey(skuId)) {
                continue;
            }
            DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
            if (stock != null) {
                lockedStocks.put(skuId, stock);
            }
        }

        // 6. 在持有 SPU/SKU 锁后读取最新规格与图片（READ_COMMITTED 确保不会读取旧快照）
        Map<Long, String> specTextMap = buildSpecTextMap(checkedSkuIds, lockedSkus);
        Map<Long, String> skuImageMap = new HashMap<>();
        Map<Long, String> spuCoverMap = new HashMap<>();
        loadImageMaps(new ArrayList<>(lockedSpus.keySet()), skuImageMap, spuCoverMap);

        // 7. 基于锁定后的最新 SPU/SKU/库存/分类/售价构建下单明细，不直接使用购物车查询结果
        List<OrderLine> serverLines = new ArrayList<>();
        for (DdCartItem cartItem : checkedItems) {
            if (cartItem.getSkuId() == null) {
                continue;
            }
            DdProductSku sku = lockedSkus.get(cartItem.getSkuId());
            if (sku == null) {
                continue;
            }
            DdProductSpu spu = lockedSpus.get(sku.getSpuId());
            if (spu == null) {
                continue;
            }
            DdProductStock stock = lockedStocks.get(cartItem.getSkuId());
            int quantity = cartItem.getQuantity() == null ? 0 : cartItem.getQuantity();
            if (quantity <= 0 || quantity > MAX_QUANTITY) {
                continue;
            }
            if (!Objects.equals(spu.getPublishStatus(), PUBLISH_STATUS_ONLINE)) {
                continue;
            }
            if (spu.getCategoryId() == null || !isCategoryChainVisible(spu.getCategoryId(), lockedCategories)) {
                continue;
            }
            if (!Objects.equals(sku.getSpuId(), spu.getId())
                    || !Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED)) {
                continue;
            }
            if (stock == null || stock.getStockQuantity() == null || stock.getStockQuantity() <= 0
                    || quantity > stock.getStockQuantity()) {
                continue;
            }
            Long price = sku.getSalePriceCent();
            if (price == null || MoneySupport.isPriceAbnormal(price)) {
                continue;
            }
            long amount;
            try {
                amount = MoneySupport.multiply(price, quantity);
            } catch (BusinessException e) {
                continue;
            }
            String specText = specTextMap.getOrDefault(sku.getId(), DEFAULT_SPEC_TEXT);
            String imageUrl = skuImageMap.get(sku.getId());
            if (!StringUtils.hasText(imageUrl)) {
                imageUrl = spuCoverMap.get(spu.getId());
            }
            validateItemSnapshotLengths(spu.getSpuName(), sku.getSkuName(), specText, sku.getUnitName(), imageUrl);
            OrderLine line = new OrderLine();
            line.cartItemId = cartItem.getId();
            line.spuId = spu.getId();
            line.skuId = sku.getId();
            line.spuName = spu.getSpuName();
            line.skuName = StringUtils.hasText(sku.getSkuName()) ? sku.getSkuName() : spu.getSpuName();
            line.specText = specText;
            line.unitName = sku.getUnitName() == null ? "" : sku.getUnitName();
            line.imageUrl = imageUrl;
            line.unitPriceCent = price;
            line.quantity = quantity;
            line.amountCent = amount;
            serverLines.add(line);
        }
        serverLines.sort(Comparator.comparing((OrderLine line) -> line.skuId == null ? 0L : line.skuId));
        if (serverLines.isEmpty()) {
            throw new BusinessException("购物车中暂无可结算的有效商品，请返回购物车重新确认", CODE_RECONFIRM);
        }

        // 8. 与消费者确认内容比对：商品/数量/单价/金额/总数量/总金额任一变化均要求重新确认
        long totalAmount = 0L;
        int totalQuantity = 0;
        for (OrderLine line : serverLines) {
            OrderCreateItemCommand expected = expectedMap.get(line.skuId);
            if (expected == null) {
                throw new BusinessException("购物车商品已发生变化，请重新确认", CODE_RECONFIRM);
            }
            if (!Objects.equals(expected.getQuantity(), line.quantity)) {
                throw new BusinessException("购物车商品数量已发生变化，请重新确认", CODE_RECONFIRM);
            }
            if (!Objects.equals(expected.getExpectedUnitPriceCent(), line.unitPriceCent)) {
                throw new BusinessException("商品价格已发生变化，请重新确认后提交", CODE_RECONFIRM);
            }
            if (!Objects.equals(expected.getExpectedAmountCent(), line.amountCent)) {
                throw new BusinessException("商品金额已发生变化，请重新确认后提交", CODE_RECONFIRM);
            }
            long nextTotalQuantity = (long) totalQuantity + line.quantity;
            if (nextTotalQuantity > Integer.MAX_VALUE) {
                throw new BusinessException("商品总数量异常，请重新确认", CODE_RECONFIRM);
            }
            totalQuantity = (int) nextTotalQuantity;
            totalAmount = MoneySupport.add(totalAmount, line.amountCent);
        }
        if (expectedMap.size() != serverLines.size()) {
            throw new BusinessException("购物车商品已发生变化，请重新确认", CODE_RECONFIRM);
        }
        if (totalQuantity != command.getExpectedTotalQuantity()) {
            throw new BusinessException("购物车商品数量已发生变化，请重新确认", CODE_RECONFIRM);
        }
        if (totalAmount != command.getExpectedTotalAmountCent()) {
            throw new BusinessException("订单金额已发生变化，请重新确认", CODE_RECONFIRM);
        }

        // 9. 创建订单主表与完整快照（快照全部来自锁定后的最新数据）
        Date now = new Date();
        long orderId = IdWorker.getId();
        DdOrder order = new DdOrder();
        order.setId(orderId);
        order.setOrderNo("DD" + orderId);
        order.setUserId(userId);
        order.setPickupPointId(pickupPointId);
        order.setPickupPointName(lockedPoint.getPointName());
        order.setPickupPointAddress(lockedAddress);
        order.setPickupContactName(lockedPoint.getContactName());
        order.setPickupContactPhone(lockedPoint.getContactPhone());
        order.setPickupDate(java.sql.Date.valueOf(pickupDate));
        order.setPickupCode(null);
        order.setTotalQuantity(totalQuantity);
        order.setTotalAmountCent(totalAmount);
        order.setPaidAmountCent(0L);
        order.setRefundAmountCent(0L);
        order.setOrderStatus(OrderConstants.ORDER_STATUS_PENDING_PAY);
        order.setPayStatus(OrderConstants.PAY_STATUS_UNPAID);
        order.setRemark(remark);
        order.setClientRequestId(clientRequestId);
        order.setRequestHash(requestHash);
        order.setCreateBy(userId);
        order.setUpdateBy(userId);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setIsDelete(0);
        try {
            int rows = ddOrderMapper.insert(order);
            if (rows <= 0 || order.getId() == null) {
                throw new BusinessException("订单创建失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            // 数据库唯一约束兜底：并发同请求标识时返回原订单，参数不一致则拒绝
            DdOrder concurrent = ddOrderMapper.selectByUserAndRequestId(userId, clientRequestId);
            if (concurrent == null) {
                throw new BusinessException("订单创建失败，请重试");
            }
            return resolveIdempotentResult(concurrent, requestHash);
        }

        for (OrderLine line : serverLines) {
            DdOrderItem orderItem = new DdOrderItem();
            orderItem.setOrderId(orderId);
            orderItem.setSpuId(line.spuId);
            orderItem.setSkuId(line.skuId);
            orderItem.setSpuName(line.spuName);
            orderItem.setSkuName(line.skuName);
            orderItem.setSpecText(line.specText);
            orderItem.setUnitName(line.unitName);
            orderItem.setImageUrl(line.imageUrl);
            orderItem.setUnitPriceCent(line.unitPriceCent);
            orderItem.setQuantity(line.quantity);
            orderItem.setAmountCent(line.amountCent);
            orderItem.setCreateBy(userId);
            orderItem.setUpdateBy(userId);
            orderItem.setCreateTime(now);
            orderItem.setUpdateTime(now);
            orderItem.setIsDelete(0);
            int rows = ddOrderItemMapper.insert(orderItem);
            if (rows <= 0) {
                throw new BusinessException("订单明细保存失败，请重试");
            }
        }

        // 10. 扣减真实库存并写入类型4流水（操作人按消费者身份记录）
        List<OrderLine> stockLines = new ArrayList<>(serverLines);
        stockLines.sort(Comparator
                .comparing((OrderLine line) -> line.spuId == null ? 0L : line.spuId)
                .thenComparing(line -> line.skuId == null ? 0L : line.skuId));
        for (OrderLine line : stockLines) {
            ddStockService.applyStockChange(line.skuId, OrderConstants.STOCK_CHANGE_ORDER_DEDUCT,
                    -line.quantity, orderId, "订单下单扣减：" + order.getOrderNo(), userId,
                    IDdStockService.OPERATOR_TYPE_CONSUMER);
        }

        // 11. 仅删除此次成功结算的购物车明细，保留其他商品
        List<Long> settledCartIds = new ArrayList<>();
        for (OrderLine line : serverLines) {
            if (line.cartItemId != null && !settledCartIds.contains(line.cartItemId)) {
                settledCartIds.add(line.cartItemId);
            }
        }
        if (!settledCartIds.isEmpty()) {
            int deleted = ddCartItemMapper.logicDeleteByIds(userId, settledCartIds, userId, now);
            if (deleted != settledCartIds.size()) {
                throw new BusinessException("购物车商品已发生变化，请重新确认", CODE_RECONFIRM);
            }
        }
        return buildCreateResult(order);
    }

    // ==================== 我的订单 ====================

    @Override
    public OrderPageVo selectMyOrders(Long userId, OrderListQuery query) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        Integer status = query == null ? null : query.getStatus();
        if (status != null && (status < OrderConstants.ORDER_STATUS_PENDING_PAY
                || status > OrderConstants.ORDER_STATUS_REFUNDED)) {
            throw new BusinessException("订单状态筛选不合法");
        }
        int pageNum = query == null || query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query == null || query.getPageSize() == null || query.getPageSize() < 1
                ? OrderConstants.DEFAULT_PAGE_SIZE : query.getPageSize();
        if (pageSize > OrderConstants.MAX_PAGE_SIZE) {
            pageSize = OrderConstants.MAX_PAGE_SIZE;
        }
        Page<DdOrder> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<DdOrder> result = ddOrderMapper.selectPage(page, Wrappers.<DdOrder>lambdaQuery()
                .eq(DdOrder::getUserId, userId)
                .eq(status != null, DdOrder::getOrderStatus, status)
                .orderByDesc(DdOrder::getCreateTime)
                .orderByDesc(DdOrder::getId));
        List<DdOrder> orders = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        long total = result == null ? 0L : result.getTotal();

        List<OrderListItemVo> rows = new ArrayList<>();
        if (!orders.isEmpty()) {
            List<Long> orderIds = new ArrayList<>();
            for (DdOrder order : orders) {
                if (order.getId() != null) {
                    orderIds.add(order.getId());
                }
            }
            Map<Long, List<OrderItemVo>> itemMap = loadOrderItemMap(orderIds);
            Map<Long, DdRefund> latestRefundMap = loadLatestRefundMap(orderIds);
            List<Long> allItemIds = new ArrayList<>();
            for (List<OrderItemVo> orderItems : itemMap.values()) {
                for (OrderItemVo orderItem : orderItems) {
                    if (orderItem.getId() != null) {
                        allItemIds.add(orderItem.getId());
                    }
                }
            }
            Map<Long, DdProductReview> reviewMap = loadReviewMap(allItemIds);
            for (DdOrder order : orders) {
                OrderListItemVo row = new OrderListItemVo();
                row.setOrderId(order.getId());
                row.setOrderNo(order.getOrderNo());
                row.setOrderStatus(order.getOrderStatus());
                row.setPayStatus(order.getPayStatus());
                row.setTotalQuantity(order.getTotalQuantity());
                row.setTotalAmountCent(order.getTotalAmountCent());
                row.setPaidAmountCent(order.getPaidAmountCent());
                row.setPickupPointName(order.getPickupPointName());
                row.setPickupDate(formatPickupDate(order.getPickupDate()));
                row.setCreateTime(order.getCreateTime());
                row.setItems(itemMap.getOrDefault(order.getId(), new ArrayList<>()));
                DdRefund latestRefund = latestRefundMap.get(order.getId());
                boolean activeRefund = latestRefund != null && RefundConstants.isActive(latestRefund.getStatus());
                if (latestRefund != null) {
                    row.setRefundId(latestRefund.getId());
                    row.setRefundNo(latestRefund.getRefundNo());
                    row.setRefundStatus(latestRefund.getStatus());
                }
                long paid = order.getPaidAmountCent() == null ? 0L : order.getPaidAmountCent();
                long refunded = order.getRefundAmountCent() == null ? 0L : order.getRefundAmountCent();
                String applyBlock = RefundRuleSupport.resolveApplyBlockReason(order.getOrderStatus(),
                        order.getPayStatus(), Math.max(0L, paid - refunded), activeRefund);
                row.setCanApplyRefund(applyBlock == null);
                row.setRefundApplyBlockReason(applyBlock);
                // 评价资格与评价状态由后端判定（已完成、已支付、无进行中退款申请）
                String reviewBlock = resolveReviewBlockReason(order, latestRefund);
                boolean reviewEligible = reviewBlock == null;
                List<OrderItemVo> rowItems = itemMap.getOrDefault(order.getId(), new ArrayList<>());
                int reviewedCount = 0;
                for (OrderItemVo rowItem : rowItems) {
                    if (rowItem.getId() != null && reviewMap.containsKey(rowItem.getId())) {
                        reviewedCount++;
                    }
                }
                int unreviewedCount = rowItems.size() - reviewedCount;
                row.setReviewEligible(reviewEligible);
                row.setCanReview(reviewEligible && unreviewedCount > 0);
                row.setAllReviewed(!rowItems.isEmpty() && unreviewedCount == 0);
                rows.add(row);
            }
        }
        OrderPageVo vo = new OrderPageVo();
        vo.setList(rows);
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        return vo;
    }

    @Override
    public OrderDetailVo selectOrderDetail(Long userId, Long orderId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        DdOrder order = ddOrderMapper.selectOne(Wrappers.<DdOrder>lambdaQuery()
                .eq(DdOrder::getId, orderId)
                .eq(DdOrder::getUserId, userId)
                .last("limit 1"));
        if (order == null) {
            throw new BusinessException("订单不存在或无权查看");
        }
        List<DdOrderItem> items = loadOrderItems(order.getId());
        return buildDetail(order, items);
    }

    // ==================== 模拟支付 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVo payOrder(Long userId, Long orderId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        // 写操作事务内复核消费者账号有效性，统一锁顺序：user -> order
        requireActiveUserForUpdate(userId);
        // 订单行锁：支付与取消互斥
        DdOrder order = ddOrderMapper.lockByIdAndUserId(orderId, userId);
        if (order == null) {
            throw new BusinessException("订单不存在或无权操作");
        }
        // 重复支付幂等返回：已支付且已进入待配送/后续履约状态
        if (OrderConstants.isPaid(order.getPayStatus())
                && !OrderConstants.isCanceled(order.getOrderStatus())
                && !OrderConstants.isRefunded(order.getOrderStatus(), order.getPayStatus())) {
            return buildDetail(order, loadOrderItems(order.getId()));
        }
        if (!OrderConstants.isPendingPay(order.getOrderStatus(), order.getPayStatus())) {
            throw new BusinessException("当前订单状态不可支付");
        }
        String pickupDateText = formatPickupDate(order.getPickupDate());
        String today = LocalDate.now(OrderConstants.CHINA_ZONE).format(OrderConstants.DATE_FORMATTER);
        if (!OrderConstants.canPay(order.getOrderStatus(), order.getPayStatus(), pickupDateText, today)) {
            throw new BusinessException("订单已超过支付时间，请取消订单后重新下单");
        }
        Date now = new Date();
        // 支付金额直接读取订单已保存金额，不接受客户端指定；支付不再次扣减库存
        int rows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .eq(DdOrder::getId, order.getId())
                .eq(DdOrder::getUserId, userId)
                .eq(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_PAY)
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_UNPAID)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                .set(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_PAID)
                .set(DdOrder::getPaidAmountCent, order.getTotalAmountCent())
                .set(DdOrder::getPayTime, now)
                .set(DdOrder::getUpdateBy, userId)
                .set(DdOrder::getUpdateTime, now));
        if (rows <= 0) {
            DdOrder latest = ddOrderMapper.lockByIdAndUserId(orderId, userId);
            if (latest != null && OrderConstants.isPaid(latest.getPayStatus())
                    && !OrderConstants.isCanceled(latest.getOrderStatus())) {
                return buildDetail(latest, loadOrderItems(latest.getId()));
            }
            throw new BusinessException("订单状态已变更，支付失败，请刷新后重试");
        }
        order.setOrderStatus(OrderConstants.ORDER_STATUS_PENDING_DELIVERY);
        order.setPayStatus(OrderConstants.PAY_STATUS_PAID);
        order.setPaidAmountCent(order.getTotalAmountCent());
        order.setPayTime(now);
        order.setUpdateBy(userId);
        order.setUpdateTime(now);
        return buildDetail(order, loadOrderItems(order.getId()));
    }

    // ==================== 取消订单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVo cancelOrder(Long userId, Long orderId, OrderCancelCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        String reason = command == null ? null : trim(command.getReason());
        if (!StringUtils.hasText(reason)) {
            reason = OrderConstants.DEFAULT_CANCEL_REASON;
        }
        if (reason.length() > OrderConstants.MAX_CANCEL_REASON_LENGTH) {
            throw new BusinessException("取消原因长度不能超过" + OrderConstants.MAX_CANCEL_REASON_LENGTH + "个字符");
        }
        // 写操作事务内复核消费者账号有效性，统一锁顺序：user -> order
        requireActiveUserForUpdate(userId);
        // 订单行锁：支付与取消互斥
        DdOrder order = ddOrderMapper.lockByIdAndUserId(orderId, userId);
        if (order == null) {
            throw new BusinessException("订单不存在或无权操作");
        }
        // 重复取消幂等：已取消订单直接返回，不再重复返还库存
        if (OrderConstants.isCanceled(order.getOrderStatus())) {
            return buildDetail(order, loadOrderItems(order.getId()));
        }
        if (OrderConstants.isPaid(order.getPayStatus())
                || OrderConstants.isRefunded(order.getOrderStatus(), order.getPayStatus())) {
            throw new BusinessException("已支付订单不可直接取消，请通过售后处理");
        }
        if (!OrderConstants.isPendingPay(order.getOrderStatus(), order.getPayStatus())) {
            throw new BusinessException("当前订单状态不可取消");
        }
        List<DdOrderItem> items = loadOrderItems(order.getId());
        if (items.isEmpty()) {
            throw new BusinessException("订单明细不存在，无法取消");
        }
        // 统一锁顺序：SPU(升序) -> SKU(升序) -> 库存(升序)，避免与下单/库存操作死锁
        stockReturnLockSupport.lockProductRowsForReturn(items);
        // 按原订单明细准确返还SKU库存，写入类型5流水（消费者身份）；超过库存上限时抛出异常整体回滚，禁止截断返还
        List<DdOrderItem> sortedItems = new ArrayList<>(items);
        sortedItems.sort(Comparator
                .comparing((DdOrderItem item) -> item.getSpuId() == null ? 0L : item.getSpuId())
                .thenComparing(item -> item.getSkuId() == null ? 0L : item.getSkuId()));
        for (DdOrderItem item : sortedItems) {
            if (item.getSkuId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException("订单明细数据异常，无法返还库存");
            }
            try {
                ddStockService.applyStockChange(item.getSkuId(), OrderConstants.STOCK_CHANGE_CANCEL_RETURN,
                        item.getQuantity(), order.getId(), "订单取消返还：" + order.getOrderNo(), userId,
                        IDdStockService.OPERATOR_TYPE_CONSUMER);
            } catch (BusinessException e) {
                if (e.getMessage() != null && e.getMessage().contains("上限")) {
                    throw new BusinessException("取消订单失败：返还后库存将超出系统上限，请联系管理员处理");
                }
                throw e;
            }
        }
        Date now = new Date();
        int rows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .eq(DdOrder::getId, order.getId())
                .eq(DdOrder::getUserId, userId)
                .eq(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_PAY)
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_UNPAID)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_CANCELED)
                .set(DdOrder::getCancelTime, now)
                .set(DdOrder::getCancelReason, reason)
                .set(DdOrder::getUpdateBy, userId)
                .set(DdOrder::getUpdateTime, now));
        if (rows <= 0) {
            throw new BusinessException("订单状态已变更，取消失败，请刷新后重试");
        }
        order.setOrderStatus(OrderConstants.ORDER_STATUS_CANCELED);
        order.setCancelTime(now);
        order.setCancelReason(reason);
        order.setUpdateBy(userId);
        order.setUpdateTime(now);
        return buildDetail(order, items);
    }

    // ==================== 内部方法 ====================

    private User requireActiveUserForUpdate(Long userId) {
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在或已删除");
        }
        if (!Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return user;
    }

    private OrderCreateResultVo resolveIdempotentResult(DdOrder existing, String requestHash) {
        if (Objects.equals(existing.getRequestHash(), requestHash)) {
            return buildCreateResult(existing);
        }
        // 请求标识已关联已有订单（但业务参数不同）：订单可能已创建，使用独立错误码，不可按明确未创建处理
        throw new BusinessException("请求标识已使用，请勿重复提交不同订单内容",
                OrderConstants.ORDER_REQUEST_ID_CONFLICT_CODE);
    }

    private String normalizeRequestId(String value) {
        String requestId = trim(value);
        if (!StringUtils.hasText(requestId)) {
            throw new BusinessException("下单请求标识不能为空");
        }
        if (requestId.length() > OrderConstants.MAX_REQUEST_ID_LENGTH
                || !REQUEST_ID_PATTERN.matcher(requestId).matches()) {
            throw new BusinessException("下单请求标识格式不合法");
        }
        return requestId;
    }

    private String normalizeRemark(String value) {
        String remark = trim(value);
        if (!StringUtils.hasText(remark)) {
            return null;
        }
        if (remark.length() > OrderConstants.MAX_REMARK_LENGTH) {
            throw new BusinessException("订单备注长度不能超过" + OrderConstants.MAX_REMARK_LENGTH + "个字符");
        }
        return remark;
    }

    private Map<Long, OrderCreateItemCommand> normalizeExpectedItems(List<OrderCreateItemCommand> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("请选择要结算的商品");
        }
        Map<Long, OrderCreateItemCommand> map = new LinkedHashMap<>();
        for (OrderCreateItemCommand item : items) {
            if (item == null || item.getSkuId() == null) {
                throw new BusinessException("结算商品规格不能为空");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0 || item.getQuantity() > MAX_QUANTITY) {
                throw new BusinessException("结算商品数量不合法");
            }
            if (item.getExpectedUnitPriceCent() == null || item.getExpectedAmountCent() == null) {
                throw new BusinessException("结算商品金额不能为空，请刷新订单确认页后重试");
            }
            if (map.put(item.getSkuId(), item) != null) {
                throw new BusinessException("结算商品规格重复");
            }
        }
        return map;
    }

    private String buildRequestHash(Long pickupPointId, String expectedPointName, String expectedPointAddress,
                                    String expectedContactName, String expectedContactPhone,
                                    String expectedPickupDate, Integer expectedTotalQuantity,
                                    Long expectedTotalAmountCent, String remark,
                                    Map<Long, OrderCreateItemCommand> expectedMap) {
        StringBuilder sb = new StringBuilder();
        sb.append("pickupPointId=").append(pickupPointId).append('|');
        sb.append("pickupPointName=").append(expectedPointName == null ? "" : expectedPointName).append('|');
        sb.append("pickupPointAddress=").append(expectedPointAddress == null ? "" : expectedPointAddress).append('|');
        sb.append("pickupContactName=").append(expectedContactName == null ? "" : expectedContactName).append('|');
        sb.append("pickupContactPhone=").append(expectedContactPhone == null ? "" : expectedContactPhone).append('|');
        sb.append("pickupDate=").append(expectedPickupDate).append('|');
        sb.append("totalQuantity=").append(expectedTotalQuantity).append('|');
        sb.append("totalAmountCent=").append(expectedTotalAmountCent).append('|');
        sb.append("remark=").append(remark == null ? "" : remark).append('|');
        sb.append("items=");
        List<Long> skuIds = new ArrayList<>(expectedMap.keySet());
        skuIds.sort(Comparator.naturalOrder());
        for (Long skuId : skuIds) {
            OrderCreateItemCommand item = expectedMap.get(skuId);
            sb.append(skuId).append(':').append(item.getQuantity()).append(':')
                    .append(item.getExpectedUnitPriceCent()).append(':')
                    .append(item.getExpectedAmountCent()).append(';');
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new BusinessException("系统繁忙，请稍后重试");
        }
    }

    private List<DdCartItem> loadCheckedCartItems(Long userId) {
        List<DdCartItem> cartItems = ddCartItemMapper.selectByUserId(userId);
        List<DdCartItem> checked = new ArrayList<>();
        if (cartItems == null) {
            return checked;
        }
        for (DdCartItem item : cartItems) {
            if (Objects.equals(item.getIsChecked(), 1)) {
                checked.add(item);
            }
        }
        return checked;
    }

    /**
     * 收集分类及其全部上级分类ID（仅用于确定加锁对象；加锁后使用锁定数据校验）
     */
    private void collectCategoryChainForLock(Long categoryId, Set<Long> target) {
        Long cursor = categoryId;
        Set<Long> visited = new HashSet<>();
        while (cursor != null && cursor != 0L && visited.add(cursor)) {
            DdProductCategory category = ddProductCategoryMapper.selectById(cursor);
            if (category == null) {
                break;
            }
            target.add(cursor);
            cursor = category.getParentId();
        }
    }

    /**
     * 基于已锁定的分类行校验分类及所有上级分类均存在且启用
     */
    private boolean isCategoryChainVisible(Long categoryId, Map<Long, DdProductCategory> lockedCategories) {
        if (categoryId == null || lockedCategories == null) {
            return false;
        }
        Long cursor = categoryId;
        Set<Long> visited = new HashSet<>();
        while (cursor != null && cursor != 0L) {
            if (!visited.add(cursor)) {
                return false;
            }
            DdProductCategory category = lockedCategories.get(cursor);
            if (category == null || !Objects.equals(category.getStatus(), CATEGORY_STATUS_ENABLED)) {
                return false;
            }
            cursor = category.getParentId();
        }
        return true;
    }

    /**
     * 批量构建SKU规格组合文本（基于锁定后的最新SKU/规格数据，不截断）
     */
    private Map<Long, String> buildSpecTextMap(List<Long> skuIds, Map<Long, DdProductSku> skuMap) {
        Map<Long, String> result = new HashMap<>();
        if (skuIds == null || skuIds.isEmpty()) {
            return result;
        }
        List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                .in(DdProductSkuSpec::getSkuId, skuIds));
        if (relations == null || relations.isEmpty()) {
            return result;
        }
        List<Long> specIds = new ArrayList<>();
        List<Long> valueIds = new ArrayList<>();
        Map<Long, Map<Long, Long>> skuSpecValueMap = new HashMap<>();
        for (DdProductSkuSpec relation : relations) {
            if (relation.getSpecId() != null && !specIds.contains(relation.getSpecId())) {
                specIds.add(relation.getSpecId());
            }
            if (relation.getSpecValueId() != null && !valueIds.contains(relation.getSpecValueId())) {
                valueIds.add(relation.getSpecValueId());
            }
            skuSpecValueMap.computeIfAbsent(relation.getSkuId(), key -> new HashMap<>())
                    .put(relation.getSpecId(), relation.getSpecValueId());
        }
        Map<Long, DdProductSpecValue> valueMap = new HashMap<>();
        if (!valueIds.isEmpty()) {
            List<DdProductSpecValue> values = ddProductSpecValueService.list(Wrappers.<DdProductSpecValue>lambdaQuery()
                    .in(DdProductSpecValue::getId, valueIds));
            if (values != null) {
                for (DdProductSpecValue value : values) {
                    valueMap.put(value.getId(), value);
                }
            }
        }
        List<Long> spuIds = new ArrayList<>();
        for (DdProductSku sku : skuMap.values()) {
            if (sku.getSpuId() != null && !spuIds.contains(sku.getSpuId())) {
                spuIds.add(sku.getSpuId());
            }
        }
        Map<Long, List<DdProductSpec>> specsBySpu = new HashMap<>();
        if (!spuIds.isEmpty()) {
            List<DdProductSpec> specs = ddProductSpecService.list(Wrappers.<DdProductSpec>lambdaQuery()
                    .in(DdProductSpec::getSpuId, spuIds)
                    .orderByAsc(DdProductSpec::getSortOrder)
                    .orderByAsc(DdProductSpec::getId));
            if (specs != null) {
                for (DdProductSpec spec : specs) {
                    specsBySpu.computeIfAbsent(spec.getSpuId(), key -> new ArrayList<>()).add(spec);
                }
            }
        }
        for (Long skuId : skuIds) {
            DdProductSku sku = skuMap.get(skuId);
            if (sku == null) {
                continue;
            }
            Map<Long, Long> specValueMap = skuSpecValueMap.getOrDefault(skuId, Collections.emptyMap());
            List<String> names = new ArrayList<>();
            for (DdProductSpec spec : specsBySpu.getOrDefault(sku.getSpuId(), Collections.emptyList())) {
                Long valueId = specValueMap.get(spec.getId());
                if (valueId == null) {
                    continue;
                }
                DdProductSpecValue value = valueMap.get(valueId);
                if (value != null && value.getValueName() != null) {
                    names.add(value.getValueName());
                }
            }
            result.put(skuId, names.isEmpty() ? DEFAULT_SPEC_TEXT : String.join(" / ", names));
        }
        return result;
    }

    /**
     * 批量加载最新SKU专属展示图与SPU公共展示图（在持有SPU锁后读取，READ_COMMITTED 避免旧快照）
     */
    private void loadImageMaps(List<Long> spuIds, Map<Long, String> skuImageMap, Map<Long, String> spuCoverMap) {
        if (spuIds == null || spuIds.isEmpty()) {
            return;
        }
        List<DdProductImage> images = ddProductImageService.list(Wrappers.<DdProductImage>lambdaQuery()
                .in(DdProductImage::getSpuId, spuIds)
                .eq(DdProductImage::getImageType, 1)
                .orderByAsc(DdProductImage::getSortOrder)
                .orderByAsc(DdProductImage::getId));
        if (images == null) {
            return;
        }
        for (DdProductImage image : images) {
            if (image.getImageUrl() == null || image.getImageUrl().trim().isEmpty()) {
                continue;
            }
            if (image.getSkuId() != null) {
                skuImageMap.putIfAbsent(image.getSkuId(), image.getImageUrl());
            } else if (image.getSpuId() != null) {
                spuCoverMap.putIfAbsent(image.getSpuId(), image.getImageUrl());
            }
        }
    }

    private void validatePickupSnapshotLengths(DdPickupPoint point, String fullAddress) {
        if (length(point.getPointName()) > MAX_PICKUP_NAME_LENGTH
                || length(fullAddress) > MAX_PICKUP_ADDRESS_LENGTH
                || length(point.getContactName()) > MAX_PICKUP_CONTACT_LENGTH
                || length(point.getContactPhone()) > MAX_PICKUP_PHONE_LENGTH) {
            throw new BusinessException("自提点快照信息长度超出限制，暂不可下单，请联系管理员");
        }
    }

    private void validateItemSnapshotLengths(String spuName, String skuName, String specText,
                                             String unitName, String imageUrl) {
        if (length(spuName) > MAX_SPU_NAME_LENGTH
                || length(skuName) > MAX_SKU_NAME_LENGTH
                || length(specText) > MAX_SPEC_TEXT_LENGTH
                || length(unitName) > MAX_UNIT_NAME_LENGTH
                || length(imageUrl) > MAX_IMAGE_URL_LENGTH) {
            // 不允许直接截断规格/商品快照，超出长度限制时明确拒绝下单
            throw new BusinessException("商品快照信息长度超出限制，暂不可下单，请联系管理员");
        }
    }

    private int length(String value) {
        return value == null ? 0 : value.length();
    }

    /**
     * 取消订单返还库存前按稳定顺序锁定 SPU -> SKU -> 库存
     */
    private List<DdOrderItem> loadOrderItems(Long orderId) {
        if (orderId == null) {
            return new ArrayList<>();
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, orderId)
                .orderByAsc(DdOrderItem::getId));
        return items == null ? new ArrayList<>() : items;
    }

    private Map<Long, List<OrderItemVo>> loadOrderItemMap(List<Long> orderIds) {
        Map<Long, List<OrderItemVo>> result = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return result;
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .in(DdOrderItem::getOrderId, orderIds)
                .orderByAsc(DdOrderItem::getId));
        if (items == null) {
            return result;
        }
        for (DdOrderItem item : items) {
            result.computeIfAbsent(item.getOrderId(), key -> new ArrayList<>()).add(toItemVo(item));
        }
        return result;
    }

    private OrderItemVo toItemVo(DdOrderItem item) {
        OrderItemVo vo = new OrderItemVo();
        vo.setId(item.getId());
        vo.setSpuId(item.getSpuId());
        vo.setSkuId(item.getSkuId());
        vo.setSpuName(item.getSpuName());
        vo.setSkuName(item.getSkuName());
        vo.setSpecText(item.getSpecText());
        vo.setUnitName(item.getUnitName());
        vo.setImageUrl(item.getImageUrl());
        vo.setUnitPriceCent(item.getUnitPriceCent());
        vo.setQuantity(item.getQuantity());
        vo.setAmountCent(item.getAmountCent());
        return vo;
    }

    private OrderCreateResultVo buildCreateResult(DdOrder order) {
        OrderCreateResultVo vo = new OrderCreateResultVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setTotalAmountCent(order.getTotalAmountCent());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setPayStatus(order.getPayStatus());
        vo.setPickupDate(formatPickupDate(order.getPickupDate()));
        vo.setPickupPointName(order.getPickupPointName());
        return vo;
    }

    private OrderDetailVo buildDetail(DdOrder order, List<DdOrderItem> items) {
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
        // 最新退款申请：存在待审核/审核通过的退款申请时暂停有效提货码展示
        DdRefund latestRefund = ddRefundMapper.selectLatestByOrderId(order.getId());
        boolean activeRefund = latestRefund != null && RefundConstants.isActive(latestRefund.getStatus());
        // 仅本人已支付且待自提、且无进行中退款申请的有效订单返回完整提货码；其他状态均不返回有效提货码
        boolean canShowCode = OrderConstants.canShowPickupCode(order.getOrderStatus(), order.getPayStatus())
                && !activeRefund;
        vo.setPickupCode(canShowCode ? order.getPickupCode() : null);
        // 核销结果与核销时间必须来源于真实核销记录（dd_pickup_verify_log），不根据订单状态推断
        DdPickupVerifyLog verifyLog = loadVerifyLog(order.getId());
        vo.setVerified(verifyLog != null);
        vo.setVerifyTime(verifyLog == null ? null : verifyLog.getVerifyTime());
        // 售后资格与退款进度（后端返回，前端据此动态展示申请售后/查看退款进度/重新申请/已退款）
        if (latestRefund != null) {
            vo.setRefundId(latestRefund.getId());
            vo.setRefundNo(latestRefund.getRefundNo());
            vo.setRefundStatus(latestRefund.getStatus());
        }
        long paidAmount = order.getPaidAmountCent() == null ? 0L : order.getPaidAmountCent();
        long refundedAmount = order.getRefundAmountCent() == null ? 0L : order.getRefundAmountCent();
        String applyBlock = RefundRuleSupport.resolveApplyBlockReason(order.getOrderStatus(), order.getPayStatus(),
                Math.max(0L, paidAmount - refundedAmount), activeRefund);
        vo.setCanApplyRefund(applyBlock == null);
        vo.setRefundApplyBlockReason(applyBlock);
        if (latestRefund != null && RefundConstants.isApproved(latestRefund.getStatus())) {
            OrderBatchInfoRow batchInfo = loadOrderBatchInfo(order.getId());
            vo.setRefundWaitReason(RefundRuleSupport.resolveWaitReason(latestRefund.getStatus(),
                    order.getOrderStatus(), order.getPayStatus(), batchInfo));
        }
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
        List<Long> reviewItemIds = new ArrayList<>();
        if (items != null) {
            for (DdOrderItem item : items) {
                if (item.getId() != null) {
                    reviewItemIds.add(item.getId());
                }
            }
        }
        Map<Long, DdProductReview> reviewMap = loadReviewMap(reviewItemIds);
        List<OrderItemVo> itemVos = new ArrayList<>();
        int reviewedCount = 0;
        if (items != null) {
            for (DdOrderItem item : items) {
                OrderItemVo itemVo = toItemVo(item);
                DdProductReview review = item.getId() == null ? null : reviewMap.get(item.getId());
                boolean reviewed = review != null;
                itemVo.setReviewed(reviewed);
                if (reviewed) {
                    reviewedCount++;
                    itemVo.setReviewId(review.getId());
                    itemVo.setReviewStatus(review.getStatus());
                    itemVo.setReviewScore(review.getScore());
                }
                itemVos.add(itemVo);
            }
        }
        vo.setItems(itemVos);
        // 评价资格与评价状态（后端判定，前端不得仅根据订单状态推断）
        String reviewBlock = resolveReviewBlockReason(order, latestRefund);
        boolean reviewEligible = reviewBlock == null;
        int totalItems = itemVos.size();
        int unreviewedCount = totalItems - reviewedCount;
        vo.setReviewEligible(reviewEligible);
        vo.setReviewBlockReason(reviewBlock);
        vo.setReviewedItemCount(reviewedCount);
        vo.setUnreviewedItemCount(unreviewedCount);
        vo.setAllReviewed(totalItems > 0 && unreviewedCount == 0);
        vo.setCanReview(reviewEligible && unreviewedCount > 0);
        return vo;
    }

    /**
     * 批量加载订单明细对应的评价记录（避免 N+1）
     */
    private Map<Long, DdProductReview> loadReviewMap(List<Long> orderItemIds) {
        Map<Long, DdProductReview> map = new HashMap<>();
        if (orderItemIds == null || orderItemIds.isEmpty()) {
            return map;
        }
        List<DdProductReview> reviews = ddProductReviewMapper.selectByOrderItemIds(orderItemIds);
        if (reviews != null) {
            for (DdProductReview review : reviews) {
                if (review.getOrderItemId() != null) {
                    map.put(review.getOrderItemId(), review);
                }
            }
        }
        return map;
    }

    /**
     * 订单评价资格拦截原因；返回 null 表示可评价（仅已完成、已支付且无进行中退款申请）
     */
    private String resolveReviewBlockReason(DdOrder order, DdRefund latestRefund) {
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_PENDING_PAY)) {
            return "订单未支付，暂不可评价";
        }
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_CANCELED)) {
            return "订单已取消，不可评价";
        }
        if (Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_REFUNDED)
                || Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_REFUNDED)) {
            return "订单已退款，不可评价";
        }
        if (!Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_PAID)) {
            return "订单未支付，暂不可评价";
        }
        if (latestRefund != null && RefundConstants.isActive(latestRefund.getStatus())) {
            return "订单存在进行中的退款申请，暂不可评价";
        }
        if (!Objects.equals(order.getOrderStatus(), OrderConstants.ORDER_STATUS_COMPLETED)) {
            return "订单完成后可评价";
        }
        return null;
    }

    /**
     * 批量加载订单最新退款申请（列表展示售后状态，避免 N+1）
     */
    private Map<Long, DdRefund> loadLatestRefundMap(List<Long> orderIds) {
        Map<Long, DdRefund> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<DdRefund> refunds = ddRefundMapper.selectLatestByOrderIds(orderIds);
        if (refunds != null) {
            for (DdRefund refund : refunds) {
                if (refund.getOrderId() != null) {
                    map.put(refund.getOrderId(), refund);
                }
            }
        }
        return map;
    }

    private OrderBatchInfoRow loadOrderBatchInfo(Long orderId) {
        if (orderId == null) {
            return null;
        }
        List<OrderBatchInfoRow> rows = ddDeliveryBatchOrderMapper.selectOrderBatchInfos(Collections.singletonList(orderId));
        return rows == null || rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * 查询订单真实核销记录（dd_pickup_verify_log，uk_pickup_verify_order 唯一）
     */
    private DdPickupVerifyLog loadVerifyLog(Long orderId) {
        if (orderId == null) {
            return null;
        }
        return ddPickupVerifyLogMapper.selectOne(Wrappers.<DdPickupVerifyLog>lambdaQuery()
                .eq(DdPickupVerifyLog::getOrderId, orderId)
                .last("limit 1"));
    }

    private LocalDate nextPickupDate() {
        return LocalDate.now(OrderConstants.CHINA_ZONE).plusDays(1);
    }

    private String buildFullAddress(DdPickupPoint point) {
        if (point == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        appendPart(sb, point.getProvince());
        appendPart(sb, point.getCity());
        appendPart(sb, point.getDistrict());
        appendPart(sb, point.getAddress());
        return sb.toString();
    }

    private void appendPart(StringBuilder sb, String part) {
        if (part != null) {
            sb.append(part);
        }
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

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 下单明细（全部字段来自锁定后的最新商品/规格/库存数据）
     */
    private static class OrderLine {
        private Long cartItemId;
        private Long spuId;
        private Long skuId;
        private String spuName;
        private String skuName;
        private String specText;
        private String unitName;
        private String imageUrl;
        private Long unitPriceCent;
        private Integer quantity;
        private Long amountCent;
    }
}
