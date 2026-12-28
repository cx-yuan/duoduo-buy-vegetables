<template>
  <view class="order-list-page">
    <!-- 未登录 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看我的订单</text>
      <text class="login-card-desc">查看订单状态、支付与取消订单</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <!-- 未确认订单请求恢复入口：保留原请求商品与金额，避免把当前购物车数据误认为原订单内容 -->
      <view class="pending-entry" v-if="pendingRequest">
        <view class="pending-entry-main">
          <text class="pending-entry-title">有一笔订单提交结果未确认</text>
          <text class="pending-entry-items">{{ pendingItemSummary }}</text>
          <text class="pending-entry-amount">原请求金额 {{ formatPrice(pendingDisplay.totalAmountCent) }} · 共 {{ pendingDisplay.totalQuantity || 0 }} 件</text>
        </view>
        <view class="pending-entry-btn" @click="goPendingOrder">继续提交</view>
      </view>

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
        <text class="state-text">订单加载失败，请稍后重试</text>
        <view class="state-btn" @click="loadPage(true)">重新加载</view>
      </view>

      <!-- 空状态 -->
      <view class="empty-card" v-else-if="!loading && list.length === 0">
        <text class="empty-title">{{ emptyText }}</text>
        <text class="empty-desc">去商城挑选新鲜好物，今日下单次日自提</text>
        <view class="primary-btn small" @click="goHome">去逛逛</view>
      </view>

      <template v-else>
        <view class="order-card" v-for="order in list" :key="order.orderId">
          <view class="order-head" @click="goDetail(order)">
            <text class="order-no">订单号：{{ order.orderNo }}</text>
            <text class="status-tag" :class="orderStatusClass(order.orderStatus)">{{ orderStatusText(order.orderStatus) }}</text>
          </view>

          <view class="order-goods" @click="goDetail(order)">
            <view class="goods-item" v-for="item in order.items" :key="item.id || item.skuId">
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
              </view>
              <view class="goods-right">
                <text class="goods-qty">×{{ item.quantity }}</text>
                <text class="goods-price">{{ formatPrice(item.unitPriceCent) }}</text>
              </view>
            </view>
          </view>

          <view class="order-summary" @click="goDetail(order)">
            <view class="summary-line">
              <text class="summary-label">自提点</text>
              <text class="summary-value">{{ order.pickupPointName || '—' }}</text>
            </view>
            <view class="summary-line">
              <text class="summary-label">预计提货日期</text>
              <text class="summary-value">{{ order.pickupDate || '—' }}</text>
            </view>
            <view class="summary-line">
              <text class="summary-label">下单时间</text>
              <text class="summary-value">{{ formatTime(order.createTime) }}</text>
            </view>
            <view class="amount-line">
              <text class="amount-qty">共 {{ order.totalQuantity || 0 }} 件</text>
              <text class="amount-label">订单金额</text>
              <text class="amount-value">{{ formatPrice(order.totalAmountCent) }}</text>
            </view>
          </view>

          <view class="order-actions">
            <template v-if="isPendingPayOrder(order)">
              <view
                class="action-btn plain"
                :class="{ disabled: cancelingId === order.orderId }"
                @click="handleCancel(order)"
              >{{ cancelingId === order.orderId ? '取消中...' : '取消订单' }}</view>
              <view class="action-btn plain" @click="goDetail(order)">查看详情</view>
              <view class="action-btn primary" @click="goPay(order)">去支付</view>
            </template>
            <template v-else-if="Number(order.orderStatus) === 3">
              <view class="action-btn plain" @click="goDetail(order)">查看详情</view>
              <view class="action-btn plain" v-if="hasRefundRecord(order)" @click="goRefundDetail(order)">查看退款进度</view>
              <view
                class="action-btn primary"
                v-if="canApplyRefund(order) && !isActiveRefund(order)"
                @click="goRefundApply(order)"
              >{{ Number(order.refundStatus) === 2 ? '重新申请售后' : '申请售后' }}</view>
              <view class="action-btn primary" v-if="!isActiveRefund(order)" @click="goDetail(order)">查看提货信息</view>
            </template>
            <template v-else>
              <view class="action-btn plain" @click="goDetail(order)">查看详情</view>
              <view class="action-btn plain" v-if="hasRefundRecord(order)" @click="goRefundDetail(order)">查看退款进度</view>
              <view
                class="action-btn primary"
                v-if="canApplyRefund(order) && !isActiveRefund(order)"
                @click="goRefundApply(order)"
              >{{ Number(order.refundStatus) === 2 ? '重新申请售后' : '申请售后' }}</view>
              <view
                class="action-btn primary"
                v-if="order.reviewEligible === true && order.canReview === true"
                @click="goReview(order)"
              >去评价</view>
              <view
                class="action-btn plain"
                v-else-if="order.reviewEligible === true && order.allReviewed === true"
                @click="goReview(order)"
              >查看评价</view>
            </template>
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
import { ref, computed, watch } from 'vue'
import { onLoad, onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getOrderList, cancelOrder } from '@/api/order'
import { resolveResourceUrl, formatPrice, formatTime } from '@/utils/mall'
import {
  orderStatusText,
  orderStatusClass,
  isPendingPayOrder,
  loadPendingOrderRequest,
  resolvePendingOrderDisplay,
  resolvePendingOrderUserId
} from '@/utils/order'
import { isActiveRefundStatus } from '@/utils/refund'

