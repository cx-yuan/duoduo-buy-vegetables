<template>
  <view class="detail-page">
    <!-- 加载中 -->
    <view class="state-box" v-if="loading">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 下架/不存在/加载失败 -->
    <view class="state-box" v-else-if="loadError || !detail">
      <text class="state-title">商品暂不可用</text>
      <text class="state-text">{{ errorText || '商品已下架或不存在' }}</text>
      <view class="state-btn" @click="goBack">返回</view>
    </view>

    <template v-else>
      <!-- 商品图片轮播 -->
      <view class="gallery">
        <swiper
          v-if="imageList.length > 0"
          class="gallery-swiper"
          circular
          :current="currentImageIndex"
          @change="onSwiperChange"
        >
          <swiper-item v-for="(url, index) in imageList" :key="url + index">
            <image
              v-if="!imageErrors[url]"
              class="gallery-image"
              :src="url"
              mode="aspectFill"
              @error="onImageError(url)"
            />
            <view v-else class="gallery-placeholder">
              <text class="placeholder-text">图片加载失败</text>
            </view>
          </swiper-item>
        </swiper>
        <view v-else class="gallery-placeholder">
          <text class="placeholder-text">暂无商品图片</text>
        </view>
        <view class="gallery-count" v-if="imageList.length > 1">{{ currentImageIndex + 1 }}/{{ imageList.length }}</view>
      </view>

      <!-- 价格与基础信息 -->
      <view class="card info-card">
        <view class="price-row">
          <text class="price">{{ priceText }}</text>
          <text class="price-unit" v-if="matchedSku && matchedSku.unitName">/{{ matchedSku.unitName }}</text>
          <text class="market-price" v-if="marketPriceText">{{ marketPriceText }}</text>
          <text class="sold-out-tag" v-if="showSoldOutTag">已售罄</text>
        </view>
        <text class="product-name">{{ detail.spuName }}</text>
        <text class="product-subtitle" v-if="detail.subtitle">{{ detail.subtitle }}</text>
        <view class="tag-row" v-if="detail.originPlace || detail.brandName || storageText">
          <text class="info-tag" v-if="detail.originPlace">产地：{{ detail.originPlace }}</text>
          <text class="info-tag" v-if="detail.brandName">品牌：{{ detail.brandName }}</text>
          <text class="info-tag" v-if="storageText">储存：{{ storageText }}</text>
        </view>
      </view>

      <!-- SKU 规格选择 -->
      <view class="card spec-card">
        <view class="spec-group" v-for="spec in specs" :key="spec.id">
          <text class="spec-name">{{ spec.specName }}</text>
          <view class="spec-values">
            <view
              class="spec-chip"
              v-for="value in spec.values"
              :key="value.id"
              :class="chipClass(spec, value)"
              @click="selectValue(spec.id, value.id)"
            >
              <text class="chip-text">{{ value.valueName }}</text>
              <text class="chip-sub" v-if="valueState(spec, value) === 'disabled'">已停用</text>
              <text class="chip-sub" v-else-if="valueState(spec, value) === 'none'">不可选</text>
            </view>
          </view>
        </view>
        <view class="sku-status" :class="skuStateClass">
          <text>{{ skuStatusText }}</text>
        </view>
        <view class="sku-meta" v-if="matchedSku && matchedSku.status === 1">
          <text class="sku-meta-text">{{ matchedSku.skuName }}</text>
          <text class="sku-meta-text" v-if="matchedSku.netWeightG">净重 {{ matchedSku.netWeightG }}g</text>
        </view>
      </view>

      <!-- 数量选择 -->
      <view class="card quantity-card">
        <view class="quantity-row">
          <text class="quantity-label">购买数量</text>
          <view class="stepper">
            <view class="step-btn" :class="{ disabled: !canBuy || quantity <= 1 }" @click="changeQty(-1)">-</view>
            <text class="step-value">{{ quantity }}</text>
            <view class="step-btn" :class="{ disabled: !canBuy || quantity >= maxQuantity }" @click="changeQty(1)">+</view>
          </view>
        </view>
        <text class="stock-text">库存：{{ stockText }}</text>
        <text class="selection-summary">{{ selectionSummary }}</text>
        <text class="selection-total-inline" v-if="canBuy">预估 {{ totalText }}（下单功能下一阶段开放）</text>
      </view>

      <!-- 商品详细介绍与详情图片 -->
      <view class="card detail-card">
        <text class="card-title">商品详情</text>
        <view class="rich-wrap" v-if="detailContent">
          <rich-text :nodes="detailContent" />
        </view>
        <view class="empty-text" v-else>暂无商品详情</view>
        <view class="detail-images" v-if="detailImages.length > 0">
          <image
            v-for="image in detailImages"
            :key="image.id"
            class="detail-image"
            :src="image.resolved"
            mode="widthFix"
            @error="onDetailImageError(image.imageUrl)"
          />
        </view>
      </view>

      <!-- 商品评价 -->
      <view class="card review-card">
        <view class="review-head">
          <text class="card-title">商品评价（{{ detail.reviewCount || 0 }}）</text>
          <text class="review-score" v-if="detail.reviewCount > 0 && detail.reviewAvgScore !== null && detail.reviewAvgScore !== undefined">
            平均 {{ detail.reviewAvgScore }} 分
          </text>
        </view>
        <view v-if="reviews.length > 0">
          <view class="review-item" v-for="review in reviews" :key="review.id">
            <view class="review-top">
              <text class="review-user">{{ review.reviewerName }}</text>
              <text class="review-stars">{{ stars(review.score) }}</text>
            </view>
            <text class="review-content">{{ review.content || '该用户未填写评价内容' }}</text>
            <text class="review-time">{{ review.createTime }}</text>
          </view>
        </view>
        <view class="empty-text" v-else>暂无评价</view>
        <view class="review-all" v-if="(detail.reviewCount || 0) > 0" @click="goAllReviews">
          <text class="review-all-text">查看全部 {{ detail.reviewCount }} 条评价 ›</text>
        </view>
      </view>

      <!-- 底部操作区：收藏 / 购物车 / 加入购物车（本阶段不提供下单与支付） -->
      <view class="action-bar">
        <view class="action-item" @click="toggleFavorite">
          <text class="action-star" :class="{ active: favoriteChecked }">{{ favoriteChecked ? '★' : '☆' }}</text>
          <text class="action-label">{{ favoriteChecked ? '已收藏' : '收藏' }}</text>
        </view>
        <view class="action-item" @click="goCart">
          <view class="cart-icon">
            <view class="cart-basket"></view>
            <view class="cart-wheel left"></view>
            <view class="cart-wheel right"></view>
          </view>
          <text class="action-label">购物车</text>
          <text class="cart-badge" v-if="cartCount > 0">{{ cartCount > 99 ? '99+' : cartCount }}</text>
        </view>
        <view class="add-cart-btn" :class="{ disabled: !canBuy || addingCart }" @click="handleAddToCart">
          {{ addCartText }}
        </view>
      </view>

      <view class="safe-bottom"></view>
    </template>
  </view>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getMallProductDetail } from '@/api/mall'
