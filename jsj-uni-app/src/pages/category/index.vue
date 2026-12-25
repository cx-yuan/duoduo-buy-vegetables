<template>
  <view class="category-page">
    <!-- 顶部搜索与排序 -->
    <view class="top-bar">
      <view class="search-bar">
        <input
          class="search-input"
          v-model="keywordInput"
          placeholder="搜索商品名称 / 副标题"
          confirm-type="search"
          @confirm="handleSearch"
        />
        <view class="search-btn" @click="handleSearch">搜索</view>
      </view>
      <view class="sort-bar">
        <view class="sort-item" :class="{ active: sortType === 'default' }" @click="changeSort('default')">
          <text>默认排序</text>
        </view>
        <view class="sort-item" :class="{ active: sortType === 'priceAsc' }" @click="changeSort('priceAsc')">
          <text>价格</text>
          <text class="sort-arrow">↑</text>
        </view>
        <view class="sort-item" :class="{ active: sortType === 'priceDesc' }" @click="changeSort('priceDesc')">
          <text>价格</text>
          <text class="sort-arrow">↓</text>
        </view>
      </view>
    </view>

    <view class="body">
      <!-- 左侧分类导航 -->
      <scroll-view class="side-nav" scroll-y>
        <view class="side-item" :class="{ active: !keyword && !selectedRootId }" @click="selectAll">全部</view>
        <view
          class="side-item"
          v-for="category in categories"
          :key="category.id"
          :class="{ active: !keyword && selectedRootId === category.id }"
          @click="selectRoot(category)"
        >
          <text class="side-item-text">{{ category.categoryName }}</text>
        </view>
      </scroll-view>

      <!-- 右侧子分类与商品列表 -->
      <scroll-view
        class="main-panel"
        scroll-y
        refresher-enabled
        :refresher-triggered="refreshing"
        @refresherrefresh="onRefresh"
        @scrolltolower="loadMore"
      >
        <!-- 子分类横向标签（兼容多级分类结构） -->
        <view class="child-tabs" v-if="!keyword && activeChildren.length > 0">
          <view class="child-tab" :class="{ active: selectedChildId === null }" @click="selectChild(null)">全部</view>
          <view
            class="child-tab"
            v-for="child in activeChildren"
            :key="child.id"
            :class="{ active: selectedChildId === child.id }"
            @click="selectChild(child.id)"
          >{{ child.categoryName }}</view>
        </view>

        <view class="result-summary" v-if="keyword">
          <text class="result-summary-text">搜索“{{ keyword }}”</text>
        </view>

        <!-- 商品列表 -->
        <view class="product-list" v-if="list.length > 0">
          <view class="product-item" v-for="product in list" :key="product.id" @click="goProduct(product)">
            <view class="thumb-wrap">
              <image
                v-if="product.coverImage && !imageErrors[product.id]"
                class="thumb"
                :src="resolveResourceUrl(product.coverImage)"
                mode="aspectFill"
                @error="onImageError(product.id)"
              />
              <view v-else class="thumb placeholder">
                <text class="thumb-placeholder-text">暂无图片</text>
              </view>
              <text class="sold-out-badge" v-if="product.soldOut">已售罄</text>
            </view>
            <view class="item-info">
              <text class="item-name">{{ product.spuName }}</text>
              <text class="item-subtitle" v-if="product.subtitle">{{ product.subtitle }}</text>
              <view class="item-bottom">
                <text class="item-price">{{ formatPriceRange(product.priceMinCent, product.priceMaxCent) }}</text>
                <text class="item-unit" v-if="product.unitName">/{{ product.unitName }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 首次加载 -->
        <view class="state-tip" v-if="loading && list.length === 0">加载中...</view>

        <!-- 加载失败 -->
        <view class="state-tip error" v-else-if="loadError && list.length === 0">
          <text>加载失败，请稍后重试</text>
          <view class="retry-btn" @click="reload">重新加载</view>
        </view>

        <!-- 空数据 -->
        <view class="state-tip" v-else-if="!loading && list.length === 0">
          <text>{{ keyword ? '未找到相关商品，换个关键词试试' : '暂无相关商品' }}</text>
        </view>

        <!-- 加载更多 -->
        <view class="load-more" v-if="list.length > 0">
          <text v-if="loadingMore">加载中...</text>
          <text v-else-if="hasMore">上拉加载更多</text>
          <text v-else>没有更多了</text>
        </view>

        <view class="bottom-space"></view>
      </scroll-view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getMallCategoryTree, listMallProducts } from '@/api/mall'
