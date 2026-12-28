<template>
  <view class="cart-page" :class="{ 'has-bar': userStore.isLoggedIn && items.length > 0 }">
    <!-- 未登录：提示登录，不发起需要鉴权的请求 -->
    <view class="login-card" v-if="!userStore.isLoggedIn">
      <text class="login-card-title">登录后查看购物车</text>
      <text class="login-card-desc">登录后可管理购物车商品，查看最新价格与库存</text>
      <view class="primary-btn" @click="goLogin">去登录</view>
    </view>

    <template v-else>
      <!-- 未确认订单请求恢复入口：即使购物车为空也可恢复原请求内容并继续提交 -->
      <view class="pending-entry" v-if="pendingRequest">
        <view class="pending-entry-main">
          <text class="pending-entry-title">有一笔订单提交结果未确认</text>
          <text class="pending-entry-items">{{ pendingItemSummary }}</text>
          <text class="pending-entry-amount">原请求金额 {{ formatPrice(pendingDisplay.totalAmountCent) }} · 共 {{ pendingDisplay.totalQuantity || 0 }} 件</text>
        </view>
        <view class="pending-entry-btn" @click="goPendingOrder">继续提交</view>
      </view>

      <!-- 首次加载 -->
      <view class="state-box" v-if="loading && !loaded">
        <text class="state-text">加载中...</text>
      </view>

      <!-- 首次加载失败 -->
      <view class="state-box" v-else-if="loadError && !loaded">
        <text class="state-text">加载失败，请检查网络后重试</text>
        <view class="state-btn" @click="loadCart()">重新加载</view>
      </view>

      <!-- 空购物车状态 -->
      <view class="empty-card" v-else-if="loaded && items.length === 0">
        <text class="empty-title">购物车还是空的</text>
        <text class="empty-desc">去挑选一些新鲜好物加入购物车吧</text>
        <view class="primary-btn small" @click="goHome">去逛逛</view>
      </view>

      <template v-else>
        <!-- 失效商品 / 库存不足商品分别提示 -->
        <view class="invalid-tip" v-if="permanentInvalidCount > 0">
          <text class="invalid-tip-text">购物车中有 {{ permanentInvalidCount }} 件失效商品，不参与结算，可取消勾选或删除</text>
        </view>
        <view class="stock-short-tip" v-if="stockShortCount > 0">
          <text class="stock-short-tip-text">购物车中有 {{ stockShortCount }} 件商品库存不足，可减少数量至可售范围内后结算</text>
        </view>

        <!-- 批量删除入口：复用批量删除接口，支持删除已选商品及失效商品 -->
        <view class="batch-bar">
          <text class="batch-summary">共 {{ items.length }} 件商品</text>
          <view class="batch-actions">
            <view
              class="batch-btn"
              :class="{ disabled: checkedCount === 0 || isBatchBusy }"
              @click="deleteCheckedItems"
            >删除已选{{ checkedCount > 0 ? '(' + checkedCount + ')' : '' }}</view>
            <view
              class="batch-btn danger"
              v-if="permanentInvalidCount > 0"
              :class="{ disabled: isBatchBusy }"
              @click="deleteInvalidItems"
            >删除失效商品({{ permanentInvalidCount }})</view>
          </view>
        </view>

        <view class="cart-list">
          <view
            class="cart-item"
            :class="{ invalid: !item.valid && !item.stockInsufficient, 'stock-short': item.stockInsufficient }"
            v-for="item in items"
            :key="item.cartItemId"
          >
            <!-- 勾选框：失效商品也可取消勾选 -->
            <view class="check-wrap" @click="toggleChecked(item)">
              <view class="checkbox" :class="{ checked: item.checked, disabled: isBusy(item) }">
                <text v-if="item.checked" class="check-mark">✓</text>
              </view>
            </view>

            <view class="item-cover-wrap" @click="goProduct(item)">
              <image
                v-if="item.coverImage && !imageErrors[item.cartItemId]"
                class="item-cover"
                :src="resolveResourceUrl(item.coverImage)"
                mode="aspectFill"
                @error="onImageError(item.cartItemId)"
              />
              <view v-else class="item-cover placeholder">
                <text class="cover-placeholder-text">暂无图片</text>
              </view>
              <text class="invalid-badge stock-short" v-if="item.stockInsufficient">库存不足</text>
              <text class="invalid-badge" v-else-if="!item.valid">{{ item.invalidReason === '商品价格异常' ? '价格异常' : '已失效' }}</text>
            </view>

            <view class="item-info">
              <view class="item-head">
                <text class="item-name" :class="{ muted: !item.valid }" @click="goProduct(item)">{{ item.spuName || '商品已失效' }}</text>
                <text
                  class="delete-btn"
                  :class="{ disabled: isBusy(item) }"
                  @click="handleDelete(item)"
                >删除</text>
              </view>

              <text class="item-spec">{{ specLine(item) }}</text>
              <text class="invalid-reason stock-short" v-if="item.stockInsufficient">
                {{ item.invalidReason || '库存不足' }}，减少数量至可售范围后即可结算
              </text>
              <text class="invalid-reason" v-else-if="!item.valid">{{ item.invalidReason || '商品已失效，不参与结算' }}</text>

              <view class="item-bottom">
                <view class="price-wrap">
                  <text class="item-price" :class="{ muted: !item.valid }">{{ formatPrice(item.salePriceCent) }}</text>
                  <text class="item-unit" v-if="item.unitName">/{{ item.unitName }}</text>
                </view>

                <!-- 数量调整器：有效商品可调整；库存不足商品可直接减少至可售库存范围 -->
                <view class="stepper" v-if="item.valid || item.stockInsufficient">
                  <view
                    class="step-btn"
                    :class="{ disabled: isBusy(item) || item.quantity <= 1 }"
                    @click="changeQuantity(item, -1)"
                  >-</view>
                  <text class="step-value">{{ item.quantity }}</text>
                  <view
                    class="step-btn"
                    :class="{ disabled: isBusy(item) || isMaxQuantity(item) }"
                    @click="changeQuantity(item, 1)"
                  >+</view>
                </view>
                <text class="invalid-qty" v-else>×{{ item.quantity }}</text>
              </view>

              <view class="subtotal-row">
                <text class="subtotal-label">小计</text>
                <text class="subtotal-value" :class="{ muted: !item.valid }">{{ formatPrice(item.subtotalCent) }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 底部固定：全选、合计金额、结算入口（本阶段不产生真实下单与支付） -->
        <view class="bottom-bar">
          <view class="all-check" @click="toggleAll">
            <view class="checkbox" :class="{ checked: cart.allChecked, disabled: busyKey === 'all' }">
              <text v-if="cart.allChecked" class="check-mark">✓</text>
            </view>
            <text class="all-check-text">全选</text>
          </view>

          <view class="summary">
            <view class="summary-main">
              <text class="summary-label">合计：</text>
              <text class="summary-amount">{{ formatPrice(cart.validCheckedAmountCent) }}</text>
            </view>
            <text class="summary-sub">有效商品共 {{ cart.validCheckedQuantity }} 件</text>
            <text class="summary-invalid" v-if="cart.invalidCheckedCount > 0">
              另有 {{ cart.invalidCheckedCount }} 件失效或库存不足商品已选，不参与结算
            </text>
          </view>

          <view
            class="checkout-btn"
            :class="{ disabled: cart.validCheckedQuantity <= 0 }"
            @click="handleCheckout"
          >去结算</view>
        </view>
      </template>
    </template>

    <view class="safe-bottom" v-if="!userStore.isLoggedIn || items.length === 0"></view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getCartList, updateCartQuantity, updateCartChecked, updateCartCheckedAll, deleteCartItem, deleteCartItems } from '@/api/cart'
