<template>
  <view class="review-detail-page">
    <view class="state-box" v-if="loading && !detail">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !detail">
      <text class="state-text">评价详情加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadDetail(true)">重新加载</view>
    </view>

    <template v-else-if="detail">
      <view class="card status-card">
        <view class="status-head">
          <text class="status-title">{{ reviewStatusText(detail.status) }}</text>
          <text class="status-tag" :class="reviewStatusClass(detail.status)">{{ reviewStatusText(detail.status) }}</text>
        </view>
        <view class="star-line">
          <text class="stars">{{ reviewStars(detail.score) }}</text>
          <text class="score-text">{{ detail.score }} 分</text>
        </view>
        <text class="content-text">{{ detail.content || '仅评分，未填写评价内容' }}</text>
        <view class="info-row">
          <text class="info-label">评价时间</text>
          <text class="info-value">{{ formatTime(detail.createTime) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">关联订单</text>
          <text class="info-value">{{ detail.orderNo || '—' }}</text>
        </view>
        <text class="hidden-tip" v-if="Number(detail.status) === 0">该评价已被平台隐藏，仅本人可见，不会在商品详情及公开评价中展示</text>
      </view>

      <view class="card">
        <text class="card-title">评价商品</text>
        <view class="goods-row">
          <view class="goods-cover-wrap">
            <image v-if="detail.imageUrl" class="goods-cover" :src="resolveResourceUrl(detail.imageUrl)" mode="aspectFill" />
            <view v-else class="goods-cover placeholder"><text class="placeholder-text">暂无图片</text></view>
          </view>
          <view class="goods-info">
            <text class="goods-name">{{ detail.spuName || '商品已失效' }}</text>
            <text class="goods-spec">{{ specLine(detail) }}</text>
            <text class="goods-qty">购买数量 ×{{ detail.quantity || 0 }}</text>
          </view>
        </view>
      </view>

      <view class="action-area">
        <view class="plain-btn" @click="goMyList">返回我的评价</view>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getMyReviewDetail } from '@/api/review'
import { resolveResourceUrl, formatTime } from '@/utils/mall'
import { reviewStars, reviewStatusText, reviewStatusClass } from '@/utils/review'

const reviewId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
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

const loadDetail = async (showLoading) => {
  if (!reviewId.value) {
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
    const res = await getMyReviewDetail(reviewId.value)
    if (seq !== loadSeq) return
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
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

const goMyList = () => {
  uni.redirectTo({ url: '/pages/review/my' })
}

onLoad((options) => {
  reviewId.value = options && options.reviewId ? String(options.reviewId) : ''
})

onShow(() => {
  loadDetail(!loadedOnce)
})
</script>

<style scoped>
.review-detail-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx 40rpx;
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

.card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
  margin-bottom: 16rpx;
}

.status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.status-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2d24;
}

.status-tag {
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.status-tag.hidden {
  color: #6b7a70;
  background-color: #f1f4f2;
}

.star-line {
  display: flex;
  align-items: center;
  gap: 10rpx;
  margin-bottom: 10rpx;
}

.stars {
  font-size: 32rpx;
  color: #f2a93b;
  letter-spacing: 4rpx;
}

.score-text {
  font-size: 24rpx;
  color: #5c6b62;
}

.content-text {
  display: block;
  font-size: 28rpx;
  color: #1f2d24;
  line-height: 1.7;
  word-break: break-all;
  margin-bottom: 14rpx;
}

.info-row {
  display: flex;
  align-items: flex-start;
  padding: 6rpx 0;
}

.info-label {
  width: 160rpx;
  flex-shrink: 0;
  font-size: 24rpx;
  color: #84938a;
}

.info-value {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  color: #2f3d34;
  text-align: right;
  word-break: break-all;
}

.hidden-tip {
  display: block;
  margin-top: 12rpx;
  padding: 12rpx 16rpx;
  font-size: 22rpx;
  color: #6b7a70;
  background-color: #f1f4f2;
  border-radius: 10rpx;
  line-height: 1.5;
}

.goods-row {
  display: flex;
  align-items: center;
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

.goods-qty {
  font-size: 22rpx;
  color: #5c6b62;
  margin-top: 8rpx;
}

.action-area {
  padding: 6rpx 0 18rpx;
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

.safe-bottom {
  height: calc(20rpx + env(safe-area-inset-bottom));
}
</style>
