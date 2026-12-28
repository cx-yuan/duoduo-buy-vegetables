<template>
  <view class="product-review-page">
    <!-- 评价汇总 -->
    <view class="summary-card">
      <view class="summary-main">
        <text class="summary-score">{{ detailAvgScoreText }}</text>
        <text class="summary-label">平均评分</text>
      </view>
      <view class="summary-sub">
        <text class="summary-count">共 {{ reviewCount }} 条评价</text>
        <text class="summary-tip">仅展示平台公开展示中的真实评价</text>
      </view>
    </view>

    <view class="state-box" v-if="loading && list.length === 0">
      <text class="state-text">加载中...</text>
    </view>
    <view class="state-box" v-else-if="loadError && list.length === 0">
      <text class="state-text">评价加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadPage(true)">重新加载</view>
    </view>
    <view class="empty-card" v-else-if="!loading && list.length === 0">
      <text class="empty-title">暂无公开评价</text>
      <text class="empty-desc">购买并完成订单后即可评价商品</text>
    </view>

    <template v-else>
      <view class="review-card" v-for="item in list" :key="item.id">
        <view class="review-top">
          <text class="review-user">{{ item.reviewerName || '匿名用户' }}</text>
          <text class="stars">{{ reviewStars(item.score) }}</text>
        </view>
        <text class="review-content">{{ item.content || '该用户未填写评价内容' }}</text>
        <text class="review-time">{{ formatTime(item.createTime) }}</text>
      </view>

      <view class="load-more">
        <text v-if="loadingMore">加载中...</text>
        <text v-else-if="hasMore">上拉加载更多</text>
        <text v-else>没有更多了</text>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { getProductReviews } from '@/api/review'
import { formatTime } from '@/utils/mall'
import { reviewStars } from '@/utils/review'

const PAGE_SIZE = 10
const spuId = ref('')
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)
const reviewCount = ref(0)
const avgScore = ref(null)

let requestSeq = 0

const detailAvgScoreText = computed(() => {
  if (avgScore.value === null || avgScore.value === undefined) return '—'
  return Number(avgScore.value).toFixed(1)
})

const loadPage = async (reset, fromRefresh = false) => {
  if (!spuId.value) {
    loading.value = false
    loadError.value = true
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
    const res = await getProductReviews(spuId.value, { pageNum: pageNum.value, pageSize: PAGE_SIZE })
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      const existed = new Set(list.value.map(item => item.id))
      list.value = list.value.concat(rows.filter(item => !existed.has(item.id)))
    }
    total.value = res && res.total !== undefined ? res.total : list.value.length
    pageNum.value = res && res.pageNum ? res.pageNum : pageNum.value
    hasMore.value = !!(res && res.hasMore)
    reviewCount.value = res && res.reviewCount !== undefined ? Number(res.reviewCount) : total.value
    avgScore.value = res && res.reviewAvgScore !== undefined && res.reviewAvgScore !== null
      ? Number(res.reviewAvgScore) : null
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

onLoad((options) => {
  spuId.value = options && options.spuId ? String(options.spuId) : ''
})

onShow(() => {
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
.product-review-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx 0;
  box-sizing: border-box;
}

.summary-card {
  display: flex;
  align-items: center;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.summary-main {
  width: 180rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  border-right: 1rpx solid #f0f4f1;
}

.summary-score {
  font-size: 56rpx;
  font-weight: 700;
  color: #f2a93b;
  line-height: 1.2;
}

.summary-label {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #84938a;
}

.summary-sub {
  flex: 1;
  padding-left: 24rpx;
  display: flex;
  flex-direction: column;
}

.summary-count {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
}

.summary-tip {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.5;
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

.empty-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 72rpx 32rpx;
  margin-top: 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 10rpx;
}

.empty-desc {
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.6;
  text-align: center;
}

.review-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 22rpx;
  margin-bottom: 20rpx;
}

.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.review-user {
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
}

.stars {
  font-size: 26rpx;
  color: #f2a93b;
  letter-spacing: 2rpx;
}

.review-content {
  display: block;
  margin-top: 12rpx;
  font-size: 26rpx;
  color: #2f3d34;
  line-height: 1.6;
  word-break: break-all;
}

.review-time {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #9aa8a0;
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