import { resolveResourceUrl, formatPrice } from '@/utils/mall'
import { buildCartSelectionPayload } from '@/utils/cart'
import { loadPendingOrderRequest, resolvePendingOrderDisplay, resolvePendingOrderUserId } from '@/utils/order'

const MAX_QUANTITY = 999

const userStore = useUserStore()
const cart = ref(createEmptyCart())
const loading = ref(false)
const loaded = ref(false)
const loadError = ref(false)
const busyKey = ref('')
const imageErrors = reactive({})
const pendingRequest = ref(null)

// 原请求展示内容（商品、金额），不读取当前购物车数据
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

function createEmptyCart() {
  return {
    items: [],
    checkedValidItemIds: [],
    validCheckedQuantity: 0,
    validCheckedAmountCent: 0,
    invalidCheckedCount: 0,
    invalidCheckedAmountCent: 0,
    allChecked: false,
    totalQuantity: 0,
    itemCount: 0
  }
}

function normalizeAmount(value) {
  if (value === null || value === undefined || value === '') return '0'
  return String(value)
}

function normalizeCart(res) {
  const base = createEmptyCart()
  if (!res) return base
  return {
    items: Array.isArray(res.items) ? res.items : [],
    checkedValidItemIds: Array.isArray(res.checkedValidItemIds) ? res.checkedValidItemIds : [],
    validCheckedQuantity: Number(res.validCheckedQuantity || 0),
    validCheckedAmountCent: normalizeAmount(res.validCheckedAmountCent),
    invalidCheckedCount: Number(res.invalidCheckedCount || 0),
    invalidCheckedAmountCent: normalizeAmount(res.invalidCheckedAmountCent),
    allChecked: res.allChecked === true,
    totalQuantity: Number(res.totalQuantity || 0),
    itemCount: Number(res.itemCount || 0)
  }
}

