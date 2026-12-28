<template>
  <view class="refund-detail-page">
    <view class="state-box" v-if="loading && !detail">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !detail">
      <text class="state-text">退款详情加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadDetail(true)">重新加载</view>
    </view>

    <template v-else-if="detail">
      <!-- 状态头部 -->
      <view class="status-card">
        <view class="status-head">
          <text class="status-title">{{ refundStatusText(detail.status) }}</text>
          <text class="status-amount">{{ formatPrice(detail.refundAmountCent) }}</text>
        </view>
        <text class="status-no">退款单号：{{ detail.refundNo }}</text>
        <text class="status-no">关联订单：{{ detail.orderNo || '—' }}</text>
        <view class="status-tip warn" v-if="detail.waitReason">
          <text class="status-tip-text">{{ detail.waitReason }}</text>
        </view>
        <view class="status-tip reject" v-else-if="detail.status === 2">
          <text class="status-tip-text">审核拒绝{{ detail.auditRemark ? '：' + detail.auditRemark : '' }}</text>
        </view>
      </view>

      <!-- 退款进度 -->
      <view class="card">
        <text class="card-title">退款进度</text>
        <view class="step-row">
          <view class="step-item done">
            <view class="step-dot"></view>
            <text class="step-title">提交申请</text>
            <text class="step-time">{{ formatTime(detail.createTime) }}</text>
          </view>
          <view class="step-line" :class="{ done: detail.auditTime }"></view>
          <view class="step-item" :class="{ done: !!detail.auditTime, rejected: detail.status === 2 }">
            <view class="step-dot"></view>
            <text class="step-title">{{ detail.status === 2 ? '审核拒绝' : (detail.auditTime ? '审核通过' : '待审核') }}</text>
            <text class="step-time">{{ detail.auditTime ? formatTime(detail.auditTime) : '—' }}</text>
          </view>
          <view class="step-line" :class="{ done: detail.status === 3 }"></view>
          <view class="step-item" :class="{ done: detail.status === 3 }">
            <view class="step-dot"></view>
            <text class="step-title">退款完成</text>
            <text class="step-time">{{ detail.refundTime ? formatTime(detail.refundTime) : '—' }}</text>
          </view>
        </view>
        <view class="info-row" v-if="detail.auditRemark">
          <text class="info-label">审核意见</text>
          <text class="info-value">{{ detail.auditRemark }}</text>
        </view>
      </view>

      <!-- 申请内容 -->
      <view class="card">
        <text class="card-title">退款申请信息</text>
        <view class="info-row">
          <text class="info-label">退款金额</text>
          <text class="info-value amount">{{ formatPrice(detail.refundAmountCent) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">订单实付</text>
          <text class="info-value">{{ formatPrice(detail.orderPaidAmountCent) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">退款原因</text>
          <text class="info-value">{{ detail.reason || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">退款说明</text>
          <text class="info-value">{{ detail.description || '无' }}</text>
        </view>
        <view class="info-row" v-if="detail.imageUrls && detail.imageUrls.length > 0">
          <text class="info-label">凭证图片</text>
          <view class="proof-list">
            <view class="proof-item" v-for="(item, index) in proofs" :key="item.path">
              <image
                v-if="item.tempPath"
                class="proof-thumb"
                :src="item.tempPath"
                mode="aspectFill"
                @click="previewProof(index)"
              />
              <view v-else class="proof-placeholder" @click="retryProof(index)">
                <text class="proof-placeholder-text">{{ item.loading ? '加载中' : '加载失败\n点击重试' }}</text>
              </view>
            </view>
          </view>
        </view>
      </view>

      <!-- 订单与商品 -->
      <view class="card">
        <view class="card-head">
          <text class="card-title">关联订单商品</text>
          <text class="item-count">共 {{ detail.totalQuantity || 0 }} 件</text>
        </view>
        <view class="goods-item" v-for="item in detail.items || []" :key="item.id || item.skuId">
          <view class="goods-cover-wrap">
            <image v-if="item.imageUrl" class="goods-cover" :src="resolveResourceUrl(item.imageUrl)" mode="aspectFill" />
            <view v-else class="goods-cover placeholder"><text class="placeholder-text">暂无图片</text></view>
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
        <view class="info-row" v-if="detail.pickupPointName">
          <text class="info-label">自提点</text>
          <text class="info-value">{{ detail.pickupPointName }}</text>
        </view>
        <view class="info-row" v-if="detail.pickupDate">
          <text class="info-label">预计提货日期</text>
          <text class="info-value">{{ detail.pickupDate }}</text>
        </view>
      </view>

      <!-- 操作 -->
      <view class="action-area" v-if="detail.status === 2 && detail.canReapply">
        <view class="primary-btn" @click="goReapply">重新申请售后</view>
      </view>
      <view class="action-area" v-else-if="detail.status === 3">
        <view class="plain-btn" @click="goOrders">查看我的订单</view>
      </view>
      <view class="tip-text">
        提交退款申请不会立即改变订单状态；审核通过后需平台执行退款，退款完成后订单状态变为已退款。
        审核拒绝后可重新申请，原申请记录保留。
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getRefundDetail, loadRefundProofTempPath } from '@/api/refund'
import { resolveResourceUrl, formatPrice, formatTime } from '@/utils/mall'
import { refundStatusText } from '@/utils/refund'

const refundId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const proofs = ref([])

let loadedOnce = false
let loadSeq = 0

function specLine(item) {
  if (!item) return ''
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  if (item.unitName) parts.push(item.unitName)
  return parts.join(' · ') || '默认'
}

const loadProofs = (paths) => {
  const list = (paths || []).map(path => ({ path, tempPath: '', loading: true }))
  proofs.value = list
  list.forEach((item, index) => {
    loadRefundProofTempPath(item.path).then(tempPath => {
      const target = proofs.value[index]
      if (target && target.path === item.path) {
        target.tempPath = tempPath
        target.loading = false
      }
    }).catch(() => {
      const target = proofs.value[index]
      if (target && target.path === item.path) {
        target.loading = false
      }
    })
  })
}

const retryProof = (index) => {
  const item = proofs.value[index]
  if (!item || item.loading) return
  item.loading = true
  loadRefundProofTempPath(item.path).then(tempPath => {
    item.tempPath = tempPath
    item.loading = false
  }).catch(() => {
    item.loading = false
  })
}

const previewProof = (index) => {
  const urls = proofs.value.map(item => item.tempPath).filter(path => !!path)
  if (urls.length === 0) return
  uni.previewImage({ current: proofs.value[index].tempPath, urls })
}

const loadDetail = async (showLoading) => {
  if (!refundId.value) {
    loading.value = false
    loadError.value = true
    return
  }
  const seq = ++loadSeq
  if (showLoading || !detail.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getRefundDetail(refundId.value)
    if (seq !== loadSeq) return
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
    } else {
      loadProofs(detail.value.imageUrls || [])
    }
    loadedOnce.value = true
  } catch (e) {
    if (seq !== loadSeq) return
    if (!detail.value) {
      loadError.value = true
    }
  } finally {
    if (seq === loadSeq) {
      loading.value = false
    }
  }
}

const goReapply = () => {
  if (!detail.value || !detail.value.orderId) return
  uni.navigateTo({ url: '/pages/refund/apply?orderId=' + detail.value.orderId })
}

const goOrders = () => {
  uni.reLaunch({ url: '/pages/order/list' })
}

onLoad((options) => {
  refundId.value = options && options.refundId ? String(options.refundId) : ''
})

onShow(() => {
  loadDetail(!loadedOnce)
})
</script>

<style scoped>
.refund-detail-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx calc(40rpx + env(safe-area-inset-bottom));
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
  align-items: baseline;
  justify-content: space-between;
}

.status-title {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2d24;
}

.status-amount {
  font-size: 34rpx;
  font-weight: 700;
  color: #e4562d;
}

.status-no {
  display: block;
  font-size: 24rpx;
  color: #6b7a70;
  margin-top: 10rpx;
}

.status-tip {
  margin-top: 14rpx;
  border-radius: 10rpx;
  padding: 12rpx 16rpx;
}

.status-tip.warn {
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
}

.status-tip.reject {
  background-color: #fdeeee;
  border: 1rpx solid #f5d0cc;
}

.status-tip-text {
  font-size: 24rpx;
  line-height: 1.5;
  color: #b88230;
}

.status-tip.reject .status-tip-text {
  color: #c0392b;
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

.step-row {
  display: flex;
  align-items: flex-start;
  padding: 8rpx 0 14rpx;
}

.step-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 0;
}

.step-dot {
  width: 22rpx;
  height: 22rpx;
  border-radius: 50%;
  background-color: #d8e2dc;
  margin-bottom: 10rpx;
}

.step-item.done .step-dot {
  background-color: #22a05a;
}

.step-item.rejected .step-dot {
  background-color: #c0392b;
}

.step-title {
  font-size: 24rpx;
  color: #5c6b62;
  font-weight: 600;
}

.step-item.done .step-title {
  color: #1f8a4c;
}

.step-item.rejected .step-title {
  color: #c0392b;
}

.step-time {
  margin-top: 4rpx;
  font-size: 20rpx;
  color: #9aa8a0;
  text-align: center;
  line-height: 1.4;
}

.step-line {
  flex: 0 0 36rpx;
  height: 4rpx;
  margin-top: 10rpx;
  background-color: #d8e2dc;
}

.step-line.done {
  background-color: #22a05a;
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

.info-value.amount {
  color: #e4562d;
  font-weight: 600;
}

.proof-list {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 12rpx;
}

.proof-item {
  width: 140rpx;
  height: 140rpx;
  border-radius: 10rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.proof-thumb {
  width: 140rpx;
  height: 140rpx;
  display: block;
}

.proof-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.proof-placeholder-text {
  font-size: 20rpx;
  color: #9aa8a0;
  text-align: center;
  line-height: 1.4;
}

.goods-item {
  display: flex;
  align-items: stretch;
  padding: 16rpx 0;
  border-top: 1rpx solid #f0f4f1;
}

.goods-item:first-of-type {
  border-top: none;
  padding-top: 0;
}

.goods-cover-wrap {
  width: 120rpx;
  height: 120rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 120rpx;
  height: 120rpx;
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
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
}

.goods-spec {
  font-size: 22rpx;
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
  font-size: 26rpx;
  font-weight: 700;
  color: #e4562d;
}

.action-area {
  padding: 6rpx 0 18rpx;
}

.primary-btn {
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 42rpx;
}

.plain-btn {
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  font-size: 28rpx;
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 42rpx;
}

.tip-text {
  padding: 6rpx 8rpx;
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.6;
}

.safe-bottom {
  height: calc(20rpx + env(safe-area-inset-bottom));
}
</style>