import { getFavoriteStatus, addFavorite, cancelFavorite } from '@/api/favorite'
import { addToCart, getCartCount } from '@/api/cart'
import { resolveResourceUrl, formatPrice, formatPriceRange, multiplyCent, comparePriceCent, isPriceCentValid, storageTypeText, normalizeRichTextImages } from '@/utils/mall'
import { findMatchedSku, getValueState, buildSkuSelectionPayload } from '@/utils/sku'

const productId = ref('')
// 与后端购物车单SKU数量上限保持一致
const MAX_CART_QUANTITY = 999
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const errorText = ref('')
const selectedValues = reactive({})
const quantity = ref(1)
const currentImageIndex = ref(0)
const imageErrors = reactive({})
const detailImageErrors = reactive({})
const favoriteChecked = ref(false)
const favoriteLoading = ref(false)
const cartCount = ref(0)
const addingCart = ref(false)
// 首次进入由 onLoad 加载完整详情；后续每次 onShow 仅刷新评价数据，避免重置已选规格与数量
let firstShow = true
let reviewSeq = 0

const specs = computed(() => (detail.value && detail.value.specs) || [])
const skus = computed(() => (detail.value && detail.value.skus) || [])
const reviews = computed(() => (detail.value && detail.value.reviews) || [])

const goAllReviews = () => {
  if (!productId.value) return
  uni.navigateTo({ url: '/pages/review/product?spuId=' + productId.value })
}
// 富文本详情：后端已净化并规范为相对路径，消费者端再按 resourceUrl 解析图片地址（兼容历史代理前缀）
const detailContent = computed(() => normalizeRichTextImages((detail.value && detail.value.detailContent) || ''))

