<template>
  <view class="home-page">
    <view class="home-header">
      <view class="header-main">
        <text class="home-title">多多买菜</text>
        <text class="home-subtitle" v-if="userStore.isLoggedIn">你好，{{ userStore.nickname || '用户' }}</text>
        <text class="home-subtitle" v-else>新鲜好菜，社区自提</text>
      </view>
    </view>

    <!-- 未登录：保留正常登录入口 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看社区自提点与新鲜好物</text>
      <text class="login-card-desc">登录后可选择常用自提点、浏览商品分类与商品详情</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <!-- 1. 当前自提点及切换入口 -->
      <view class="pickup-entry" @click="goPickup">
        <view class="pickup-info">
          <text class="pickup-label">当前自提点</text>
          <text class="pickup-name" v-if="pickup">{{ pickup.pointName }}</text>
          <text class="pickup-name empty" v-else>未选择自提点</text>
          <text class="pickup-address" v-if="pickup">{{ pickup.fullAddress }}</text>
          <text class="pickup-warning" v-if="pickup && pickup.available === false">当前自提点已停用，请重新选择</text>
        </view>
        <text class="pickup-switch">{{ pickup ? '切换' : '选择' }}</text>
      </view>

      <!-- 我的订单、我的收藏与购物车入口 -->
      <view class="quick-entry-row">
        <view class="quick-entry" @click="goOrder">
          <view class="quick-entry-main">
            <text class="quick-entry-title">我的订单</text>
            <text class="quick-entry-desc">查看订单进度</text>
          </view>
          <text class="quick-entry-arrow">›</text>
        </view>
        <view class="quick-entry" @click="goFavorite">
          <view class="quick-entry-main">
            <text class="quick-entry-title">我的收藏</text>
            <text class="quick-entry-desc">收藏的好物</text>
          </view>
          <text class="quick-entry-arrow">›</text>
        </view>
        <view class="quick-entry" @click="goCart">
          <view class="quick-entry-main">
            <text class="quick-entry-title">购物车</text>
            <text class="quick-entry-desc">{{ cartCount > 0 ? '共 ' + cartCount + ' 件' : '还没有商品' }}</text>
          </view>
          <text class="quick-badge" v-if="cartCount > 0">{{ cartCount > 99 ? '99+' : cartCount }}</text>
          <text class="quick-entry-arrow" v-else>›</text>
        </view>
      </view>

      <!-- 我的评价入口 -->
      <view class="quick-entry service-entry" @click="goMyReviews">
        <view class="quick-entry-main">
          <text class="quick-entry-title">我的评价</text>
          <text class="quick-entry-desc">查看已提交的商品评价</text>
        </view>
        <text class="quick-entry-arrow">›</text>
      </view>

      <!-- 我的售后入口 -->
      <view class="quick-entry service-entry" @click="goRefund">
        <view class="quick-entry-main">
          <text class="quick-entry-title">我的售后</text>
          <text class="quick-entry-desc">退款申请与退款进度</text>
        </view>
        <text class="quick-entry-arrow">›</text>
      </view>

      <!-- 2. 商品搜索框 -->
      <view class="search-bar">
        <input
          class="search-input"
          v-model="keyword"
          placeholder="搜索商品名称，如：苹果、牛奶"
          confirm-type="search"
          @confirm="goSearch"
        />
        <view class="search-btn" @click="goSearch">搜索</view>
      </view>

      <!-- 首次加载 -->
      <view class="state-card" v-if="loading && !loaded">
        <text class="state-text">加载中...</text>
      </view>

      <!-- 加载失败 -->
      <view class="state-card error" v-else-if="loadError && !loaded">
        <text class="state-text">首页加载失败，请检查网络后重试</text>
        <view class="state-btn" @click="loadAll(true)">重新加载</view>
      </view>

      <template v-else>
        <!-- 3. 商城轮播图 -->
        <view class="banner-wrap" v-if="banners.length > 0">
          <swiper
            class="banner-swiper"
            circular
            autoplay
            :interval="4000"
            :duration="400"
            indicator-dots
            indicator-color="rgba(255,255,255,0.5)"
            indicator-active-color="#ffffff"
          >
            <swiper-item v-for="(banner, index) in banners" :key="banner.id" @click="handleBannerClick(banner)">
              <image
                v-if="!bannerErrors[index]"
                class="banner-image"
                :src="resolveResourceUrl(banner.imageUrl)"
                mode="aspectFill"
                @error="onBannerError(index)"
              />
              <view v-else class="banner-placeholder">
                <text class="banner-placeholder-text">{{ banner.title || '活动推荐' }}</text>
              </view>
            </swiper-item>
          </swiper>
        </view>

        <!-- 4. 商城公告 -->
        <view class="notice-card" v-if="notices.length > 0">
          <view class="notice-head">
            <view class="notice-head-left">
              <text class="notice-tag">公告</text>
              <text class="notice-head-title">商城公告</text>
            </view>
            <text class="notice-more" @click="goNoticeList">全部 ›</text>
          </view>
          <view
            class="notice-item"
            v-for="item in notices"
            :key="item.noticeId"
            @click="goNoticeDetail(item)"
          >
            <text class="notice-dot"></text>
            <text class="notice-item-title">{{ item.noticeTitle }}</text>
            <text class="notice-item-date">{{ formatTime(item.createTime, 'date') }}</text>
          </view>
        </view>

        <!-- 5. 商品分类快捷入口 -->
        <view class="category-card" v-if="categories.length > 0">
          <view class="section-head">
            <text class="section-title">商品分类</text>
            <text class="section-more" @click="goCategoryAll">全部 ›</text>
          </view>
          <view class="category-grid">
            <view
              class="category-item"
              v-for="category in categories"
              :key="category.id"
              @click="goCategory(category)"
            >
              <image
                v-if="category.iconUrl && !categoryIconErrors[category.id]"
                class="category-icon"
                :src="resolveResourceUrl(category.iconUrl)"
                mode="aspectFill"
                @error="onCategoryIconError(category.id)"
              />
              <view v-else class="category-icon placeholder">
                <text class="category-icon-text">{{ (category.categoryName || '分').slice(0, 1) }}</text>
              </view>
              <text class="category-name">{{ category.categoryName }}</text>
            </view>
          </view>
        </view>

        <!-- 6. 推荐商品列表（双列卡片） -->
        <view class="recommend-section">
          <view class="section-head">
            <text class="section-title">推荐商品</text>
            <text class="section-sub">精选好物</text>
          </view>
          <view class="recommend-grid" v-if="recommendProducts.length > 0">
            <view
              class="product-card"
              v-for="product in recommendProducts"
              :key="product.id"
              @click="goProduct(product)"
            >
              <view class="product-cover-wrap">
                <image
                  v-if="product.coverImage && !productImageErrors[product.id]"
                  class="product-cover"
                  :src="resolveResourceUrl(product.coverImage)"
                  mode="aspectFill"
                  @error="onProductImageError(product.id)"
                />
                <view v-else class="product-cover placeholder">
                  <text class="cover-placeholder-text">暂无图片</text>
                </view>
                <text class="sold-out-badge" v-if="product.soldOut">已售罄</text>
              </view>
              <view class="product-info">
                <text class="product-name">{{ product.spuName }}</text>
                <text class="product-subtitle" v-if="product.subtitle">{{ product.subtitle }}</text>
                <view class="product-price-row">
                  <text class="product-price">{{ formatPriceRange(product.priceMinCent, product.priceMaxCent) }}</text>
                  <text class="product-unit" v-if="product.unitName">/{{ product.unitName }}</text>
                </view>
              </view>
            </view>
          </view>
          <view class="empty-card" v-else>
            <text class="state-text">暂无推荐商品</text>
          </view>
        </view>

        <!-- 保留已有功能入口：团长入驻 -->
        <view class="leader-entry" @click="goLeaderApply">
          <view class="leader-entry-info">
            <text class="leader-entry-title">申请成为团长</text>
            <text class="leader-entry-desc">开设社区自提点，平台审核通过后即可使用团长后台</text>
          </view>
          <text class="leader-entry-arrow">›</text>
        </view>

        <button class="logout-btn" @click="handleLogout">退出登录</button>
      </template>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getCurrentPickupPoint } from '@/api/pickup'
