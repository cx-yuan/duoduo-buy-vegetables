<template>
  <view class="review-order-page">
    <view class="state-box" v-if="loading && !info">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && !info">
      <text class="state-text">评价信息加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadInfo(true)">重新加载</view>
    </view>

    <template v-else-if="info">
      <!-- 订单评价进度 -->
      <view class="head-card">
        <view class="head-top">
          <text class="head-title">订单商品评价</text>
          <text class="head-progress">已评价 {{ info.reviewedItemCount || 0 }}/{{ info.totalItemCount || 0 }}</text>
        </view>
        <text class="head-no">订单编号：{{ info.orderNo || '—' }}</text>
        <view class="head-tip" v-if="!info.reviewEligible">
          <text class="head-tip-text">{{ info.blockReason || '当前订单暂不可评价' }}</text>
        </view>
        <view class="head-tip done" v-else-if="info.allReviewed">
          <text class="head-tip-text">该订单全部商品已评价，感谢你的评价</text>
        </view>
        <view class="head-tip" v-else>
          <text class="head-tip-text">每个商品仅可评价一次，请逐个商品完成评价</text>
        </view>
      </view>

      <!-- 商品列表 -->
      <view class="item-card" v-for="item in info.items || []" :key="item.orderItemId">
        <view class="goods-row">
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
          <text class="review-tag" :class="{ done: item.reviewed }">{{ item.reviewed ? '已评价' : '待评价' }}</text>
        </view>

        <!-- 已评价展示 -->
        <view class="reviewed-box" v-if="item.reviewed">
          <view class="star-line">
            <text class="stars">{{ reviewStars(item.reviewScore) }}</text>
            <text class="score-text">{{ item.reviewScore }} 分</text>
            <text class="hidden-tag" v-if="Number(item.reviewStatus) === 0">评价已隐藏，仅本人可见</text>
          </view>
          <text class="reviewed-content">{{ item.reviewContent || '仅评分，未填写评价内容' }}</text>
          <view class="reviewed-bottom">
            <text class="reviewed-time">{{ formatTime(item.reviewTime) }}</text>
            <text class="link-btn" @click="goReviewDetail(item)">查看评价</text>
          </view>
        </view>

        <!-- 待评价表单 -->
        <view class="review-form" v-else-if="item.canReview">
          <view class="form-row">
            <text class="form-label">评分</text>
            <view class="star-picker">
              <text
                v-for="n in 5"
                :key="n"
                class="star-item"
                :class="{ active: n <= formOf(item).score }"
                @click="setScore(item, n)"
              >★</text>
              <text class="star-tip">{{ formOf(item).score > 0 ? formOf(item).score + ' 分' : '请点击星星评分' }}</text>
            </view>
          </view>
          <textarea
            class="content-input"
            v-model="formOf(item).content"
            maxlength="1000"
            placeholder="说说你的使用体验吧（选填，最多1000字，可仅评分）"
            auto-height
            :disabled="submittingId === item.orderItemId"
          />
          <text class="content-count">{{ formOf(item).content.length }}/1000</text>
          <view
            class="submit-btn"
            :class="{ disabled: submittingId === item.orderItemId || submittingId !== '' }"
            @click="handleSubmit(item)"
          >{{ submittingId === item.orderItemId ? '提交中...' : '提交评价' }}</view>
        </view>

        <!-- 不可评价 -->
        <view class="block-box" v-else>
          <text class="block-text">{{ item.blockReason || info.blockReason || '当前商品暂不可评价' }}</text>
        </view>
      </view>

      <view class="bottom-tip">
        评价提交后默认公开展示；评价内容、评分提交后不可修改；被管理员隐藏的评价仅本人可见。
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getOrderReviewInfo, submitReview } from '@/api/review'
import { resolveResourceUrl, formatPrice, formatTime } from '@/utils/mall'
import { reviewStars } from '@/utils/review'

const orderId = ref('')
const info = ref(null)
const loading = ref(true)
const loadError = ref(false)
const submittingId = ref('')
const formMap = reactive({})

let loadedOnce = false
let loadSeq = 0

function formOf(item) {
  const key = String(item.orderItemId)
  if (!formMap[key]) {
    formMap[key] = { score: 0, content: '' }
  }
  return formMap[key]
}

function specLine(item) {
  if (!item) return ''
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  if (item.unitName) parts.push(item.unitName)
  return parts.join(' · ') || '默认'
}

const loadInfo = async (showLoading) => {
  if (!orderId.value) {
    loading.value = false
    loadError.value = true
    return
  }
  const seq = ++loadSeq
  if (showLoading || !info.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getOrderReviewInfo(orderId.value)
    if (seq !== loadSeq) return
    info.value = res || null
    if (!info.value) {
      loadError.value = true
    }
    loadedOnce.value = true
  } catch (e) {
    if (seq !== loadSeq) return
    if (!info.value) {
      loadError.value = true
    }
  } finally {
    if (seq === loadSeq) {
      loading.value = false
    }
  }
}