const matchedSku = computed(() => findMatchedSku(skus.value, specs.value, selectedValues))
const allSpecsSelected = computed(() => specs.value.length === 0 || specs.value.every(spec => !!selectedValues[spec.id]))
const canBuy = computed(() => !!matchedSku.value && matchedSku.value.status === 1
  && matchedSku.value.available === true && isPriceCentValid(matchedSku.value.salePriceCent))
const maxQuantity = computed(() => {
  if (!canBuy.value) return 0
  return Math.min(Number(matchedSku.value.stockQuantity || 0), MAX_CART_QUANTITY)
})

const skuState = computed(() => {
  if (specs.value.length > 0 && !allSpecsSelected.value) return 'needSelect'
  const sku = matchedSku.value
  if (!sku) return 'none'
  if (sku.status !== 1) return 'disabled'
  if (!isPriceCentValid(sku.salePriceCent)) return 'priceAbnormal'
  if (!sku.stockInitialized) return 'uninit'
  if (Number(sku.stockQuantity || 0) <= 0) return 'soldout'
  return 'ok'
})

const skuStateClass = computed(() => {
  if (skuState.value === 'ok') return 'ok'
  if (skuState.value === 'uninit') return 'warn'
  if (skuState.value === 'needSelect') return 'muted'
  return 'error'
})

const skuStatusText = computed(() => {
  switch (skuState.value) {
    case 'needSelect':
      return '请选择商品规格'
    case 'none':
      return specs.value.length > 0 ? '该规格组合不存在' : '商品暂不可购买'
    case 'disabled':
      return '该规格组合已停用'
    case 'priceAbnormal':
      return '商品价格异常，暂不可购买'
    case 'uninit':
      return '库存未初始化，暂不可购买'
    case 'soldout':
      return '该规格已售罄'
    default: {
      const sku = matchedSku.value
      const unit = sku && sku.unitName ? ' ' + sku.unitName : ''
      return '有货，库存 ' + (sku ? sku.stockQuantity : 0) + unit
    }
  }
})

const showSoldOutTag = computed(() => skuState.value === 'soldout' || skuState.value === 'uninit')

const priceText = computed(() => {
  if (matchedSku.value) {
    if (!isPriceCentValid(matchedSku.value.salePriceCent)) return '¥--'
    return formatPrice(matchedSku.value.salePriceCent)
  }
  if (!detail.value) return '¥--'
  return formatPriceRange(detail.value.priceMinCent, detail.value.priceMaxCent)
})

const marketPriceText = computed(() => {
  const sku = matchedSku.value
  if (!sku || sku.marketPriceCent === null || sku.marketPriceCent === undefined) return ''
  if (!isPriceCentValid(sku.salePriceCent)) return ''
  if (sku.salePriceCent !== null && sku.salePriceCent !== undefined
      && comparePriceCent(sku.marketPriceCent, sku.salePriceCent) <= 0) return ''
  return '参考价 ' + formatPrice(sku.marketPriceCent)
})

const storageText = computed(() => {
  if (!detail.value) return ''
  if (detail.value.storageDesc) return detail.value.storageDesc
  return storageTypeText(detail.value.storageType)
})

