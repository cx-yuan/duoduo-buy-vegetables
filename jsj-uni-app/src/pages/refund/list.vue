<template>
  <view class="refund-list-page">
    <!-- 未登录 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看我的售后</text>
      <text class="login-card-desc">查看退款申请进度与历史记录</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <!-- 状态筛选 -->
      <scroll-view class="status-tabs" scroll-x :show-scrollbar="false">
        <view class="tabs-inner">
          <view
            class="status-tab"
            v-for="tab in tabs"
            :key="String(tab.value)"
            :class="{ active: activeStatus === tab.value }"
            @click="changeStatus(tab.value)"
          >{{ tab.label }}</view>
        </view>
      </scroll-view>

      <!-- 首次加载 -->
      <view class="state-box" v-if="loading && list.length === 0">
        <text class="state-text">加载中...</text>
      </view>

      <!-- 首次加载失败 -->
      <view class="state-box" v-else-if="loadError && list.length === 0">
        <text class="state-text">售后记录加载失败，请稍后重试</text>
        <view class="state-btn" @click="loadPage(true)">重新加载</view>
      </view>

      <!-- 空状态 -->
      <view class="empty-card" v-else-if="!loading && list.length === 0">
        <text class="empty-title">{{ emptyText }}</text>
        <text class="empty-desc">在订单详情或我的订单中可对符合条件的订单申请售后</text>
        <view class="primary-btn small" @click="goOrderList">查看我的订单</view>
      </view>

      <template v-else>
        <view class="refund-card" v-for="refund in list" :key="refund.refundId" @click="goDetail(refund)">
          <view class="refund-head">
            <text class="refund-no">退款单号：{{ refund.refundNo }}</text>
            <text class="status-tag" :class="refundStatusClass(refund.status)">{{ refundStatusText(refund.status) }}</text>
          </view>

          <view class="refund-goods" v-if="refund.items && refund.items.length > 0">
            <view class="goods-item" v-for="item in refund.items.slice(0, 2)" :key="item.id || item.skuId">
              <view class="goods-cover-wrap">
                <image v-if="item.imageUrl" class="goods-cover" :src="resolveResourceUrl(item.imageUrl)" mode="aspectFill" />
                <view v-else class="goods-cover placeholder"><text class="placeholder-text">暂无图片</text></view>
              </view>
              <view class="goods-info">
                <text class="goods-name">{{ item.spuName }}</text>
                <text class="goods-spec">{{ specLine(item) }}</text>
              </view>
              <text class="goods-qty">×{{ item.quantity }}</text>
            </view>
            <text class="more-goods" v-if="refund.items.length > 2">等共 {{ refund.totalQuantity || refund.items.length }} 件商品</text>
          </view>

          <view class="refund-summary">
            <view class="summary-line">
              <text class="summary-label">关联订单</text>
              <text class="summary-value">{{ refund.orderNo || '—' }}</text>
            </view>
            <view class="summary-line">
              <text class="summary-label">退款原因</text>
              <text class="summary-value">{{ refund.reason || '—' }}</text>
            </view>
            <view class="summary-line" v-if="refund.status === 2 && refund.auditRemark">
              <text class="summary-label">拒绝原因</text>
              <text class="summary-value reject-text">{{ refund.auditRemark }}</text>
            </view>
            <view class="summary-line" v-if="refund.waitReason">
              <text class="summary-label">进度提示</text>
              <text class="summary-value wait-text">{{ refund.waitReason }}</text>
            </view>
            <view class="summary-line">
              <text class="summary-label">申请时间</text>
              <text class="summary-value">{{ formatTime(refund.createTime) }}</text>
            </view>
            <view class="amount-line">
              <text class="amount-label">退款金额</text>
              <text class="amount-value">{{ formatPrice(refund.refundAmountCent) }}</text>
            </view>
          </view>

          <view class="refund-actions">
            <view class="action-btn plain">查看详情</view>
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
import { ref, computed } from 'vue'
import { onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getRefundList } from '@/api/refund'
import { resolveResourceUrl, formatPrice, formatTime } from '@/utils/mall'
import { REFUND_STATUS_TABS, refundStatusText, refundStatusClass } from '@/utils/refund'