const PAGE_SIZE = 10
const tabs = [
  { label: '全部', value: null },
  { label: '待支付', value: 0 },
  { label: '待配送', value: 1 },
  { label: '配送中', value: 2 },
  { label: '待自提', value: 3 },
  { label: '已完成', value: 4 }
]

const userStore = useUserStore()
const activeStatus = ref(null)
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)
const cancelingId = ref('')
const pendingRequest = ref(null)

let requestSeq = 0

// 原请求展示内容（商品、金额），不读取当前购物车或当前订单列表数据
const pendingDisplay = computed(() => resolvePendingOrderDisplay(pendingRequest.value) || { items: [] })
const pendingItemSummary = computed(() => {
  const items = pendingDisplay.value.items || []
  if (items.length === 0) return '原请求商品明细已暂存，可进入确认页查看并安全重试'
  const names = items.slice(0, 2).map(item => (item.spuName || '商品') + ' ×' + (item.quantity || 0)).join('、')
  return items.length > 2 ? names + ' 等' + items.length + '种商品' : names
})

function refreshPendingRequest() {
  pendingRequest.value = userStore.isLoggedIn
    ? loadPendingOrderRequest(resolvePendingOrderUserId(userStore))
    : null
}

function goPendingOrder() {
  uni.navigateTo({ url: '/pages/order/confirm?from=pending' })
}

