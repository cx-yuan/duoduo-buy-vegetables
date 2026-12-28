<template>
  <view class="result-page">
    <view class="state-box" v-if="loading && !detail">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !detail">
      <text class="state-text">支付结果加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadDetail(true)">重新加载</view>
    </view>

    <template v-else-if="detail">
      <view class="result-card" :class="{ success: paid }">
        <view class="result-icon" :class="{ success: paid }">
          <text>{{ paid ? '✓' : '!' }}</text>
        </view>
        <text class="result-title">{{ paid ? '支付成功' : '订单尚未支付' }}</text>
        <text class="result-desc">{{ paid ? '模拟支付已完成，订单已进入待配送流程' : '订单当前状态：' + orderStatusText(detail.orderStatus) }}</text>
        <text class="result-amount">{{ formatPrice(paid ? detail.paidAmountCent : detail.totalAmountCent) }}</text>
      </view>

      <view class="card info-card">
        <view class="info-row">
          <text class="info-label">订单编号</text>
          <text class="info-value">{{ detail.orderNo }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">订单状态</text>
          <text class="info-value">{{ orderStatusText(detail.orderStatus) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">支付状态</text>
          <text class="info-value">{{ payStatusText(detail.payStatus) }}</text>
        </view>
        <view class="info-row" v-if="detail.payTime">
          <text class="info-label">支付时间</text>
          <text class="info-value">{{ formatTime(detail.payTime) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提点</text>
          <text class="info-value">{{ detail.pickupPointName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">预计提货日期</text>
          <text class="info-value">{{ detail.pickupDate || '—' }}</text>
        </view>
      </view>

      <view class="action-area">
        <view class="primary-btn" @click="goDetail">查看订单</view>
        <view class="secondary-btn" @click="goHome">返回商城</view>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getOrderDetail } from '@/api/order'
import { formatPrice, formatTime } from '@/utils/mall'
import { orderStatusText, payStatusText } from '@/utils/order'

const orderId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)

const paid = computed(() => !!detail.value && Number(detail.value.payStatus) === 1)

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
.result-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 40rpx 24rpx 0;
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

.result-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 56rpx 24rpx 40rpx;
  margin-bottom: 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.result-icon {
  width: 112rpx;
  height: 112rpx;
  border-radius: 50%;
  background-color: #fdf6ec;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 60rpx;
  font-weight: 700;
  color: #b88230;
  margin-bottom: 20rpx;
}

.result-icon.success {
  background-color: #e6f5ec;
  color: #1f8a4c;
}

.result-title {
  font-size: 38rpx;
  font-weight: 700;
  color: #1f2d24;
}

.result-desc {
  font-size: 26rpx;
  color: #6b7a70;
  margin-top: 10rpx;
  text-align: center;
  line-height: 1.5;
}

.result-amount {
  font-size: 60rpx;
  font-weight: 700;
  color: #e4562d;
  margin-top: 24rpx;
  line-height: 1.2;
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

.action-area {
  padding: 12rpx 0 24rpx;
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

.secondary-btn {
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