const setScore = (item, score) => {
  if (submittingId.value) return
  const form = formOf(item)
  form.score = score
}

const handleSubmit = async (item) => {
  if (submittingId.value) return
  const form = formOf(item)
  const score = Number(form.score)
  if (!score || score < 1 || score > 5) {
    uni.showToast({ title: '请点击星星选择1-5分评分', icon: 'none' })
    return
  }
  const content = (form.content || '').trim()
  if (content.length > 1000) {
    uni.showToast({ title: '评价内容不能超过1000字', icon: 'none' })
    return
  }
  submittingId.value = String(item.orderItemId)
  try {
    await submitReview({
      orderItemId: item.orderItemId,
      score,
      content: content || undefined
    })
    uni.showToast({ title: '评价成功', icon: 'none' })
    delete formMap[String(item.orderItemId)]
    await loadInfo(false)
  } catch (e) {
    uni.showToast({ title: (e && (e.msg || e.message)) || '评价提交失败，请稍后重试', icon: 'none' })
    // 业务失败（如已评价/订单状态变化）刷新最新评价状态
    if (e && (e.code === 422 || e.code === 400 || e.code === 500)) {
      loadInfo(false)
    }
  } finally {
    submittingId.value = ''
  }
}

const goReviewDetail = (item) => {
  if (!item || !item.reviewId) return
  uni.navigateTo({ url: '/pages/review/detail?reviewId=' + item.reviewId })
}

onLoad((options) => {
  orderId.value = options && options.orderId ? String(options.orderId) : ''
})

onShow(() => {
  loadInfo(!loadedOnce)
})
</script>

<style scoped>
.review-order-page {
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

.head-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.head-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.head-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2d24;
}

.head-progress {
  font-size: 24rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
}

.head-no {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #6b7a70;
}

.head-tip {
  margin-top: 14rpx;
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 10rpx;
  padding: 12rpx 16rpx;
}

.head-tip.done {
  background-color: #f7fcf9;
  border-color: #bfe3cd;
}

.head-tip-text {
  font-size: 24rpx;
  color: #b88230;
  line-height: 1.5;
}

.head-tip.done .head-tip-text {
  color: #1f8a4c;
}

.item-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 22rpx;
  margin-bottom: 20rpx;
}

.goods-row {
  display: flex;
  align-items: flex-start;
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
  padding: 0 14rpx;
  display: flex;
  flex-direction: column;
}

.goods-name {
  font-size: 26rpx;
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
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
}

.goods-bottom {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 10rpx;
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

.review-tag {
  flex-shrink: 0;
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
  color: #c58a2e;
  background-color: #fdf6ec;
}

.review-tag.done {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.reviewed-box {
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f4f1;
}

.star-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10rpx;
}

.stars {
  font-size: 30rpx;
  color: #f2a93b;
  letter-spacing: 4rpx;
}

.score-text {
  font-size: 24rpx;
  color: #5c6b62;
}

.hidden-tag {
  font-size: 20rpx;
  color: #84938a;
  background-color: #f1f4f2;
  padding: 2rpx 12rpx;
  border-radius: 16rpx;
}

.reviewed-content {
  display: block;
  margin-top: 10rpx;
  font-size: 26rpx;
  color: #2f3d34;
  line-height: 1.6;
  word-break: break-all;
}

.reviewed-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10rpx;
}

.reviewed-time {
  font-size: 22rpx;
  color: #9aa8a0;
}

.link-btn {
  font-size: 24rpx;
  color: #1f8a4c;
}

.review-form {
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f4f1;
}

.form-row {
  display: flex;
  align-items: center;
  margin-bottom: 14rpx;
}

.form-label {
  width: 90rpx;
  flex-shrink: 0;
  font-size: 26rpx;
  color: #5c6b62;
}

.star-picker {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8rpx;
}

.star-item {
  font-size: 52rpx;
  line-height: 1;
  color: #d8e2dc;
  padding: 4rpx;
}

.star-item.active {
  color: #f2a93b;
}

.star-tip {
  margin-left: 10rpx;
  font-size: 22rpx;
  color: #9aa8a0;
}

.content-input {
  width: 100%;
  min-height: 150rpx;
  padding: 16rpx 20rpx;
  font-size: 26rpx;
  color: #1f2d24;
  background-color: #f7f9f8;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  box-sizing: border-box;
  line-height: 1.6;
}

.content-count {
  display: block;
  margin-top: 6rpx;
  text-align: right;
  font-size: 20rpx;
  color: #9aa8a0;
}

.submit-btn {
  margin-top: 16rpx;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 38rpx;
}

.submit-btn.disabled {
  background-color: #a7d8bd;
}

.block-box {
  margin-top: 16rpx;
  padding-top: 14rpx;
  border-top: 1rpx solid #f0f4f1;
}

.block-text {
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.5;
}

.bottom-tip {
  padding: 6rpx 8rpx;
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.6;
}

.safe-bottom {
  height: calc(20rpx + env(safe-area-inset-bottom));
}
</style>
