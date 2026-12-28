<template>
  <view class="my-review-page">
    <!-- 未登录 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看我的评价</text>
      <text class="login-card-desc">查看已提交的商品评价及展示状态</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <view class="state-box" v-if="loading && list.length === 0">
        <text class="state-text">加载中...</text>
      </view>

      <view class="state-box" v-else-if="loadError && list.length === 0">
        <text class="state-text">评价记录加载失败，请稍后重试</text>
        <view class="state-btn" @click="loadPage(true)">重新加载</view>
      </view>

      <view class="empty-card" v-else-if="!loading && list.length === 0">
        <text class="empty-title">还没有评价记录</text>
        <text class="empty-desc">订单完成后可在订单详情或我的订单中对商品进行评价</text>
        <view class="primary-btn small" @click="goOrderList">查看我的订单</view>
      </view>

      <template v-else>
        <view class="review-card" v-for="item in list" :key="item.reviewId" @click="goDetail(item)">
          <view class="review-head">
            <text class="review-no">评价时间：{{ formatTime(item.createTime) }}</text>
            <text class="status-tag" :class="reviewStatusClass(item.status)">{{ reviewStatusText(item.status) }}</text>
          </view>

          <view class="goods-row">
            <view class="goods-cover-wrap">
              <image v-if="item.imageUrl" class="goods-cover" :src="resolveResourceUrl(item.imageUrl)" mode="aspectFill" />
              <view v-else class="goods-cover placeholder"><text class="placeholder-text">暂无图片</text></view>
            </view>
            <view class="goods-info">
              <text class="goods-name">{{ item.spuName || '商品已失效' }}</text>
              <text class="goods-spec">{{ specLine(item) }}</text>
            </view>
          </view>

          <view class="score-line">
            <text class="stars">{{ reviewStars(item.score) }}</text>
            <text class="score-text">{{ item.score }} 分</text>
          </view>
          <text class="review-content">{{ item.content || '仅评分，未填写评价内容' }}</text>
          <view class="card-bottom">
            <text class="order-no">订单号：{{ item.orderNo || '—' }}</text>
            <text class="link-btn">查看详情 ›</text>
          </view>
        </view>

        <view class="load-more">
          <text v-if="loadingMore">加载中...</text>
          <text v-else-if="hasMore">上拉加载更多</text>
          <text v-else>没有更多了</text>
        </view>
      </template>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getMyReviews } from '@/api/review'
import { resolveResourceUrl, formatTime } from '@/utils/mall'
import { reviewStars, reviewStatusText, reviewStatusClass } from '@/utils/review'

const PAGE_SIZE = 10
const userStore = useUserStore()
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)

let requestSeq = 0

function specLine(item) {
  if (!item) return ''
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  if (item.unitName) parts.push(item.unitName)
  return parts.join(' · ') || '默认'
}

const loadPage = async (reset, fromRefresh = false) => {
  if (!userStore.isLoggedIn) {
    requestSeq++
    list.value = []
    hasMore.value = false
    loading.value = false
    loadingMore.value = false
    loadError.value = false
    return
  }
  const seq = ++requestSeq
  if (reset) {
    loading.value = true
    loadError.value = false
    pageNum.value = 1
  } else {
    loadingMore.value = true
  }
  try {
    const res = await getMyReviews({ pageNum: pageNum.value, pageSize: PAGE_SIZE })
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      const existed = new Set(list.value.map(item => item.reviewId))
      list.value = list.value.concat(rows.filter(item => !existed.has(item.reviewId)))
    }
    total.value = res && res.total !== undefined ? res.total : list.value.length
    pageNum.value = res && res.pageNum ? res.pageNum : pageNum.value
    hasMore.value = !!(res && res.hasMore)
  } catch (e) {
    if (seq !== requestSeq) return
    if (reset) {
      if (!fromRefresh) list.value = []
      loadError.value = true
    } else {
      pageNum.value = Math.max(1, pageNum.value - 1)
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadingMore.value = false
    }
  }
}

const goDetail = (item) => {
  if (!item || !item.reviewId) return
  uni.navigateTo({ url: '/pages/review/detail?reviewId=' + item.reviewId })
}

const goOrderList = () => {
  uni.navigateTo({ url: '/pages/order/list' })
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

onShow(() => {
  if (!userStore.isLoggedIn) {
    requestSeq++
    list.value = []
    hasMore.value = false
    loading.value = false
    loadError.value = false
    return
  }
  loadPage(true)
})

onReachBottom(() => {
  if (loading.value || loadingMore.value || !hasMore.value) return
  pageNum.value += 1
  loadPage(false)
})

onPullDownRefresh(async () => {
  await loadPage(true, true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.my-review-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx 0;
  box-sizing: border-box;
}

.login-card,
.empty-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 72rpx 32rpx;
  margin-top: 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.login-card-title,
.empty-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.login-card-desc,
.empty-desc {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
  text-align: center;
}

.primary-btn {
  margin-top: 32rpx;
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 64rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 40rpx;
}

.primary-btn.small {
  height: 72rpx;
  line-height: 72rpx;
  padding: 0 56rpx;
  font-size: 26rpx;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 140rpx 40rpx;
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

.review-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 22rpx;
  margin-bottom: 20rpx;
}

.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12rpx;
  border-bottom: 1rpx solid #f0f4f1;
}

.review-no {
  font-size: 22rpx;
  color: #84938a;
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

.goods-row {
  display: flex;
  align-items: center;
  padding: 16rpx 0 8rpx;
}

.goods-cover-wrap {
  width: 104rpx;
  height: 104rpx;
  flex-shrink: 0;
  border-radius: 10rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 104rpx;
  height: 104rpx;
  display: block;
}

.goods-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.placeholder-text {
  font-size: 18rpx;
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
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-spec {
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
}

.score-line {
  display: flex;
  align-items: center;
  gap: 10rpx;
  padding: 6rpx 0;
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

.review-content {
  display: block;
  font-size: 26rpx;
  color: #2f3d34;
  line-height: 1.6;
  word-break: break-all;
  margin-bottom: 12rpx;
}

.card-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12rpx;
  border-top: 1rpx solid #f0f4f1;
}

.order-no {
  font-size: 22rpx;
  color: #9aa8a0;
}

.link-btn {
  font-size: 24rpx;
  color: #1f8a4c;
}

.load-more {
  text-align: center;
  padding: 12rpx 0 8rpx;
  font-size: 24rpx;
  color: #9aa8a0;
}

.safe-bottom {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