const items = computed(() => cart.value.items || [])
// 永久失效商品（下架/删除/规格停用/分类停用/售罄/库存未初始化）与仅库存不足商品区分展示
const permanentInvalidCount = computed(() => items.value.filter(item => !item.valid && !item.stockInsufficient).length)
const stockShortCount = computed(() => items.value.filter(item => item.stockInsufficient).length)
const checkedCount = computed(() => items.value.filter(item => item.checked).length)
const isBatchBusy = computed(() => busyKey.value === 'batch')

const isBusy = (item) => {
  if (!item) return false
  const id = String(item.cartItemId)
  return busyKey.value === 'qty:' + id || busyKey.value === 'check:' + id || busyKey.value === 'del:' + id
}

const isMaxQuantity = (item) => {
  if (!item) return true
  if (item.quantity >= MAX_QUANTITY) return true
  const stock = item.stockQuantity
  return stock !== null && stock !== undefined && item.quantity >= Number(stock)
}

const specLine = (item) => {
  if (!item) return '默认'
  const spec = item.specText || '默认'
  return item.unitName ? spec + ' · ' + item.unitName : spec
}

const onImageError = (cartItemId) => {
  imageErrors[cartItemId] = true
}

let cartSeq = 0

const loadCart = async () => {
  if (!userStore.isLoggedIn) {
    cartSeq++
    cart.value = createEmptyCart()
    loaded.value = false
    loading.value = false
    loadError.value = false
    return
  }
  const seq = ++cartSeq
  const identity = userStore.captureIdentity()
  if (!loaded.value) loading.value = true
  loadError.value = false
  try {
    const res = await getCartList()
    if (seq !== cartSeq || !userStore.isIdentityCurrent(identity)) return
    cart.value = normalizeCart(res)
    loaded.value = true
  } catch (e) {
    if (seq !== cartSeq || !userStore.isIdentityCurrent(identity)) return
    // 业务提示已由 request.js 统一弹出
    if (!loaded.value) loadError.value = true
  } finally {
    if (seq === cartSeq) {
      loading.value = false
    }
  }
}