const imageList = computed(() => {
  const paths = []
  const sku = matchedSku.value
  if (sku && sku.imageUrl) paths.push(sku.imageUrl)
  const displayImages = (detail.value && detail.value.displayImages) || []
  for (const image of displayImages) {
    if (image && image.imageUrl && paths.indexOf(image.imageUrl) === -1) {
      paths.push(image.imageUrl)
    }
  }
  return paths.map(resolveResourceUrl)
})

const detailImages = computed(() => {
  const images = (detail.value && detail.value.detailImages) || []
  return images
    .filter(image => image && image.imageUrl && !detailImageErrors[image.imageUrl])
    .map(image => ({ id: image.id, imageUrl: image.imageUrl, resolved: resolveResourceUrl(image.imageUrl) }))
})

const stockText = computed(() => {
  if (!matchedSku.value) return '请选择规格'
  const sku = matchedSku.value
  if (sku.status !== 1) return '规格已停用'
  if (!sku.stockInitialized) return '库存未初始化'
  return String(sku.stockQuantity) + (sku.unitName ? ' ' + sku.unitName : '')
})

const totalText = computed(() => {
  if (!canBuy.value || !matchedSku.value) return ''
  return formatPrice(multiplyCent(matchedSku.value.salePriceCent, quantity.value))
})

const selectionSummary = computed(() => {
  if (canBuy.value && matchedSku.value) {
    const unit = matchedSku.value.unitName ? ' ' + matchedSku.value.unitName : ''
    return (matchedSku.value.specText || '默认') + ' × ' + quantity.value + unit
  }
  return skuStatusText.value
})

/** 统一 SKU 选择结果结构，供下一阶段购物车/下单复用（本阶段不产生任何下单行为） */
const addCartText = computed(() => {
  if (addingCart.value) return '加入中...'
  if (canBuy.value) return '加入购物车'
  if (skuState.value === 'needSelect') return '请选择规格'
  if (skuState.value === 'disabled') return '规格已停用'
  if (skuState.value === 'priceAbnormal') return '价格异常'
  if (skuState.value === 'uninit') return '库存未初始化'
  if (skuState.value === 'soldout') return '已售罄'
  return '暂不可购买'
})

const selectionPayload = computed(() => buildSkuSelectionPayload(detail.value, canBuy.value ? matchedSku.value : null, quantity.value))

watch(() => (matchedSku.value ? matchedSku.value.id : null), () => {
  currentImageIndex.value = 0
})

watch(maxQuantity, (max) => {
  if (max > 0 && quantity.value > max) {
    quantity.value = max
  }
  if (quantity.value < 1) {
    quantity.value = 1
  }
})

const valueState = (spec, value) => getValueState(skus.value, specs.value, selectedValues, spec.id, value.id)

const chipClass = (spec, value) => {
  const state = valueState(spec, value)
  return {
    active: selectedValues[spec.id] === value.id,
    'state-disabled': state === 'disabled',
    'state-none': state === 'none'
  }
}

const selectValue = (specId, valueId) => {
  selectedValues[specId] = valueId
}

const changeQty = (delta) => {
  if (!canBuy.value) return
  const next = quantity.value + delta
  if (next < 1) return
  if (next > maxQuantity.value) {
    const stock = Number(matchedSku.value.stockQuantity || 0)
    uni.showToast({
      title: stock > MAX_CART_QUANTITY ? '单次购买数量不能超过' + MAX_CART_QUANTITY + '件' : '不能超过当前规格库存',
      icon: 'none'
    })
    return
  }
  quantity.value = next
}

const stars = (score) => {
  const value = Math.max(0, Math.min(5, Number(score) || 0))
  return '★'.repeat(value) + '☆'.repeat(5 - value)
}

const onImageError = (url) => {
  imageErrors[url] = true
}

const onDetailImageError = (url) => {
  detailImageErrors[url] = true
}

const onSwiperChange = (e) => {
  currentImageIndex.value = e && e.detail ? e.detail.current : 0
}

const goBack = () => {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/index/index' })
  }
}