const PAGE_SIZE = 10
const tabs = REFUND_STATUS_TABS

const userStore = useUserStore()
const activeStatus = ref(null)
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)

let requestSeq = 0

const emptyText = computed(() => {
  if (activeStatus.value === 0) return '暂无待审核的退款申请'
  if (activeStatus.value === 1) return '暂无待退款的申请'
  if (activeStatus.value === 2) return '暂无审核拒绝的申请'
  if (activeStatus.value === 3) return '暂无已退款记录'
  return '还没有售后记录'
})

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
    const params = { pageNum: pageNum.value, pageSize: PAGE_SIZE }
    if (activeStatus.value !== null) {
      params.status = activeStatus.value
    }
    const res = await getRefundList(params)
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      const existed = new Set(list.value.map(item => item.refundId))
      list.value = list.value.concat(rows.filter(item => !existed.has(item.refundId)))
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

const changeStatus = (value) => {
  if (activeStatus.value === value) return
  activeStatus.value = value
  loadPage(true)
}

const goDetail = (refund) => {
  if (!refund || !refund.refundId) return
  uni.navigateTo({ url: '/pages/refund/detail?refundId=' + refund.refundId })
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
.refund-list-page {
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

.status-tabs {
  white-space: nowrap;
  margin-bottom: 20rpx;
}

.tabs-inner {
  display: inline-flex;
  gap: 14rpx;
  padding: 2rpx 0;
}

.status-tab {
  padding: 12rpx 28rpx;
  font-size: 26rpx;
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 32rpx;
}

.status-tab.active {
  color: #ffffff;
  background-color: #22a05a;
  border-color: #22a05a;
  font-weight: 600;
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

.refund-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 22rpx;
  margin-bottom: 20rpx;
}

.refund-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 14rpx;
  border-bottom: 1rpx solid #f0f4f1;
}

.refund-no {
  font-size: 24rpx;
  color: #5c6b62;
}

.status-tag {
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.status-tag.pending {
  color: #c58a2e;
  background-color: #fdf6ec;
}

.status-tag.processing {
  color: #2b6cb0;
  background-color: #eaf2fb;
}

.status-tag.rejected {
  color: #c0392b;
  background-color: #fdeeee;
}

.status-tag.refunded {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.refund-goods {
  padding: 8rpx 0 4rpx;
}

.goods-item {
  display: flex;
  align-items: center;
  padding: 10rpx 0;
}

.goods-cover-wrap {
  width: 96rpx;
  height: 96rpx;
  flex-shrink: 0;
  border-radius: 10rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 96rpx;
  height: 96rpx;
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
  white-space: nowrap;
}

.goods-spec {
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-qty {
  flex-shrink: 0;
  font-size: 24rpx;
  color: #5c6b62;
}

.more-goods {
  display: block;
  font-size: 22rpx;
  color: #84938a;
  padding: 4rpx 0 0;
}

.refund-summary {
  padding: 12rpx 0 4rpx;
  border-top: 1rpx solid #f0f4f1;
}

.summary-line {
  display: flex;
  align-items: flex-start;
  padding: 4rpx 0;
}

.summary-label {
  width: 150rpx;
  flex-shrink: 0;
  font-size: 24rpx;
  color: #84938a;
}

.summary-value {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  color: #2f3d34;
  line-height: 1.5;
  text-align: right;
  word-break: break-all;
}

.summary-value.reject-text {
  color: #c0392b;
}

.summary-value.wait-text {
  color: #c58a2e;
}

.amount-line {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  margin-top: 10rpx;
}

.amount-label {
  font-size: 24rpx;
  color: #5c6b62;
  margin-right: 8rpx;
}

.amount-value {
  font-size: 32rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.refund-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 14rpx;
  padding-top: 14rpx;
  border-top: 1rpx solid #f0f4f1;
}

.action-btn {
  padding: 10rpx 28rpx;
  font-size: 24rpx;
  border-radius: 30rpx;
  border: 1rpx solid #e6efe8;
  background-color: #ffffff;
  color: #5c6b62;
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