const applyCartResult = (res) => {
  cart.value = normalizeCart(res)
  loaded.value = true
}

const toggleChecked = async (item) => {
  if (!item || busyKey.value) return
  const id = String(item.cartItemId)
  busyKey.value = 'check:' + id
  try {
    const res = await updateCartChecked({ cartItemId: item.cartItemId, checked: item.checked ? 0 : 1 })
    applyCartResult(res)
  } catch (e) {
    // 业务提示已由 request.js 统一弹出
  } finally {
    busyKey.value = ''
  }
}

const toggleAll = async () => {
  if (busyKey.value || items.value.length === 0) return
  busyKey.value = 'all'
  try {
    const res = await updateCartCheckedAll({ checked: cart.value.allChecked ? 0 : 1 })
    applyCartResult(res)
  } catch (e) {
    // 业务提示已由 request.js 统一弹出
  } finally {
    busyKey.value = ''
  }
}

const changeQuantity = async (item, delta) => {
  if (!item || busyKey.value) return
  if (!item.valid && !item.stockInsufficient) {
    uni.showToast({ title: '商品已失效，无法修改数量', icon: 'none' })
    return
  }
  const current = Number(item.quantity || 0)
  const stock = item.stockQuantity
  const stockNum = stock !== null && stock !== undefined ? Number(stock) : null
  let target = current + delta
  if (target < 1) return
  if (target > MAX_QUANTITY) {
    if (delta < 0 && current > MAX_QUANTITY) {
      // 历史异常数据数量超过上限时，允许一次调整回合法上限
      target = MAX_QUANTITY
    } else {
      uni.showToast({ title: '购买数量不能超过' + MAX_QUANTITY, icon: 'none' })
      return
    }
  }
  if (stockNum !== null && target > stockNum) {
    // 库存不足商品点击减少时，直接调整到合法可售库存范围，无需删除后重新添加
    if (delta < 0 && item.stockInsufficient && stockNum >= 1) {
      target = Math.min(target, stockNum)
    } else {
      uni.showToast({ title: '不能超过当前可售库存', icon: 'none' })
      return
    }
  }
  const id = String(item.cartItemId)
  busyKey.value = 'qty:' + id
  try {
    const res = await updateCartQuantity({ cartItemId: item.cartItemId, quantity: target })
    applyCartResult(res)
  } catch (e) {
    // 库存不足、规格失效等业务提示已由 request.js 统一弹出
  } finally {
    busyKey.value = ''
  }
}

const handleDelete = (item) => {
  if (!item || busyKey.value) return
  const id = String(item.cartItemId)
  uni.showModal({
    title: '删除商品',
    content: '确定从购物车删除该商品吗？',
    success: async (res) => {
      if (!res.confirm) return
      if (busyKey.value) return
      busyKey.value = 'del:' + id
      try {
        const result = await deleteCartItem(item.cartItemId)
        applyCartResult(result)
        uni.showToast({ title: '已删除', icon: 'none' })
      } catch (e) {
        // 业务提示已由 request.js 统一弹出
      } finally {
        busyKey.value = ''
      }
    }
  })
}

const batchDelete = (ids, content) => {
  if (!ids || ids.length === 0 || busyKey.value) return
  uni.showModal({
    title: '删除商品',
    content,
    success: async (res) => {
      if (!res.confirm || busyKey.value) return
      busyKey.value = 'batch'
      try {
        // 复用批量删除接口；超过单次上限时分批调用
        for (let i = 0; i < ids.length; i += 100) {
          const result = await deleteCartItems(ids.slice(i, i + 100))
          applyCartResult(result)
        }
        uni.showToast({ title: '已删除', icon: 'none' })
      } catch (e) {
        // 批量删除中途失败时重新拉取购物车，保证页面状态与服务端一致
        try {
          const latest = await getCartList()
          applyCartResult(latest)
        } catch (err) {
          // 忽略刷新异常，请求层已提示
        }
      } finally {
        busyKey.value = ''
      }
    }
  })
}