import { resolveResourceUrl, formatPriceRange } from '@/utils/mall'

const PAGE_SIZE = 10

const categories = ref([])
const selectedRootId = ref(null)
const selectedChildId = ref(null)
const keyword = ref('')
const keywordInput = ref('')
const sortType = ref('default')

const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)
const refreshing = ref(false)
const imageErrors = reactive({})

let requestSeq = 0

const activeRoot = computed(() => categories.value.find(item => item.id === selectedRootId.value) || null)
const activeChildren = computed(() => (activeRoot.value && activeRoot.value.children) || [])

const onImageError = (id) => {
  imageErrors[id] = true
}

const loadCategories = async () => {
  try {
    const res = await getMallCategoryTree()
    categories.value = res || []
  } catch (e) {
    categories.value = []
  }
}

const applyCategoryId = (categoryId) => {
  if (!categoryId || categories.value.length === 0) return false
  const root = categories.value.find(item => item.id === categoryId)
  if (root) {
    selectedRootId.value = root.id
    selectedChildId.value = null
    return true
  }
  for (const item of categories.value) {
    const children = item.children || []
    if (children.some(child => child.id === categoryId)) {
      selectedRootId.value = item.id
      selectedChildId.value = categoryId
      return true
    }
  }
  return false
}

const buildParams = () => {
  const params = {
    pageNum: pageNum.value,
    pageSize: PAGE_SIZE,
    sortType: sortType.value
  }
  if (keyword.value) {
    params.keyword = keyword.value
  } else if (selectedChildId.value) {
    params.categoryId = selectedChildId.value
  } else if (selectedRootId.value) {
    params.categoryId = selectedRootId.value
  }
  return params
}

const loadProducts = async (reset) => {
  const seq = ++requestSeq
  if (reset) {
    loading.value = true
    loadError.value = false
    pageNum.value = 1
  } else {
    loadingMore.value = true
  }
  try {
    const res = await listMallProducts(buildParams())
    if (seq !== requestSeq) return
    const rows = (res && res.list) || []
    if (reset) {
      list.value = rows
    } else {
      list.value = list.value.concat(rows)
    }
    pageNum.value = res && res.pageNum ? res.pageNum : pageNum.value
    hasMore.value = !!(res && res.hasMore)
    total.value = res && res.total !== undefined ? res.total : list.value.length
  } catch (e) {
    if (seq !== requestSeq) return
    if (reset) {
      list.value = []
      loadError.value = true
    } else {
      // 加载更多失败时回退页码，便于重试
      pageNum.value = Math.max(1, pageNum.value - 1)
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadingMore.value = false
      refreshing.value = false
    }
  }
}

const reload = () => {
  loadProducts(true)
}

const loadMore = () => {
  if (loading.value || loadingMore.value || !hasMore.value) return
  pageNum.value += 1
  loadProducts(false)
}

const onRefresh = () => {
  if (loading.value || loadingMore.value) {
    refreshing.value = false
    return
  }
  refreshing.value = true
  loadProducts(true)
}

const changeSort = (type) => {
  if (sortType.value === type) return
  sortType.value = type
  loadProducts(true)
}

const handleSearch = () => {
  keyword.value = keywordInput.value.trim()
  selectedRootId.value = null
  selectedChildId.value = null
  loadProducts(true)
}

const selectAll = () => {
  keyword.value = ''
  keywordInput.value = ''
  selectedRootId.value = null
  selectedChildId.value = null
  loadProducts(true)
}

const selectRoot = (category) => {
  keyword.value = ''
  keywordInput.value = ''
  selectedRootId.value = category.id
  selectedChildId.value = null
  loadProducts(true)
}

const selectChild = (childId) => {
  selectedChildId.value = childId
  loadProducts(true)
}

const goProduct = (product) => {
  uni.navigateTo({ url: '/pages/product/detail?id=' + product.id })
}