import { getMallHome } from '@/api/mall'
import { getCartCount } from '@/api/cart'
import { resolveResourceUrl, formatPriceRange, formatTime } from '@/utils/mall'

const userStore = useUserStore()
const pickup = ref(null)
const cartCount = ref(0)
const keyword = ref('')
const loading = ref(false)
const loaded = ref(false)
const loadError = ref(false)
const home = ref({ banners: [], notices: [], categories: [], recommendProducts: [] })
const bannerErrors = reactive({})
const categoryIconErrors = reactive({})
const productImageErrors = reactive({})

const banners = computed(() => home.value.banners || [])
const notices = computed(() => home.value.notices || [])
const categories = computed(() => home.value.categories || [])
const recommendProducts = computed(() => home.value.recommendProducts || [])

const loadPickup = async () => {
  if (!userStore.isLoggedIn) {
    pickup.value = null
    return
  }
  try {
    const res = await getCurrentPickupPoint()
    pickup.value = res || null
  } catch (e) {
    pickup.value = null
  }
}

const loadCartCount = async () => {
  if (!userStore.isLoggedIn) {
    cartCount.value = 0
    return
  }
  try {
    const res = await getCartCount()
    cartCount.value = res && res.totalQuantity ? Number(res.totalQuantity) : 0
  } catch (e) {
    // 购物车数量获取失败不阻塞首页展示
  }
}

