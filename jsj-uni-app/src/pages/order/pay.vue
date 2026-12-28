<template>
  <view class="pay-page">
    <view class="state-box" v-if="loading && !detail">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !detail">
      <text class="state-text">订单加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadDetail(true)">重新加载</view>
    </view>

    <template v-else-if="detail">
      <!-- 订单状态头部 -->
      <view class="status-card">
        <text class="status-title">{{ statusTitle }}</text>
        <text class="status-desc">{{ statusDesc }}</text>
      </view>

      <!-- 模拟支付标识 -->
      <view class="mock-card">
        <view class="mock-head">
          <text class="mock-tag">模拟支付</text>
          <text class="mock-title">本阶段仅支持模拟支付</text>
        </view>
        <text class="mock-desc">不会接入真实微信/支付宝支付，也不会产生真实扣款；点击确认后将按订单已保存金额完成模拟支付。</text>
      </view>

      <!-- 应付金额 -->
      <view class="amount-card">
        <text class="amount-label">应付金额</text>
        <text class="amount-value">{{ formatPrice(detail.totalAmountCent) }}</text>
        <text class="amount-sub">订单编号：{{ detail.orderNo }}</text>
      </view>

      <!-- 订单摘要 -->
      <view class="card info-card">
        <view class="info-row">
          <text class="info-label">自提点</text>
          <text class="info-value">{{ detail.pickupPointName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提地址</text>
          <text class="info-value">{{ detail.pickupPointAddress || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">预计提货日期</text>
          <text class="info-value">{{ detail.pickupDate || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">商品数量</text>
          <text class="info-value">{{ detail.totalQuantity || 0 }} 件</text>
        </view>
        <view class="info-row" v-if="detail.payStatus === 1 && detail.payTime">
          <text class="info-label">支付时间</text>
          <text class="info-value">{{ formatTime(detail.payTime) }}</text>
        </view>
      </view>

      <!-- 超期未支付提示 -->
      <view class="expired-tip" v-if="detail.payBlockReason">
        <text class="expired-text">{{ detail.payBlockReason }}</text>
      </view>

      <!-- 操作区 -->
      <view class="action-area">
        <view
          v-if="detail.canPay"
          class="primary-btn"
          :class="{ disabled: paying }"
          @click="handlePay"
        >{{ paying ? '模拟支付中...' : '确认模拟支付 ' + formatPrice(detail.totalAmountCent) }}</view>
        <view v-else-if="detail.payStatus === 1" class="primary-btn" @click="goDetail">查看订单</view>
        <view v-else-if="detail.orderStatus === 5" class="primary-btn secondary" @click="goDetail">查看订单</view>

        <view
          v-if="detail.canCancel"
          class="cancel-btn"
          :class="{ disabled: canceling }"
          @click="handleCancel"
        >{{ canceling ? '取消中...' : '取消订单' }}</view>
        <view class="home-link" @click="goHome">返回商城</view>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getOrderDetail, payOrder, cancelOrder } from '@/api/order'
import { formatPrice, formatTime } from '@/utils/mall'
import { orderStatusText, payStatusText } from '@/utils/order'

const orderId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const paying = ref(false)
const canceling = ref(false)

const statusTitle = computed(() => {
  if (!detail.value) return ''
  if (Number(detail.value.orderStatus) === 5) return '订单已取消'
  if (Number(detail.value.payStatus) === 1) return '订单已支付'
  return orderStatusText(detail.value.orderStatus)
})

const statusDesc = computed(() => {
  if (!detail.value) return ''
  if (Number(detail.value.orderStatus) === 5) return '订单已取消，库存已返还，不能继续支付'
  if (Number(detail.value.payStatus) === 1) return '支付状态：' + payStatusText(detail.value.payStatus) + '，请等待配送'
  return '支付状态：' + payStatusText(detail.value.payStatus) + '，请完成模拟支付'
})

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

const handlePay = () => {
  if (paying.value || !detail.value) return
  if (!detail.value.canPay) {
    uni.showToast({ title: detail.value.payBlockReason || '当前订单不可支付', icon: 'none' })
    return
  }
  uni.showModal({
    title: '模拟支付',
    content: '确认模拟支付 ' + formatPrice(detail.value.totalAmountCent) + ' 吗？本阶段为模拟支付，不会产生真实扣款。',
    success: async (res) => {
      if (!res.confirm || paying.value) return
      paying.value = true
      try {
        await payOrder(detail.value.orderId)
        uni.showToast({ title: '模拟支付成功', icon: 'none' })
        setTimeout(() => {
          uni.redirectTo({ url: '/pages/order/pay-result?orderId=' + detail.value.orderId })
        }, 300)
      } catch (e) {
        // 支付失败（状态变化/超过支付时间等）后刷新订单状态
        loadDetail(false)
      } finally {
        paying.value = false
      }
    }
  })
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

const goDetail = () => {
  uni.redirectTo({ url: '/pages/order/detail?orderId=' + orderId.value })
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
.pay-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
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
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
  text-align: center;
}

.status-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: #1f2d24;
}

.status-desc {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #6b7a70;
}

.mock-card {
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 20rpx;
}

.mock-head {
  display: flex;
  align-items: center;
  margin-bottom: 10rpx;
}

.mock-tag {
  font-size: 22rpx;
  color: #b88230;
  background-color: #f7e6c8;
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
  margin-right: 12rpx;
}

.mock-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #8a5a16;
}

.mock-desc {
  font-size: 22rpx;
  color: #9a6a24;
  line-height: 1.6;
}

.amount-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 36rpx 24rpx;
  margin-bottom: 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.amount-label {
  font-size: 26rpx;
  color: #6b7a70;
}

.amount-value {
  font-size: 60rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
  margin-top: 10rpx;
}

.amount-sub {
  font-size: 22rpx;
  color: #9aa8a0;
  margin-top: 12rpx;
}

.card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 20rpx;
}

.info-row {
  display: flex;
  align-items: flex-start;
  padding: 10rpx 0;
}

.info-label {
  width: 170rpx;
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
}

.expired-tip {
  background-color: #fdeeee;
  border: 1rpx solid #f5d0cc;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  margin-bottom: 20rpx;
}

.expired-text {
  font-size: 24rpx;
  color: #c0392b;
  line-height: 1.5;
}

.action-area {
  padding: 8rpx 0 24rpx;
}

.primary-btn {
  height: 86rpx;
  line-height: 86rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 43rpx;
  margin-bottom: 20rpx;
}

.primary-btn.secondary {
  background-color: #5c6b62;
}

.primary-btn.disabled {
  background-color: #b8cfc0;
}

.cancel-btn {
  height: 80rpx;
  line-height: 80rpx;
  text-align: center;
  font-size: 28rpx;
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 40rpx;
  margin-bottom: 20rpx;
}

.cancel-btn.disabled {
  color: #b8c5bc;
}

.home-link {
  text-align: center;
  font-size: 26rpx;
  color: #84938a;
  padding: 12rpx 0;
}

.safe-bottom {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