const loadDetail = async () => {
  if (!productId.value) {
    loading.value = false
    loadError.value = true
    errorText.value = '缺少商品ID'
    return
  }
  loading.value = true
  loadError.value = false
  errorText.value = ''
  try {
    const res = await getMallProductDetail(productId.value)
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
      errorText.value = '商品已下架或不存在'
      return
    }
    const specsArr = detail.value.specs || []
    const skusArr = detail.value.skus || []
    // 单SKU商品自动选中其规格值，避免强制用户选择
    if (specsArr.length > 0 && skusArr.length === 1) {
      const ids = skusArr[0].specValueIds || []
      specsArr.forEach((spec, index) => {
        if (ids[index]) {
          selectedValues[spec.id] = ids[index]
        }
      })
    }
    quantity.value = 1
  } catch (e) {
    // 商品下架、分类失效等业务提示已由 request.js 弹出
    loadError.value = true
    errorText.value = (e && e.msg) || '商品已下架或不存在'
  } finally {
    loading.value = false
  }
}

// 刷新真实评价总数、平均评分及最新评价：仅合并评价字段，不替换整个详情，保留消费者已选规格与购买数量
const refreshReviewData = async () => {
  if (!productId.value || !detail.value) return
  const seq = ++reviewSeq
  try {
    const res = await getMallProductDetail(productId.value, { skipErrorToast: true })
    if (seq !== reviewSeq || !res || !detail.value) return
    detail.value = {
      ...detail.value,
      reviewCount: res.reviewCount !== undefined && res.reviewCount !== null ? Number(res.reviewCount) : 0,
      reviewAvgScore: res.reviewAvgScore !== undefined && res.reviewAvgScore !== null ? res.reviewAvgScore : null,
      reviews: Array.isArray(res.reviews) ? res.reviews : []
    }
  } catch (e) {
    // 评价刷新失败保持当前展示，不打断用户操作
  }
}

const loadFavoriteStatus = async () => {
  if (!productId.value) return
  try {
    const res = await getFavoriteStatus(productId.value)
    favoriteChecked.value = res === true
  } catch (e) {
    // 请求异常已由 request.js 统一提示
  }
}

const loadCartCount = async () => {
  try {
    const res = await getCartCount()
    cartCount.value = res && res.totalQuantity ? Number(res.totalQuantity) : 0
  } catch (e) {
    // 购物车数量获取失败不阻塞详情展示
  }
}

const toggleFavorite = async () => {
  if (favoriteLoading.value || !productId.value) return
  favoriteLoading.value = true
  try {
    if (favoriteChecked.value) {
      await cancelFavorite(productId.value)
      favoriteChecked.value = false
      uni.showToast({ title: '已取消收藏', icon: 'none' })
    } else {
      await addFavorite(productId.value)
      favoriteChecked.value = true
      uni.showToast({ title: '已收藏', icon: 'none' })
    }
  } catch (e) {
    // 业务提示已由 request.js 弹出
  } finally {
    favoriteLoading.value = false
  }
}

const handleAddToCart = async () => {
  if (addingCart.value) return
  if (!canBuy.value || !matchedSku.value) {
    uni.showToast({ title: addCartText.value, icon: 'none' })
    return
  }
  addingCart.value = true
  try {
    const res = await addToCart({ skuId: matchedSku.value.id, quantity: quantity.value })
    cartCount.value = res && res.totalQuantity ? Number(res.totalQuantity) : cartCount.value
    uni.showToast({ title: '已加入购物车', icon: 'none' })
  } catch (e) {
    // 库存不足、规格失效等业务提示已由 request.js 弹出
  } finally {
    addingCart.value = false
  }
}

const goCart = () => {
  uni.navigateTo({ url: '/pages/cart/index' })
}

onLoad((options) => {
  productId.value = options && options.id ? options.id : ''
  loadDetail()
})

onShow(() => {
  if (firstShow) {
    firstShow = false
  } else {
    refreshReviewData()
  }
  loadFavoriteStatus()
  loadCartCount()
})