const loadAll = async (showLoading = false) => {
  if (!userStore.isLoggedIn) {
    home.value = { banners: [], notices: [], categories: [], recommendProducts: [] }
    pickup.value = null
    cartCount.value = 0
    loaded.value = false
    return
  }
  if (showLoading) loading.value = true
  loadError.value = false
  try {
    const [homeRes] = await Promise.all([getMallHome(), loadPickup(), loadCartCount()])
    home.value = homeRes || { banners: [], notices: [], categories: [], recommendProducts: [] }
    loaded.value = true
  } catch (e) {
    // 请求异常（含 401）已由 request.js 统一提示
    loadError.value = true
  } finally {
    loading.value = false
  }
}

const goSearch = () => {
  const kw = keyword.value.trim()
  if (kw) {
    uni.navigateTo({ url: '/pages/category/index?keyword=' + encodeURIComponent(kw) })
  } else {
    uni.navigateTo({ url: '/pages/category/index' })
  }
}

const handleBannerClick = (banner) => {
  if (!banner || !banner.targetId) return
  if (banner.jumpType === 1) {
    uni.navigateTo({ url: '/pages/product/detail?id=' + banner.targetId })
  } else if (banner.jumpType === 2) {
    uni.navigateTo({ url: '/pages/category/index?categoryId=' + banner.targetId })
  }
}

const goNoticeList = () => {
  uni.navigateTo({ url: '/pages/notice/index' })
}

const goNoticeDetail = (notice) => {
  uni.navigateTo({ url: '/pages/notice/detail?id=' + notice.noticeId })
}

const goCategoryAll = () => {
  uni.navigateTo({ url: '/pages/category/index' })
}

const goCategory = (category) => {
  uni.navigateTo({ url: '/pages/category/index?categoryId=' + category.id })
}

const goProduct = (product) => {
  uni.navigateTo({ url: '/pages/product/detail?id=' + product.id })
}