onLoad(async (options) => {
  const opts = options || {}
  const categoryId = opts.categoryId ? String(opts.categoryId) : null
  let initKeyword = ''
  if (opts.keyword) {
    try {
      initKeyword = decodeURIComponent(opts.keyword)
    } catch (e) {
      initKeyword = opts.keyword
    }
  }
  keywordInput.value = initKeyword
  keyword.value = initKeyword.trim()
  await loadCategories()
  if (categoryId) {
    keyword.value = ''
    keywordInput.value = ''
    applyCategoryId(categoryId)
  }
  loadProducts(true)
})
</script>

<style scoped>
.category-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f7f5;
  box-sizing: border-box;
}

.top-bar {
  background-color: #ffffff;
  padding: 20rpx 24rpx 0;
  border-bottom: 1rpx solid #e6efe8;
  flex-shrink: 0;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 16rpx;
}

.search-input {
  flex: 1;
  height: 76rpx;
  background-color: #f5f7f5;
  border-radius: 12rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #1f2d24;
  border: 1rpx solid #e6efe8;
  box-sizing: border-box;
}

.search-btn {
  height: 76rpx;
  line-height: 76rpx;
  padding: 0 30rpx;
  background-color: #22a05a;
  color: #ffffff;
  font-size: 28rpx;
  border-radius: 12rpx;
}

.sort-bar {
  display: flex;
  align-items: center;
}

.sort-item {
  flex: 1;
  height: 72rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  color: #6b7a70;
}

.sort-item.active {
  color: #1f8a4c;
  font-weight: 600;
}

.sort-arrow {
  margin-left: 6rpx;
  font-size: 22rpx;
}

.body {
  flex: 1;
  min-height: 0;
  display: flex;
}

.side-nav {
  width: 180rpx;
  height: 100%;
  background-color: #ffffff;
  flex-shrink: 0;
}

.side-item {
  padding: 28rpx 12rpx;
  font-size: 26rpx;
  color: #5c6b62;
  text-align: center;
  line-height: 1.4;
  border-left: 6rpx solid transparent;
  box-sizing: border-box;
}

.side-item-text {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-item.active {
  color: #1f8a4c;
  font-weight: 600;
  background-color: #f5f7f5;
  border-left-color: #22a05a;
}

.main-panel {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0 16rpx;
  box-sizing: border-box;
}

.child-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  padding: 16rpx 4rpx 4rpx;
}

.child-tab {
  padding: 10rpx 24rpx;
  font-size: 24rpx;
  color: #5c6b62;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 28rpx;
}

.child-tab.active {
  color: #ffffff;
  background-color: #22a05a;
  border-color: #22a05a;
}

.result-summary {
  padding: 16rpx 4rpx 0;
}

.result-summary-text {
  font-size: 24rpx;
  color: #84938a;
}

.product-list {
  padding-top: 16rpx;
}

.product-item {
  display: flex;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 18rpx;
  margin-bottom: 16rpx;
}

.thumb-wrap {
  position: relative;
  width: 170rpx;
  height: 170rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.thumb {
  width: 170rpx;
  height: 170rpx;
  display: block;
}

.thumb.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.thumb-placeholder-text {
  font-size: 22rpx;
  color: #9aa8a0;
}

.sold-out-badge {
  position: absolute;
  left: 8rpx;
  top: 8rpx;
  font-size: 20rpx;
  color: #ffffff;
  background-color: rgba(31, 45, 36, 0.72);
  padding: 2rpx 12rpx;
  border-radius: 18rpx;
}

.item-info {
  flex: 1;
  min-width: 0;
  margin-left: 18rpx;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.item-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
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

.item-bottom {
  display: flex;
  align-items: baseline;
  margin-top: 10rpx;
}

.item-price {
  font-size: 30rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.item-unit {
  font-size: 22rpx;
  color: #84938a;
  margin-left: 4rpx;
}

.state-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 100rpx 24rpx;
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
}

.state-tip.error {
  color: #b05a52;
}

.retry-btn {
  margin-top: 20rpx;
  padding: 12rpx 40rpx;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 32rpx;
}

.load-more {
  text-align: center;
  font-size: 24rpx;
  color: #9aa8a0;
  padding: 20rpx 0;
}

.bottom-space {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