const deleteCheckedItems = () => {
  if (busyKey.value) return
  const ids = items.value.filter(item => item.checked).map(item => item.cartItemId)
  if (ids.length === 0) {
    uni.showToast({ title: '请先勾选要删除的商品', icon: 'none' })
    return
  }
  batchDelete(ids, '确定删除已勾选的 ' + ids.length + ' 件商品吗？')
}

const deleteInvalidItems = () => {
  if (busyKey.value) return
  const ids = items.value
    .filter(item => !item.valid && !item.stockInsufficient)
    .map(item => item.cartItemId)
  if (ids.length === 0) return
  batchDelete(ids, '确定删除 ' + ids.length + ' 件失效商品吗？')
}

const handleCheckout = () => {
  const selection = buildCartSelectionPayload(cart.value)
  if (!selection || selection.cartItemIds.length === 0) {
    uni.showToast({ title: '请先勾选有效商品', icon: 'none' })
    return
  }
  // 跳转真实订单确认页面（C08），由服务端重新核算价格、库存与提货日期
  uni.navigateTo({ url: '/pages/order/confirm' })
}

const goProduct = (item) => {
  if (!item || !item.spuId || !item.spuName || item.spuName === '商品已失效') {
    uni.showToast({ title: '商品已失效', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/product/detail?id=' + item.spuId })
}

const goHome = () => {
  uni.reLaunch({ url: '/pages/index/index' })
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

onShow(() => {
  refreshPendingRequest()
  loadCart()
})

// 切换账号或退出登录时清除页面内旧账号数据与待确认请求展示，仅按当前账号重新加载
watch(() => userStore.token, () => {
  cartSeq++
  pendingRequest.value = null
  cart.value = createEmptyCart()
  loaded.value = false
  loadError.value = false
  loading.value = false
  busyKey.value = ''
  if (userStore.isLoggedIn) {
    refreshPendingRequest()
    loadCart()
  }
})
</script>

<style scoped>
.cart-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.cart-page.has-bar {
  padding-bottom: calc(170rpx + env(safe-area-inset-bottom));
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

.invalid-tip {
  background-color: #fdeeee;
  border: 1rpx solid #f5d0cc;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  margin-bottom: 16rpx;
}

.invalid-tip-text {
  font-size: 24rpx;
  color: #b05a52;
  line-height: 1.5;
}

.stock-short-tip {
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  margin-bottom: 16rpx;
}

.stock-short-tip-text {
  font-size: 24rpx;
  color: #b88230;
  line-height: 1.5;
}

.batch-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  padding: 14rpx 20rpx;
  margin-bottom: 20rpx;
}

.batch-summary {
  font-size: 24rpx;
  color: #5c6b62;
}

.batch-actions {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.batch-btn {
  padding: 8rpx 20rpx;
  font-size: 24rpx;
  color: #2f3d34;
  background-color: #f5f7f5;
  border: 1rpx solid #e6efe8;
  border-radius: 28rpx;
  white-space: nowrap;
}

.batch-btn.danger {
  color: #c0392b;
  background-color: #fdeeee;
  border-color: #f5d0cc;
}

.batch-btn.disabled {
  color: #b8c5bc;
  background-color: #f7faf8;
  border-color: #eef3ef;
}

.cart-item {
  display: flex;
  align-items: flex-start;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 20rpx 20rpx 20rpx 12rpx;
  margin-bottom: 20rpx;
}

.cart-item.invalid {
  background-color: #fafbfa;
  border-color: #e8ece9;
}

.cart-item.stock-short {
  background-color: #fffdf8;
  border-color: #f3e6cc;
}

.check-wrap {
  width: 64rpx;
  flex-shrink: 0;
  display: flex;
  justify-content: center;
  padding-top: 56rpx;
}

.checkbox {
  width: 40rpx;
  height: 40rpx;
  border-radius: 50%;
  border: 2rpx solid #c2ccc5;
  background-color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
}

.checkbox.checked {
  border-color: #22a05a;
  background-color: #22a05a;
}

.cart-item.invalid .checkbox.checked {
  border-color: #b8c5bc;
  background-color: #b8c5bc;
}

.cart-item.stock-short .checkbox.checked {
  border-color: #c9b28a;
  background-color: #c9b28a;
}

.checkbox.disabled {
  opacity: 0.55;
}

.check-mark {
  font-size: 24rpx;
  color: #ffffff;
  line-height: 1;
}

.item-cover-wrap {
  position: relative;
  width: 168rpx;
  height: 168rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.item-cover {
  width: 168rpx;
  height: 168rpx;
  display: block;
}

.item-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-placeholder-text {
  font-size: 22rpx;
  color: #9aa8a0;
}

.invalid-badge {
  position: absolute;
  left: 8rpx;
  top: 8rpx;
  font-size: 20rpx;
  color: #ffffff;
  background-color: #b05a52;
  padding: 4rpx 12rpx;
  border-radius: 16rpx;
}

.invalid-badge.stock-short {
  background-color: #c58a2e;
}

.item-info {
  flex: 1;
  min-width: 0;
  padding-left: 16rpx;
  display: flex;
  flex-direction: column;
}

.item-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.item-name {
  flex: 1;
  min-width: 0;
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

.delete-btn {
  flex-shrink: 0;
  margin-left: 12rpx;
  font-size: 24rpx;
  color: #84938a;
  padding: 2rpx 4rpx;
}

.delete-btn.disabled {
  color: #c2ccc5;
}

.item-spec {
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
}

.invalid-reason {
  font-size: 22rpx;
  color: #c0392b;
  line-height: 1.5;
  margin-top: 6rpx;
}

.invalid-reason.stock-short {
  color: #b88230;
}

.item-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12rpx;
}

.price-wrap {
  display: flex;
  align-items: baseline;
  min-width: 0;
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

.stepper {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.step-btn {
  width: 52rpx;
  height: 52rpx;
  line-height: 48rpx;
  text-align: center;
  font-size: 30rpx;
  color: #1f2d24;
  background-color: #f5f7f5;
  border: 1rpx solid #e6efe8;
  border-radius: 10rpx;
}

.step-btn.disabled {
  color: #c2ccc5;
}

.step-value {
  min-width: 64rpx;
  text-align: center;
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
}

.invalid-qty {
  font-size: 24rpx;
  color: #9aa8a0;
}

.subtotal-row {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  margin-top: 10rpx;
}

.subtotal-label {
  font-size: 22rpx;
  color: #84938a;
  margin-right: 8rpx;
}

.subtotal-value {
  font-size: 26rpx;
  font-weight: 600;
  color: #e4562d;
}

.subtotal-value.muted {
  color: #9aa8a0;
}

.bottom-bar {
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

.all-check {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.all-check-text {
  font-size: 26rpx;
  color: #2f3d34;
  margin-left: 10rpx;
}

.summary {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  padding: 0 16rpx;
}

.summary-main {
  display: flex;
  align-items: baseline;
}

.summary-label {
  font-size: 24rpx;
  color: #5c6b62;
}

.summary-amount {
  font-size: 34rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.summary-sub {
  font-size: 20rpx;
  color: #84938a;
  margin-top: 2rpx;
}

.summary-invalid {
  font-size: 20rpx;
  color: #b88230;
  margin-top: 2rpx;
}

.checkout-btn {
  flex-shrink: 0;
  height: 76rpx;
  line-height: 76rpx;
  padding: 0 40rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 38rpx;
}

.checkout-btn.disabled {
  background-color: #b8cfc0;
}

.safe-bottom {
  height: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