const goPickup = () => {
  uni.navigateTo({ url: '/pages/pickup/index' })
}

const goFavorite = () => {
  uni.navigateTo({ url: '/pages/favorite/index' })
}

const goOrder = () => {
  uni.navigateTo({ url: '/pages/order/list' })
}

const goRefund = () => {
  uni.navigateTo({ url: '/pages/refund/list' })
}

const goMyReviews = () => {
  uni.navigateTo({ url: '/pages/review/my' })
}

const goCart = () => {
  uni.navigateTo({ url: '/pages/cart/index' })
}

const goLeaderApply = () => {
  uni.navigateTo({ url: '/pages/leader-apply/index' })
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

const handleLogout = () => {
  uni.showModal({
    title: '提示',
    content: '确定退出登录？',
    success: (res) => {
      if (res.confirm) userStore.logout()
    }
  })
}

const onBannerError = (index) => {
  bannerErrors[index] = true
}
const onCategoryIconError = (id) => {
  categoryIconErrors[id] = true
}
const onProductImageError = (id) => {
  productImageErrors[id] = true
}

onShow(() => {
  loadAll(true)
})

onPullDownRefresh(async () => {
  await loadAll(false)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.home-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.header-main {
  display: flex;
  flex-direction: column;
}

.home-title {
  font-size: 44rpx;
  font-weight: 700;
  color: #1f2d24;
  line-height: 1.2;
}

.home-subtitle {
  font-size: 24rpx;
  color: #6b7a70;
  margin-top: 6rpx;
}

.login-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 40rpx 28rpx;
  margin-top: 40rpx;
  text-align: center;
}

.login-card-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.login-card-desc {
  display: block;
  font-size: 26rpx;
  color: #6b7a70;
  line-height: 1.6;
}

.primary-btn {
  margin-top: 28rpx;
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 42rpx;
}

.pickup-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.pickup-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.pickup-label {
  font-size: 24rpx;
  color: #6b7a70;
  margin-bottom: 6rpx;
}

.pickup-name {
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pickup-name.empty {
  color: #9aa8a0;
  font-weight: 400;
}

.pickup-address {
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.5;
  margin-top: 4rpx;
}

.pickup-warning {
  font-size: 24rpx;
  color: #c0392b;
  margin-top: 6rpx;
}

.pickup-switch {
  flex-shrink: 0;
  margin-left: 20rpx;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  padding: 12rpx 28rpx;
  border-radius: 32rpx;
}

.quick-entry-row {
  display: flex;
  gap: 14rpx;
  margin-bottom: 20rpx;
}

.service-entry {
  margin-bottom: 20rpx;
}

.quick-entry {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 16rpx;
}

.quick-entry-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.quick-entry-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 6rpx;
  white-space: nowrap;
}

.quick-entry-desc {
  font-size: 20rpx;
  color: #84938a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-entry-arrow {
  flex-shrink: 0;
  margin-left: 4rpx;
  font-size: 30rpx;
  color: #b8c5bc;
  line-height: 1;
}

.quick-badge {
  flex-shrink: 0;
  margin-left: 6rpx;
  min-width: 32rpx;
  height: 32rpx;
  line-height: 32rpx;
  padding: 0 8rpx;
  text-align: center;
  font-size: 18rpx;
  color: #ffffff;
  background-color: #e4562d;
  border-radius: 16rpx;
  box-sizing: border-box;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 24rpx;
}

.search-input {
  flex: 1;
  height: 80rpx;
  background-color: #ffffff;
  border-radius: 12rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #1f2d24;
  border: 1rpx solid #e6efe8;
  box-sizing: border-box;
}

.search-btn {
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 32rpx;
  background-color: #22a05a;
  color: #ffffff;
  font-size: 28rpx;
  border-radius: 12rpx;
}

.state-card {
  background-color: #ffffff;
  border-radius: 16rpx;
  border: 1rpx solid #e6efe8;
  padding: 80rpx 24rpx;
  margin-bottom: 24rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.state-text {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
}

.state-btn {
  margin-top: 24rpx;
  padding: 14rpx 44rpx;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 36rpx;
}

.banner-wrap {
  margin-bottom: 24rpx;
}

.banner-swiper {
  width: 100%;
  height: 300rpx;
  border-radius: 16rpx;
  overflow: hidden;
  background-color: #e6efe8;
}

.banner-image {
  width: 100%;
  height: 300rpx;
  display: block;
}

.banner-placeholder {
  width: 100%;
  height: 300rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #e6efe8;
}

.banner-placeholder-text {
  font-size: 30rpx;
  color: #5c6b62;
  font-weight: 600;
}

.notice-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 24rpx;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.notice-head-left {
  display: flex;
  align-items: center;
}

.notice-tag {
  font-size: 22rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  padding: 2rpx 12rpx;
  border-radius: 8rpx;
  margin-right: 10rpx;
}

.notice-head-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
}

.notice-more {
  font-size: 24rpx;
  color: #84938a;
}

.notice-item {
  display: flex;
  align-items: center;
  padding: 12rpx 0;
}

.notice-dot {
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background-color: #22a05a;
  margin-right: 12rpx;
  flex-shrink: 0;
}

.notice-item-title {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #2f3d34;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-item-date {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 22rpx;
  color: #9aa8a0;
}

.category-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx 24rpx 8rpx;
  margin-bottom: 24rpx;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
}

.section-more {
  font-size: 24rpx;
  color: #84938a;
}

.section-sub {
  font-size: 24rpx;
  color: #9aa8a0;
}

.category-grid {
  display: flex;
  flex-wrap: wrap;
}

.category-item {
  width: 25%;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 20rpx;
}

.category-icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 50%;
  background-color: #f1f6f2;
  margin-bottom: 10rpx;
}

