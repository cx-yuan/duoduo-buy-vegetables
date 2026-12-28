<template>
  <view class="favorite-page">
    <!-- 未登录：提示登录，不发起需要鉴权的请求 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看我的收藏</text>
      <text class="login-card-desc">收藏喜欢的商品，方便下次快速找到</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <!-- 首次加载 -->
      <view class="state-box" v-if="loading && list.length === 0">
        <text class="state-text">加载中...</text>
      </view>

      <!-- 首次加载失败 -->
      <view class="state-box" v-else-if="loadError && list.length === 0">
        <text class="state-text">加载失败，请检查网络后重试</text>
        <view class="state-btn" @click="loadPage(true)">重新加载</view>
      </view>

      <!-- 空收藏状态 -->
      <view class="empty-card" v-else-if="!loading && list.length === 0">
        <text class="empty-title">还没有收藏商品</text>
        <text class="empty-desc">看到喜欢的商品点击收藏，方便下次快速找到</text>
        <view class="primary-btn small" @click="goHome">去逛逛</view>
      </view>

      <template v-else>
        <view class="favorite-list">
          <view class="favorite-card" v-for="item in list" :key="item.spuId">
            <view class="cover-wrap" @click="goProduct(item)">
              <image
                v-if="item.coverImage && !imageErrors[item.spuId]"
                class="cover-image"
                :src="resolveResourceUrl(item.coverImage)"
                mode="aspectFill"
                @error="onImageError(item.spuId)"
              />
              <view v-else class="cover-image placeholder">
                <text class="cover-placeholder-text">暂无图片</text>
              </view>
              <text class="status-badge invalid" v-if="!item.available">已失效</text>
              <text class="status-badge" v-else-if="item.soldOut">已售罄</text>
            </view>

            <view class="item-main" @click="goProduct(item)">
              <text class="item-name" :class="{ muted: !item.available }">{{ item.spuName || '商品已失效' }}</text>
              <text class="item-subtitle" v-if="item.subtitle">{{ item.subtitle }}</text>
              <view class="price-row">
                <text class="item-price" :class="{ muted: !item.available }">{{ priceText(item) }}</text>
                <text class="item-unit" v-if="item.available && item.unitName">/{{ item.unitName }}</text>
              </view>
              <text class="item-tip invalid" v-if="!item.available">商品已下架或已失效，暂不可购买</text>
              <text class="item-tip" v-else-if="item.soldOut">商品当前已售罄</text>
              <text class="item-time">收藏于 {{ formatTime(item.favoriteTime, 'date') || '—' }}</text>
            </view>

            <view class="item-actions">
              <view
                class="cancel-btn"
                :class="{ disabled: cancellingId === item.spuId }"
                @click.stop="handleCancel(item)"
              >{{ cancellingId === item.spuId ? '取消中...' : '取消收藏' }}</view>
            </view>
          </view>
        </view>

        <!-- 分页加载状态 -->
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
import { ref, reactive } from 'vue'
import { onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { listFavorites, cancelFavorite } from '@/api/favorite'
import { resolveResourceUrl, formatPriceRange, formatTime } from '@/utils/mall'

const PAGE_SIZE = 10

const userStore = useUserStore()
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)
const cancellingId = ref('')
const imageErrors = reactive({})

let requestSeq = 0

const priceText = (item) => {
  if (!item || item.priceMinCent === null || item.priceMinCent === undefined) return '¥--'
  return formatPriceRange(item.priceMinCent, item.priceMaxCent)
}

const onImageError = (spuId) => {
  imageErrors[spuId] = true
}