const emptyText = computed(() => {
  if (activeStatus.value === 0) return '暂无待支付订单'
  if (activeStatus.value === 1) return '暂无待配送订单'
  if (activeStatus.value === 2) return '暂无配送中订单'
  if (activeStatus.value === 3) return '暂无待自提订单'
  if (activeStatus.value === 4) return '暂无已完成订单'
  return '还没有订单'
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
    const res = await getOrderList(params)
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      const existed = new Set(list.value.map(item => item.orderId))
      list.value = list.value.concat(rows.filter(item => !existed.has(item.orderId)))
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

const handleCancel = (order) => {
  if (!order || cancelingId.value) return
  uni.showModal({
    title: '取消订单',
    content: '确定取消该订单吗？取消后将返还库存，且不会自动重新加入购物车。',
    success: async (res) => {
      if (!res.confirm || cancelingId.value) return
      cancelingId.value = order.orderId
      try {
        await cancelOrder(order.orderId, { reason: '用户主动取消' })
        uni.showToast({ title: '订单已取消', icon: 'none' })
        await loadPage(true)
      } catch (e) {
        // 业务提示已由 request.js 统一弹出
      } finally {
        cancelingId.value = ''
      }
    }
  })
}

const hasRefundRecord = (order) => {
  return !!order && order.refundId !== undefined && order.refundId !== null && order.refundId !== ''
}
const canApplyRefund = (order) => {
  return !!order && order.canApplyRefund === true
}
const isActiveRefund = (order) => {
  return !!order && isActiveRefundStatus(order.refundStatus)
}
const goReview = (order) => {
  if (!order || !order.orderId) return
  uni.navigateTo({ url: '/pages/review/order?orderId=' + order.orderId })
}
const goRefundApply = (order) => {
  if (!order || !order.orderId) return
  uni.navigateTo({ url: '/pages/refund/apply?orderId=' + order.orderId })
}
const goRefundDetail = (order) => {
  if (!order || !order.refundId) return
  uni.navigateTo({ url: '/pages/refund/detail?refundId=' + order.refundId })
}

const goPay = (order) => {
  uni.navigateTo({ url: '/pages/order/pay?orderId=' + order.orderId })
}

const goDetail = (order) => {
  uni.navigateTo({ url: '/pages/order/detail?orderId=' + order.orderId })
}

const goHome = () => {
  uni.reLaunch({ url: '/pages/index/index' })
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

onLoad((options) => {
  if (options && options.status !== undefined && options.status !== null && options.status !== '') {
    const status = Number(options.status)
    if (!Number.isNaN(status) && status >= 0 && status <= 6) {
      activeStatus.value = status
    }
  }
})

onShow(() => {
  refreshPendingRequest()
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

// 切换账号或退出登录时清除页面内旧账号数据与待确认请求展示，仅按当前账号重新加载
watch(() => userStore.token, () => {
  requestSeq++
  pendingRequest.value = null
  list.value = []
  total.value = 0
  hasMore.value = false
  loading.value = false
  loadingMore.value = false
  loadError.value = false
  cancelingId.value = ''
  if (userStore.isLoggedIn) {
    refreshPendingRequest()
    loadPage(true)
  }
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
.order-list-page {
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

.pending-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 14rpx;
  padding: 18rpx 20rpx;
  margin-bottom: 20rpx;
}

.pending-entry-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.pending-entry-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #8a5a16;
  line-height: 1.4;
}

.pending-entry-items {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #9a6a24;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pending-entry-amount {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: #9a6a24;
  line-height: 1.5;
}

.pending-entry-btn {
  flex-shrink: 0;
  padding: 12rpx 26rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 30rpx;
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

.order-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 22rpx;
  margin-bottom: 20rpx;
}

.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 14rpx;
  border-bottom: 1rpx solid #f0f4f1;
}

.order-no {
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

.status-tag.pending-pay {
  color: #c58a2e;
  background-color: #fdf6ec;
}

.status-tag.canceled,
.status-tag.refunded {
  color: #84938a;
  background-color: #f1f4f2;
}

.status-tag.completed {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.order-goods {
  padding: 6rpx 0;
}

.goods-item {
  display: flex;
  align-items: center;
  padding: 12rpx 0;
}

.goods-cover-wrap {
  width: 112rpx;
  height: 112rpx;
  flex-shrink: 0;
  border-radius: 10rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 112rpx;
  height: 112rpx;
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

.goods-right {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.goods-qty {
  font-size: 24rpx;
  color: #5c6b62;
}

.goods-price {
  font-size: 24rpx;
  color: #84938a;
  margin-top: 6rpx;
}

.order-summary {
  padding: 12rpx 0 4rpx;
  border-top: 1rpx solid #f0f4f1;
}

.summary-line {
  display: flex;
  align-items: flex-start;
  padding: 4rpx 0;
}

.summary-label {
  width: 170rpx;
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
}

.amount-line {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  margin-top: 10rpx;
}

.amount-qty {
  font-size: 22rpx;
  color: #84938a;
  margin-right: 14rpx;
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

.order-actions {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 14rpx;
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

.action-btn.primary {
  color: #ffffff;
  background-color: #22a05a;
  border-color: #22a05a;
  font-weight: 600;
}

.action-btn.disabled {
  color: #b8c5bc;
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