.category-icon.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.category-icon-text {
  font-size: 30rpx;
  font-weight: 600;
  color: #22a05a;
}

.category-name {
  font-size: 24rpx;
  color: #2f3d34;
  max-width: 150rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: center;
}

.recommend-section {
  margin-bottom: 24rpx;
}

.recommend-grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.product-card {
  width: calc(50% - 10rpx);
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  overflow: hidden;
  margin-bottom: 20rpx;
}

.product-cover-wrap {
  position: relative;
  width: 100%;
  height: 240rpx;
  background-color: #f1f6f2;
}

.product-cover {
  width: 100%;
  height: 240rpx;
  display: block;
}

.product-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-placeholder-text {
  font-size: 24rpx;
  color: #9aa8a0;
}

.sold-out-badge {
  position: absolute;
  left: 12rpx;
  top: 12rpx;
  font-size: 22rpx;
  color: #ffffff;
  background-color: rgba(31, 45, 36, 0.72);
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
}

.product-info {
  padding: 16rpx 18rpx 18rpx;
}

.product-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
  height: 78rpx;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-subtitle {
  display: block;
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price-row {
  display: flex;
  align-items: baseline;
  margin-top: 12rpx;
}

.product-price {
  font-size: 32rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.product-unit {
  font-size: 22rpx;
  color: #84938a;
  margin-left: 4rpx;
}

.empty-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 60rpx 0;
  text-align: center;
}

.leader-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
}

.leader-entry-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.leader-entry-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 6rpx;
}

.leader-entry-desc {
  font-size: 24rpx;
  color: #6b7a70;
  line-height: 1.5;
}

.leader-entry-arrow {
  flex-shrink: 0;
  margin-left: 20rpx;
  font-size: 40rpx;
  color: #b8c5bc;
  line-height: 1;
}

.logout-btn {
  height: 80rpx;
  line-height: 80rpx;
  font-size: 28rpx;
  color: #666666;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 40rpx;
}

.logout-btn::after {
  border: none;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