const loadPage = async (reset, fromRefresh = false) => {
  if (!userStore.isLoggedIn) {
    list.value = []
    hasMore.value = false
    loading.value = false
    loadingMore.value = false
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
    const res = await listFavorites({ pageNum: pageNum.value, pageSize: PAGE_SIZE })
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      // 按 spuId 去重追加，避免分页边界重复
      const existed = new Set(list.value.map(item => item.spuId))
      list.value = list.value.concat(rows.filter(item => !existed.has(item.spuId)))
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

const loadMore = () => {
  if (loading.value || loadingMore.value || !hasMore.value) return
  pageNum.value += 1
  loadPage(false)
}

/**
 * 取消收藏后按当前已加载页数从第 1 页重新加载并替换列表：
 * 避免直接删除本地项导致后续页码相对服务端偏移，造成分页遗漏或重复，
 * 同时保持当前已浏览到的列表范围与后端数据一致。
 */
const reloadLoadedPages = async () => {
  if (!userStore.isLoggedIn) return
  const targetPage = Math.max(1, pageNum.value)
  const seq = ++requestSeq
  loading.value = true
  loadError.value = false
  try {
    let merged = []
    let fetchedPage = 1
    let lastRes = null
    for (let p = 1; p <= targetPage; p++) {
      const res = await listFavorites({ pageNum: p, pageSize: PAGE_SIZE })
      if (seq !== requestSeq) return
      fetchedPage = p
      lastRes = res
      const rows = (res && res.list) || []
      merged = merged.concat(rows)
      if (!res || !res.hasMore) break
    }
    const existed = new Set()
    list.value = merged.filter(item => {
      if (!item || existed.has(item.spuId)) return false
      existed.add(item.spuId)
      return true
    })
    total.value = lastRes && lastRes.total !== undefined ? lastRes.total : list.value.length
    pageNum.value = fetchedPage
    hasMore.value = !!(lastRes && lastRes.hasMore)
  } catch (e) {
    if (seq !== requestSeq) return
    // 重新加载失败时清空分页状态并进入失败重试，避免保留与服务端不一致的偏移数据
    list.value = []
    total.value = 0
    pageNum.value = 1
    hasMore.value = false
    loadError.value = true
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadingMore.value = false
    }
  }
}

const handleCancel = (item) => {
  if (!item || cancellingId.value) return
  const spuId = item.spuId
  uni.showModal({
    title: '取消收藏',
    content: '确定取消收藏该商品吗？',
    success: async (res) => {
      if (!res.confirm) return
      if (cancellingId.value) return
      cancellingId.value = spuId
      try {
        await cancelFavorite(spuId)
        // 先本地移除并同步总数量，再从后端重新加载已浏览页，保证分页无遗漏/重复
        list.value = list.value.filter(row => row.spuId !== spuId)
        total.value = Math.max(0, Number(total.value || 0) - 1)
        await reloadLoadedPages()
        uni.showToast({ title: '已取消收藏', icon: 'none' })
      } catch (e) {
        // 业务提示已由 request.js 统一弹出
      } finally {
        cancellingId.value = ''
      }
    }
  })
}

const goProduct = (item) => {
  if (!item) return
  if (!item.available) {
    uni.showToast({ title: '商品已失效', icon: 'none' })
    return
  }
  if (!item.spuId) return
  uni.navigateTo({ url: '/pages/product/detail?id=' + item.spuId })
}

const goHome = () => {
  uni.reLaunch({ url: '/pages/index/index' })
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
    loadingMore.value = false
    loadError.value = false
    return
  }
  loadPage(true)
})

onReachBottom(() => {
  loadMore()
})

onPullDownRefresh(async () => {
  await loadPage(true, true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.favorite-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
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

.favorite-card {
  display: flex;
  align-items: stretch;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx;
  margin-bottom: 20rpx;
}

.cover-wrap {
  position: relative;
  width: 180rpx;
  height: 180rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.cover-image {
  width: 180rpx;
  height: 180rpx;
  display: block;
}

.cover-image.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-placeholder-text {
  font-size: 22rpx;
  color: #9aa8a0;
}

.status-badge {
  position: absolute;
  left: 8rpx;
  top: 8rpx;
  font-size: 20rpx;
  color: #ffffff;
  background-color: rgba(31, 45, 36, 0.72);
  padding: 4rpx 12rpx;
  border-radius: 16rpx;
}

.status-badge.invalid {
  background-color: #b05a52;
}

.item-main {
  flex: 1;
  min-width: 0;
  padding: 0 16rpx;
  display: flex;
  flex-direction: column;
}

.item-name {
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

.item-name.muted {
  color: #84938a;
}

.item-subtitle {
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.price-row {
  display: flex;
  align-items: baseline;
  margin-top: 10rpx;
}

.item-price {
  font-size: 32rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.item-price.muted {
  color: #9aa8a0;
}

.item-unit {
  font-size: 22rpx;
  color: #84938a;
  margin-left: 4rpx;
}

.item-tip {
  font-size: 22rpx;
  color: #b88230;
  line-height: 1.5;
  margin-top: 6rpx;
}

.item-tip.invalid {
  color: #c0392b;
}

.item-time {
  font-size: 20rpx;
  color: #9aa8a0;
  margin-top: 8rpx;
}

.item-actions {
  flex-shrink: 0;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  padding-left: 8rpx;
}

.cancel-btn {
  padding: 10rpx 20rpx;
  font-size: 24rpx;
  color: #5c6b62;
  background-color: #f5f7f5;
  border: 1rpx solid #e6efe8;
  border-radius: 28rpx;
  white-space: nowrap;
}

.cancel-btn.disabled {
  color: #b8c5bc;
}

.load-more {
  text-align: center;
  padding: 16rpx 0 8rpx;
  font-size: 24rpx;
  color: #9aa8a0;
}

.safe-bottom {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