// 保留统一的 SKU 选择结果结构（含 spuId / skuId / 规格 / 数量 / 单价与预估总价），供下一阶段购物车与下单复用
defineExpose({ selectionPayload })
</script>

<style scoped>
.detail-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding-bottom: calc(160rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 160rpx 40rpx;
}

.state-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.state-text {
  font-size: 26rpx;
  color: #84938a;
  text-align: center;
  line-height: 1.6;
}

.state-btn {
  margin-top: 28rpx;
  padding: 16rpx 56rpx;
  font-size: 28rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 40rpx;
}

.gallery {
  position: relative;
  width: 100%;
  height: 750rpx;
  background-color: #ffffff;
}

.gallery-swiper {
  width: 100%;
  height: 750rpx;
}

.gallery-image {
  width: 100%;
  height: 750rpx;
  display: block;
}

.gallery-placeholder {
  width: 100%;
  height: 750rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f1f6f2;
}

.placeholder-text {
  font-size: 28rpx;
  color: #9aa8a0;
}

.gallery-count {
  position: absolute;
  right: 24rpx;
  bottom: 24rpx;
  font-size: 22rpx;
  color: #ffffff;
  background-color: rgba(31, 45, 36, 0.6);
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
}

.card {
  background-color: #ffffff;
  margin: 20rpx 24rpx 0;
  border-radius: 16rpx;
  padding: 24rpx;
  border: 1rpx solid #e6efe8;
}

.price-row {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
}

