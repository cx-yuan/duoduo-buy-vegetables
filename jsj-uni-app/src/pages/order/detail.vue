<template>
  <view class="detail-page">
    <view class="state-box" v-if="loading && !detail">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !detail">
      <text class="state-text">订单详情加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadDetail(true)">重新加载</view>
    </view>

    <template v-else-if="detail">
      <!-- 状态头部 -->
      <view class="status-card">
        <view class="status-head">
          <text class="status-title">{{ orderStatusText(detail.orderStatus) }}</text>
          <text class="status-pay">{{ payStatusText(detail.payStatus) }}</text>
        </view>
        <text class="status-no">订单编号：{{ detail.orderNo }}</text>
        <view class="status-tip" v-if="detail.payBlockReason">
          <text class="status-tip-text">{{ detail.payBlockReason }}</text>
        </view>
        <view class="status-tip canceled" v-else-if="detail.orderStatus === 5">
          <text class="status-tip-text">订单已取消{{ detail.cancelReason ? '：' + detail.cancelReason : '' }}</text>
        </view>
      </view>

      <!-- 自提点快照 -->
      <view class="card">
        <text class="card-title">自提点信息</text>
        <view class="info-row">
          <text class="info-label">自提点名称</text>
          <text class="info-value strong">{{ detail.pickupPointName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提地址</text>
          <text class="info-value">{{ detail.pickupPointAddress || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">联系人</text>
          <text class="info-value">{{ detail.pickupContactName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">联系电话</text>
          <text class="info-value">{{ detail.pickupContactPhone || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">预计提货日期</text>
          <text class="info-value strong">{{ detail.pickupDate || '—' }}</text>
        </view>
        <view class="info-row" v-if="canShowPickupCode(detail) && detail.pickupCode">
          <text class="info-label">提货码</text>
          <text class="info-value pickup-code">{{ detail.pickupCode }}</text>
        </view>
      </view>

      <!-- 商品快照 -->
      <view class="card">
        <view class="card-head">
          <text class="card-title">商品信息</text>
          <text class="item-count">共 {{ detail.totalQuantity || 0 }} 件</text>
        </view>
        <view class="goods-item" v-for="item in detail.items" :key="item.id || item.skuId">
          <view class="goods-cover-wrap">
            <image
              v-if="item.imageUrl"
              class="goods-cover"
              :src="resolveResourceUrl(item.imageUrl)"
              mode="aspectFill"
            />
            <view v-else class="goods-cover placeholder">
              <text class="placeholder-text">暂无图片</text>
            </view>
          </view>
          <view class="goods-info">
            <text class="goods-name">{{ item.spuName }}</text>
            <text class="goods-spec">{{ specLine(item) }}</text>
            <view class="goods-bottom">
              <text class="goods-price">{{ formatPrice(item.unitPriceCent) }} × {{ item.quantity }}</text>
              <text class="goods-amount">{{ formatPrice(item.amountCent) }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 金额信息 -->
      <view class="card">
        <text class="card-title">金额信息</text>
        <view class="info-row">
          <text class="info-label">商品总数量</text>
          <text class="info-value">{{ detail.totalQuantity || 0 }} 件</text>
        </view>
        <view class="info-row">
          <text class="info-label">订单金额</text>
          <text class="info-value">{{ formatPrice(detail.totalAmountCent) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">实际支付</text>
          <text class="info-value amount">{{ formatPrice(detail.paidAmountCent) }}</text>
        </view>
        <view class="info-row" v-if="Number(detail.refundAmountCent) > 0">
          <text class="info-label">已退款金额</text>
          <text class="info-value">{{ formatPrice(detail.refundAmountCent) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">订单备注</text>
          <text class="info-value">{{ detail.remark || '无' }}</text>
        </view>
      </view>

      <!-- 业务时间 -->
      <view class="card">
        <text class="card-title">订单时间</text>
        <view class="info-row">
          <text class="info-label">下单时间</text>
          <text class="info-value">{{ formatTime(detail.createTime) || '—' }}</text>
        </view>
        <view class="info-row" v-if="detail.payTime">
          <text class="info-label">支付时间</text>
          <text class="info-value">{{ formatTime(detail.payTime) }}</text>
        </view>
        <view class="info-row" v-if="detail.deliveryTime">
          <text class="info-label">发货时间</text>
          <text class="info-value">{{ formatTime(detail.deliveryTime) }}</text>
        </view>
        <view class="info-row" v-if="detail.receiveTime">
          <text class="info-label">自提点收货时间</text>
          <text class="info-value">{{ formatTime(detail.receiveTime) }}</text>
        </view>
        <view class="info-row" v-if="detail.finishTime">
          <text class="info-label">完成时间</text>
          <text class="info-value">{{ formatTime(detail.finishTime) }}</text>
        </view>
        <view class="info-row" v-if="detail.cancelTime">
          <text class="info-label">取消时间</text>
          <text class="info-value">{{ formatTime(detail.cancelTime) }}</text>
        </view>
        <view class="info-row" v-if="detail.cancelReason">
          <text class="info-label">取消原因</text>
          <text class="info-value">{{ detail.cancelReason }}</text>
        </view>
      </view>

      <!-- 底部操作栏 -->
      <view class="action-bar" v-if="detail.canPay || detail.canCancel">
        <view
          v-if="detail.canCancel"
          class="action-btn plain"
          :class="{ disabled: canceling }"
          @click="handleCancel"
        >{{ canceling ? '取消中...' : '取消订单' }}</view>
        <view
          v-if="detail.canPay"
          class="action-btn primary"
          @click="goPay"
        >去支付 {{ formatPrice(detail.totalAmountCent) }}</view>
      </view>
      <view class="home-area" v-else>
        <view class="home-btn" @click="goHome">返回商城</view>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getOrderDetail, cancelOrder } from '@/api/order'
import { resolveResourceUrl, formatPrice, formatTime } from '@/utils/mall'
import { orderStatusText, payStatusText, canShowPickupCode } from '@/utils/order'

const orderId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const canceling = ref(false)

function specLine(item) {
  if (!item) return ''
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  if (item.unitName) parts.push(item.unitName)
  return parts.join(' · ') || '默认'
}

const loadDetail = async (showLoading) => {
  if (!orderId.value) {
    loading.value = false
    loadError.value = true
    return
  }
  if (showLoading || !detail.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getOrderDetail(orderId.value)
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
    }
  } catch (e) {
    if (!detail.value) {
      loadError.value = true
    }
  } finally {
    loading.value = false
  }
}

const handleCancel = () => {
  if (canceling.value || !detail.value) return
  uni.showModal({
    title: '取消订单',
    content: '确定取消该订单吗？取消后将返还库存，且不会自动重新加入购物车。',
    success: async (res) => {
      if (!res.confirm || canceling.value) return
      canceling.value = true
      try {
        const result = await cancelOrder(detail.value.orderId, { reason: '用户主动取消' })
        detail.value = result || detail.value
        uni.showToast({ title: '订单已取消', icon: 'none' })
      } catch (e) {
        loadDetail(false)
      } finally {
        canceling.value = false
      }
    }
  })
}

const goPay = () => {
  uni.navigateTo({ url: '/pages/order/pay?orderId=' + orderId.value })
}

const goHome = () => {
  uni.reLaunch({ url: '/pages/index/index' })
}

onLoad((options) => {
  orderId.value = options && options.orderId ? String(options.orderId) : ''
})

onShow(() => {
  loadDetail(!detail.value)
})
</script>

<style scoped>
.detail-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx calc(150rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 160rpx 40rpx;
}

.state-text {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
  text-align: center;
}

.state-btn {
  margin-top: 28rpx;
  padding: 14rpx 48rpx;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 36rpx;
}

.status-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.status-title {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2d24;
}

.status-pay {
  font-size: 22rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
}

.status-no {
  display: block;
  font-size: 24rpx;
  color: #6b7a70;
  margin-top: 12rpx;
}

.status-tip {
  margin-top: 14rpx;
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 10rpx;
  padding: 12rpx 16rpx;
}

.status-tip.canceled {
  background-color: #f1f4f2;
  border-color: #e2e9e4;
}

.status-tip-text {
  font-size: 24rpx;
  color: #b88230;
  line-height: 1.5;
}

.status-tip.canceled .status-tip-text {
  color: #5c6b62;
}

.card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14rpx;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
  margin-bottom: 14rpx;
}

.card-head .card-title {
  margin-bottom: 0;
}

.item-count {
  font-size: 24rpx;
  color: #84938a;
}

.info-row {
  display: flex;
  align-items: flex-start;
  padding: 9rpx 0;
}

.info-label {
  width: 190rpx;
  flex-shrink: 0;
  font-size: 26rpx;
  color: #84938a;
}

.info-value {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #1f2d24;
  line-height: 1.5;
  text-align: right;
  word-break: break-all;
}

.info-value.strong {
  font-weight: 600;
}

.info-value.amount {
  color: #e4562d;
  font-weight: 600;
}

.info-value.pickup-code {
  font-size: 34rpx;
  font-weight: 700;
  letter-spacing: 4rpx;
  color: #22a05a;
}

.goods-item {
  display: flex;
  align-items: stretch;
  padding: 16rpx 0;
  border-top: 1rpx solid #f0f4f1;
}

.goods-item:first-child {
  border-top: none;
  padding-top: 0;
}

.goods-cover-wrap {
  width: 140rpx;
  height: 140rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 140rpx;
  height: 140rpx;
  display: block;
}

.goods-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.placeholder-text {
  font-size: 20rpx;
  color: #9aa8a0;
}

.goods-info {
  flex: 1;
  min-width: 0;
  padding-left: 16rpx;
  display: flex;
  flex-direction: column;
}

.goods-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.goods-spec {
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
}

.goods-bottom {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10rpx;
}

.goods-price {
  font-size: 24rpx;
  color: #5c6b62;
}

.goods-amount {
  font-size: 28rpx;
  font-weight: 700;
  color: #e4562d;
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #ffffff;
  border-top: 1rpx solid #e6efe8;
  padding: 14rpx 24rpx calc(14rpx + env(safe-area-inset-bottom));
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16rpx;
  box-sizing: border-box;
}

.action-btn {
  height: 76rpx;
  line-height: 76rpx;
  padding: 0 44rpx;
  text-align: center;
  font-size: 28rpx;
  border-radius: 38rpx;
}

.action-btn.plain {
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
}

.action-btn.primary {
  color: #ffffff;
  background-color: #22a05a;
  font-weight: 600;
}

.action-btn.disabled {
  color: #b8c5bc;
}

.home-area {
  padding: 8rpx 0 24rpx;
}

.home-btn {
  height: 80rpx;
  line-height: 80rpx;
  text-align: center;
  font-size: 28rpx;
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 40rpx;
}

.safe-bottom {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