.price {
  font-size: 46rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.price-unit {
  font-size: 24rpx;
  color: #84938a;
  margin-left: 6rpx;
}

.market-price {
  font-size: 24rpx;
  color: #9aa8a0;
  text-decoration: line-through;
  margin-left: 14rpx;
}

.sold-out-tag {
  font-size: 22rpx;
  color: #ffffff;
  background-color: rgba(31, 45, 36, 0.72);
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  margin-left: 14rpx;
}

.product-name {
  display: block;
  font-size: 34rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
  margin-top: 12rpx;
}

.product-subtitle {
  display: block;
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
  margin-top: 8rpx;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 16rpx;
}

.info-tag {
  font-size: 22rpx;
  color: #5c6b62;
  background-color: #f5f7f5;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
}

.spec-group {
  margin-bottom: 20rpx;
}

.spec-name {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  margin-bottom: 12rpx;
}

.spec-values {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.spec-chip {
  display: flex;
  align-items: center;
  padding: 12rpx 24rpx;
  border-radius: 12rpx;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  font-size: 26rpx;
  color: #2f3d34;
  line-height: 1.4;
}

.spec-chip.active {
  color: #1f8a4c;
  background-color: #e6f5ec;
  border-color: #22a05a;
  font-weight: 600;
}

.spec-chip.state-disabled {
  color: #9aa8a0;
  border-style: dashed;
}

.spec-chip.state-none {
  color: #c2ccc5;
  border-style: dashed;
}

.chip-sub {
  font-size: 20rpx;
  color: #b0bbb3;
  margin-left: 8rpx;
}

.sku-status {
  margin-top: 8rpx;
  padding: 14rpx 18rpx;
  border-radius: 10rpx;
  font-size: 24rpx;
  line-height: 1.5;
}

.sku-status.ok {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.sku-status.warn {
  color: #b88230;
  background-color: #fdf6ec;
}

.sku-status.error {
  color: #c0392b;
  background-color: #fdeeee;
}

.sku-status.muted {
  color: #6b7a70;
  background-color: #f5f7f5;
}

.sku-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
  margin-top: 14rpx;
}

.sku-meta-text {
  font-size: 24rpx;
  color: #84938a;
}

.quantity-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.quantity-label {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
}

.stepper {
  display: flex;
  align-items: center;
}

.step-btn {
  width: 64rpx;
  height: 64rpx;
  line-height: 60rpx;
  text-align: center;
  font-size: 34rpx;
  color: #1f2d24;
  background-color: #f5f7f5;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
}

.step-btn.disabled {
  color: #c2ccc5;
}

.step-value {
  min-width: 84rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
}

.stock-text {
  display: block;
  font-size: 24rpx;
  color: #84938a;
  margin-top: 14rpx;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 16rpx;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
}

.rich-wrap {
  font-size: 28rpx;
  line-height: 1.7;
  color: #2f3d34;
  word-break: break-word;
}

.empty-text {
  font-size: 26rpx;
  color: #9aa8a0;
  text-align: center;
  padding: 32rpx 0;
}

.detail-images {
  margin-top: 20rpx;
}

.detail-image {
  width: 100%;
  display: block;
  margin-bottom: 12rpx;
  border-radius: 8rpx;
}

.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.review-score {
  font-size: 24rpx;
  color: #e6a23c;
  margin-bottom: 16rpx;
}

.review-item {
  padding: 18rpx 0;
  border-top: 1rpx solid #f0f4f1;
}

.review-item:first-child {
  border-top: none;
  padding-top: 0;
}

.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.review-user {
  font-size: 26rpx;
  color: #2f3d34;
  font-weight: 600;
}

.review-stars {
  font-size: 24rpx;
  color: #e6a23c;
  letter-spacing: 2rpx;
}

.review-content {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.6;
  margin-top: 8rpx;
  word-break: break-word;
}

.review-all {
  margin-top: 16rpx;
  padding-top: 14rpx;
  border-top: 1rpx solid #f0f4f1;
  text-align: center;
}

.review-all-text {
  font-size: 24rpx;
  color: #1f8a4c;
}

.review-time {
  display: block;
  font-size: 22rpx;
  color: #9aa8a0;
  margin-top: 8rpx;
}

.selection-summary {
  display: block;
  font-size: 24rpx;
  color: #5c6b62;
  margin-top: 10rpx;
}

.selection-total-inline {
  display: block;
  font-size: 24rpx;
  color: #e4562d;
  font-weight: 600;
  margin-top: 6rpx;
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #ffffff;
  border-top: 1rpx solid #e6efe8;
  padding: 14rpx 24rpx calc(14rpx + env(safe-area-inset-bottom));
  display: flex;
  align-items: center;
  box-sizing: border-box;
}

.action-item {
  position: relative;
  width: 116rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.action-star {
  font-size: 40rpx;
  line-height: 44rpx;
  color: #9aa8a0;
}

.action-star.active {
  color: #e6a23c;
}

.cart-icon {
  position: relative;
  width: 44rpx;
  height: 44rpx;
}

.cart-basket {
  position: absolute;
  left: 6rpx;
  top: 10rpx;
  width: 32rpx;
  height: 22rpx;
  border: 3rpx solid #1f2d24;
  border-top: none;
  border-radius: 0 0 8rpx 8rpx;
  box-sizing: border-box;
}

.cart-basket::before {
  content: '';
  position: absolute;
  left: -10rpx;
  top: -10rpx;
  width: 16rpx;
  height: 3rpx;
  background-color: #1f2d24;
}

.cart-wheel {
  position: absolute;
  bottom: 2rpx;
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background-color: #1f2d24;
}

.cart-wheel.left {
  left: 12rpx;
}

.cart-wheel.right {
  right: 8rpx;
}

.action-label {
  font-size: 20rpx;
  color: #5c6b62;
  margin-top: 4rpx;
}

.cart-badge {
  position: absolute;
  top: -4rpx;
  right: 14rpx;
  min-width: 30rpx;
  height: 30rpx;
  line-height: 30rpx;
  padding: 0 8rpx;
  text-align: center;
  font-size: 18rpx;
  color: #ffffff;
  background-color: #e4562d;
  border-radius: 15rpx;
  box-sizing: border-box;
}

.add-cart-btn {
  flex: 1;
  min-width: 0;
  height: 80rpx;
  line-height: 80rpx;
  margin-left: 16rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 40rpx;
}

.add-cart-btn.disabled {
  color: #ffffff;
  background-color: #b8cfc0;
}

.safe-bottom {
  height: 24rpx;
}
</style>
