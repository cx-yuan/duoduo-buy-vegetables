<template>
  <view class="confirm-page">
    <!-- 存在未确认结果的订单请求：按原请求内容展示（不使用当前购物车数据） -->
    <template v-if="pendingRequest">
      <view class="pending-card">
        <text class="pending-title">上次订单提交结果未确认</text>
        <text class="pending-desc">已恢复上次提交的原始内容与请求标识，点击“重试提交订单”可安全重试；系统按请求标识幂等处理，不会重复下单。</text>
      </view>

      <view class="card pickup-card">
        <text class="card-title">原请求自提点</text>
        <text class="pickup-name">{{ pendingDisplay.pickupPointName || '—' }}</text>
        <text class="pickup-address">{{ pendingDisplay.pickupPointAddress || '—' }}</text>
        <view class="pickup-contact">
          <text>联系人：{{ pendingDisplay.pickupContactName || '—' }}</text>
          <text class="contact-phone">{{ pendingDisplay.pickupContactPhone || '—' }}</text>
        </view>
      </view>

      <view class="card date-card">
        <view class="date-row">
          <text class="date-label">原请求提货日期</text>
          <text class="date-value">{{ pendingDisplay.pickupDate || '—' }}</text>
        </view>
      </view>

      <view class="card items-card">
        <view class="card-head">
          <text class="card-title">原请求商品清单</text>
          <text class="item-count">共 {{ pendingDisplay.totalQuantity || 0 }} 件</text>
        </view>
        <view class="goods-list" v-if="pendingDisplayItems.length > 0">
          <view class="goods-item" v-for="item in pendingDisplayItems" :key="item.skuId">
            <view class="goods-cover-wrap">
              <image
                v-if="item.imageUrl && !imageErrors[item.skuId]"
                class="goods-cover"
                :src="resolveResourceUrl(item.imageUrl)"
                mode="aspectFill"
                @error="onImageError(item.skuId)"
              />
              <view v-else class="goods-cover placeholder">
                <text class="placeholder-text">暂无图片</text>
              </view>
            </view>
            <view class="goods-info">
              <text class="goods-name">{{ item.spuName || '商品' }}</text>
              <text class="goods-spec">{{ specLine(item) }}</text>
              <view class="goods-bottom">
                <text class="goods-price">{{ formatPrice(item.unitPriceCent) }} × {{ item.quantity }}</text>
                <text class="goods-amount">{{ formatPrice(item.amountCent) }}</text>
              </view>
            </view>
          </view>
        </view>
        <view class="empty-goods" v-else>
          <text class="empty-text">原请求商品信息不完整，仍可按原请求参数安全重试</text>
        </view>
      </view>

      <view class="card amount-card">
        <view class="amount-row">
          <text class="amount-label">商品总数量</text>
          <text class="amount-value">{{ pendingDisplay.totalQuantity || 0 }} 件</text>
        </view>
        <view class="amount-row total-row">
          <text class="amount-label">应付金额</text>
          <text class="amount-total">{{ formatPrice(pendingDisplay.totalAmountCent) }}</text>
        </view>
      </view>

      <view class="card remark-card" v-if="pendingDisplay.remark">
        <text class="card-title">原请求备注</text>
        <text class="pending-remark">{{ pendingDisplay.remark }}</text>
      </view>

      <view class="submit-bar">
        <view class="submit-summary">
          <view class="submit-amount-row">
            <text class="submit-label">应付：</text>
            <text class="submit-amount">{{ formatPrice(pendingDisplay.totalAmountCent) }}</text>
          </view>
          <text class="submit-block-reason">请重试提交上次未确认的订单请求</text>
        </view>
        <view
          class="submit-btn"
          :class="{ disabled: submitting }"
          @click="handleSubmit"
        >{{ submitting ? '提交中...' : '重试提交订单' }}</view>
      </view>
      <view class="abandon-area">
        <text class="abandon-link" @click="handleAbandonPending">放弃恢复该请求</text>
      </view>
    </template>

    <template v-else>
    <!-- 加载中 -->
    <view class="state-box" v-if="loading && !preview">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 加载失败 -->
    <view class="state-box" v-else-if="loadError && !preview">
      <text class="state-text">订单信息加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadPreview(true)">重新加载</view>
    </view>

    <template v-else-if="preview">
      <!-- 自提点卡片 -->
      <view class="card pickup-card">
        <view class="card-head">
          <text class="card-title">自提点</text>
          <text class="link-btn" v-if="!pendingRequest" @click="goPickup">{{ preview.pickupPoint ? '更换' : '去选择' }}</text>
        </view>

        <template v-if="preview.pickupPoint">
          <text class="pickup-name">{{ preview.pickupPoint.pointName }}</text>
          <text class="pickup-address">{{ preview.pickupPoint.fullAddress || '—' }}</text>
          <view class="pickup-contact">
            <text>联系人：{{ preview.pickupPoint.contactName || '—' }}</text>
            <text class="contact-phone">{{ preview.pickupPoint.contactPhone || '—' }}</text>
          </view>
          <view class="pickup-warning" v-if="preview.pickupPoint.available === false">
            <text class="warning-text">当前自提点已停用，请重新选择后再提交订单</text>
            <view class="warning-btn" v-if="!pendingRequest" @click="goPickup">重新选择</view>
          </view>
        </template>
        <view class="pickup-empty" v-else>
          <text class="empty-text">还没有选择自提点，请先选择自提点</text>
          <view class="warning-btn" v-if="!pendingRequest" @click="goPickup">选择自提点</view>
        </view>
      </view>

      <!-- 预计提货日期 -->
      <view class="card date-card">
        <view class="date-row">
          <text class="date-label">预计提货日期</text>
          <text class="date-value">{{ preview.pickupDate || '—' }}</text>
        </view>
        <text class="date-tip">今日下单，次日自提（按中国时区由服务端计算）</text>
      </view>

      <!-- 商品清单 -->
      <view class="card items-card">
        <view class="card-head">
          <text class="card-title">商品清单</text>
          <text class="item-count">共 {{ preview.totalQuantity || 0 }} 件</text>
        </view>
        <view class="goods-list" v-if="items.length > 0">
          <view class="goods-item" v-for="item in items" :key="item.skuId">
            <view class="goods-cover-wrap">
              <image
                v-if="item.imageUrl && !imageErrors[item.skuId]"
                class="goods-cover"
                :src="resolveResourceUrl(item.imageUrl)"
                mode="aspectFill"
                @error="onImageError(item.skuId)"
              />
              <view v-else class="goods-cover placeholder">
                <text class="placeholder-text">暂无图片</text>
              </view>
            </view>
            <view class="goods-info">
              <text class="goods-name">{{ item.spuName || '商品' }}</text>
              <text class="goods-spec">{{ specLine(item) }}</text>
              <view class="goods-bottom">
                <text class="goods-price">{{ formatPrice(item.unitPriceCent) }} × {{ item.quantity }}</text>
                <text class="goods-amount">{{ formatPrice(item.amountCent) }}</text>
              </view>
            </view>
          </view>
        </view>
        <view class="empty-goods" v-else>
          <text class="empty-text">暂无有效结算商品</text>
          <view class="warning-btn" v-if="!pendingRequest" @click="goBackCart">返回购物车</view>
        </view>
      </view>

      <!-- 金额明细 -->
      <view class="card amount-card">
        <view class="amount-row">
          <text class="amount-label">商品总数量</text>
          <text class="amount-value">{{ preview.totalQuantity || 0 }} 件</text>
        </view>
        <view class="amount-row total-row">
          <text class="amount-label">应付金额</text>
          <text class="amount-total">{{ formatPrice(preview.totalAmountCent) }}</text>
        </view>
      </view>

      <!-- 订单备注 -->
      <view class="card remark-card">
        <text class="card-title">订单备注</text>
        <textarea
          class="remark-input"
          v-model="remark"
          maxlength="200"
          placeholder="选填，如：到店自提时间、分装要求等"
          auto-height
          :disabled="!!pendingRequest || submitting"
        />
        <text class="remark-count">{{ remark.length }}/200</text>
      </view>

      <!-- 底部固定提交栏 -->
      <view class="submit-bar">
        <view class="submit-summary">
          <view class="submit-amount-row">
            <text class="submit-label">应付：</text>
            <text class="submit-amount">{{ formatPrice(preview.totalAmountCent) }}</text>
          </view>
          <text class="submit-block-reason" v-if="pendingRequest">请重试提交上次未确认的订单请求</text>
          <text class="submit-block-reason" v-else-if="loading">正在刷新订单信息...</text>
          <text class="submit-block-reason" v-else-if="!preview.canSubmit && preview.submitBlockReason">
            {{ preview.submitBlockReason }}
          </text>
          <text class="submit-sub" v-else>共 {{ preview.totalQuantity || 0 }} 件商品</text>
        </view>
        <view
          class="submit-btn"
          :class="{ disabled: submitDisabled }"
          @click="handleSubmit"
        >{{ submitting ? '提交中...' : (pendingRequest ? '重试提交订单' : '提交订单') }}</view>
      </view>
    </template>
    </template>

    <view class="safe-bottom" v-if="!preview || !preview.canSubmit || pendingRequest"></view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getOrderPreview, createOrder } from '@/api/order'
import { resolveResourceUrl, formatPrice } from '@/utils/mall'
import {
  buildPendingOrderDisplay,
  resolvePendingOrderDisplay,
  loadPendingOrderRequest,
  savePendingOrderRequest,
  clearPendingOrderRequest,
  resolvePendingOrderUserId,
  classifyOrderSubmitError,
  ORDER_SUBMIT_ERROR
} from '@/utils/order'

const userStore = useUserStore()
const loading = ref(true)
const loadError = ref(false)
const preview = ref(null)
const remark = ref('')
const submitting = ref(false)
const imageErrors = reactive({})
const clientRequestId = ref('')
const pendingRequest = ref(null)

let previousSignature = ''
let loadedOnce = false
let previewSeq = 0
// 当前页面内 pendingRequest 所属用户ID，用于账号切换时避免混用/误清其他账号的暂存
let pendingOwnerUserId = ''

const items = computed(() => (preview.value && preview.value.items) || [])

// 原请求展示内容（商品、金额、自提点、备注），重试时展示原请求内容而非当前购物车数据
const pendingDisplay = computed(() => resolvePendingOrderDisplay(pendingRequest.value) || { items: [] })
const pendingDisplayItems = computed(() => pendingDisplay.value.items || [])

const submitDisabled = computed(() => {
  if (submitting.value || loading.value) return true
  if (pendingRequest.value) return false
  return !preview.value || !preview.value.canSubmit
})

function generateRequestId() {
  return 'ORD' + Date.now() + Math.random().toString(36).slice(2, 10)
}

function currentUserId() {
  return resolvePendingOrderUserId(userStore)
}

function savePendingRequest(userId, data) {
  savePendingOrderRequest(userId, data)
}

function clearPendingForUser(userId, clientRequestId) {
  const uid = userId === undefined || userId === null ? '' : String(userId)
  const rid = clientRequestId === undefined || clientRequestId === null ? '' : String(clientRequestId)
  if (!uid || !rid) return false
  // 同时匹配 userId 与 clientRequestId：仅当本地暂存仍属于该订单请求时才删除，避免误清同一消费者新请求
  const removed = clearPendingOrderRequest(uid, rid)
  // 仅当页面内待确认请求仍属于该用户且同一请求ID时才清除内存状态
  if (currentUserId() === uid && pendingRequest.value && String(pendingRequest.value.clientRequestId || '') === rid) {
    pendingRequest.value = null
    pendingOwnerUserId = ''
  }
  return removed
}

/** 页面内当前待确认请求是否仍为指定请求（或页面已无待确认请求） */
function isCurrentPendingRequest(clientRequestId) {
  if (!pendingRequest.value) return true
  return String(pendingRequest.value.clientRequestId || '') === String(clientRequestId || '')
}

function restorePendingRequest() {
  const userId = currentUserId()
  if (!userId) return
  if (pendingRequest.value) {
    if (!pendingOwnerUserId || pendingOwnerUserId === userId) return
    // 页面内暂存属于旧账号：清除内存状态并按当前账号重新恢复
    pendingRequest.value = null
    pendingOwnerUserId = ''
  }
  const stored = loadPendingOrderRequest(userId)
  if (stored) {
    pendingRequest.value = stored
    pendingOwnerUserId = userId
    clientRequestId.value = stored.clientRequestId
    if (stored.payload && stored.payload.remark) {
      remark.value = stored.payload.remark
    }
  }
}

function buildSignature(data) {
  if (!data) return ''
  const point = data.pickupPoint ? data.pickupPoint.pickupPointId : ''
  const goods = (data.items || []).map(item =>
    [item.skuId, item.quantity, item.unitPriceCent, item.amountCent].join(':')
  ).join(',')
  return [point, data.pickupDate || '', goods, data.totalQuantity || 0, data.totalAmountCent || ''].join('|')
}

function specLine(item) {
  if (!item) return '默认'
  const spec = item.specText || '默认'
  return item.unitName ? spec + ' · ' + item.unitName : spec
}

function onImageError(skuId) {
  imageErrors[skuId] = true
}

const loadPreview = async (showLoading) => {
  const seq = ++previewSeq
  if (showLoading || !preview.value) {
    loading.value = true
  } else {
    // 已有数据时刷新也标记加载中，期间禁止提交，防止旧数据提交
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getOrderPreview()
    if (seq !== previewSeq) return
    const data = res || null
    const signature = buildSignature(data)
    if (!pendingRequest.value && loadedOnce && previousSignature && signature !== previousSignature) {
      // 自提点/商品/价格/日期发生变化后重新确认，使用新的请求标识
      clientRequestId.value = generateRequestId()
    }
    preview.value = data
    previousSignature = signature
    loadedOnce = true
  } catch (e) {
    if (seq !== previewSeq) return
    if (!preview.value) {
      loadError.value = true
    }
  } finally {
    if (seq === previewSeq) {
      loading.value = false
    }
  }
}

const buildPayloadFromPreview = () => {
  const data = preview.value
  const point = data.pickupPoint
  return {
    clientRequestId: clientRequestId.value,
    pickupPointId: point.pickupPointId,
    expectedPickupPointName: point.pointName || '',
    expectedPickupPointAddress: point.fullAddress || '',
    expectedPickupContactName: point.contactName || '',
    expectedPickupContactPhone: point.contactPhone || '',
    expectedPickupDate: data.pickupDate,
    expectedTotalQuantity: data.totalQuantity,
    expectedTotalAmountCent: String(data.totalAmountCent),
    remark: remark.value.trim() || undefined,
    items: items.value.map(item => ({
      skuId: item.skuId,
      quantity: item.quantity,
      expectedUnitPriceCent: String(item.unitPriceCent),
      expectedAmountCent: String(item.amountCent)
    }))
  }
}

const handleSubmit = async () => {
  if (submitting.value) return
  if (!pendingRequest.value && loading.value) return

  // 记录发起提交时的用户身份与会话标识：异步响应仅按该身份处理对应暂存，不影响其他/新账号
  const submitUserId = currentUserId()
  const submitIdentity = userStore.captureIdentity()
  if (!submitUserId || !submitIdentity.token) {
    uni.showToast({ title: '请先登录后提交订单', icon: 'none' })
    return
  }
  if (pendingRequest.value && pendingOwnerUserId && pendingOwnerUserId !== submitUserId) {
    pendingRequest.value = null
    pendingOwnerUserId = ''
    restorePendingRequest()
  }

  let requestId
  let payload
  if (pendingRequest.value) {
    // 存在未确认结果的原请求：沿用原请求标识及原始请求参数安全重试
    requestId = pendingRequest.value.clientRequestId
    payload = pendingRequest.value.payload
    if (!payload.expectedPickupPointName) {
      // 兼容旧暂存结构：补齐后按当前数据重新确认（仅按该请求ID精确清理）
      clearPendingForUser(submitUserId, requestId)
      clientRequestId.value = generateRequestId()
      uni.showToast({ title: '上次请求信息不完整，请重新确认后提交', icon: 'none' })
      loadPreview(false)
      return
    }
  } else {
    if (!preview.value || !preview.value.canSubmit) {
      uni.showToast({ title: (preview.value && preview.value.submitBlockReason) || '暂不可提交订单', icon: 'none' })
      return
    }
    const point = preview.value.pickupPoint
    if (!point || point.available !== true) {
      uni.showToast({ title: '请先选择有效自提点', icon: 'none' })
      return
    }
    if (items.value.length === 0) {
      uni.showToast({ title: '暂无可结算商品', icon: 'none' })
      return
    }
    requestId = clientRequestId.value
    payload = buildPayloadFromPreview()
    // 提交前暂存请求标识、原始参数及原请求展示快照：
    // 网络异常/服务端异常/登录失效时可安全重试，页面重载或从购物车/我的订单进入均可恢复原请求内容
    pendingRequest.value = {
      clientRequestId: requestId,
      payload,
      display: buildPendingOrderDisplay(preview.value, remark.value),
      createdAt: Date.now()
    }
    pendingOwnerUserId = submitUserId
    savePendingRequest(submitUserId, pendingRequest.value)
  }

  submitting.value = true
  try {
    const res = await createOrder({ ...payload, clientRequestId: requestId })
    const orderId = res && res.orderId
    if (!orderId) {
      throw new Error('订单创建结果异常')
    }
    // 订单已创建（或幂等返回原订单）：按发起请求时的 userId + clientRequestId 精确清理暂存，不误清新请求
    clearPendingForUser(submitUserId, requestId)
    // 旧账号的订单响应不得触发新账号页面跳转
    if (!userStore.isIdentityCurrent(submitIdentity) || currentUserId() !== submitUserId) {
      return
    }
    // 页面内若已存在同一消费者的新订单请求，不得因旧请求成功响应而跳转覆盖
    if (!isCurrentPendingRequest(requestId)) {
      uni.showToast({ title: '原请求已创建订单，请前往“我的订单”查看', icon: 'none' })
      return
    }
    uni.redirectTo({ url: '/pages/order/pay?orderId=' + orderId })
  } catch (e) {
    // 明确区分业务拒绝 / 需要重新确认 / 网络故障 / 结果未知 / 登录失效，避免普通业务异常被误判为待确认请求
    const errorCategory = classifyOrderSubmitError(e)
    const identitySame = userStore.isIdentityCurrent(submitIdentity) && currentUserId() === submitUserId
    const samePendingRequest = isCurrentPendingRequest(requestId)
    if (errorCategory === ORDER_SUBMIT_ERROR.UNAUTHORIZED) {
      // 登录失效：保留原请求标识与原始内容，request.js 已跳转登录页，重新登录后可从原入口恢复
      return
    }
    if (errorCategory === ORDER_SUBMIT_ERROR.CONFIRM_REQUIRED) {
      // 订单信息变化（价格/数量/自提点/提货日期/地址等）：服务端未创建订单，仅按 userId + clientRequestId 精确清理
      clearPendingForUser(submitUserId, requestId)
      if (!identitySame || !samePendingRequest) return
      clientRequestId.value = generateRequestId()
      uni.showModal({
        title: '订单信息已变化',
        content: (e && e.msg) || '商品价格、数量、自提点或提货日期已发生变化，请重新确认后提交',
        showCancel: false,
        success: () => {
          loadPreview(false)
        }
      })
    } else if (errorCategory === ORDER_SUBMIT_ERROR.ORDER_CONFLICT) {
      // 请求标识已关联已有订单：订单可能已创建，保留原暂存请求，不按明确未创建处理
      if (!identitySame || !samePendingRequest) return
      uni.showModal({
        title: '该请求已关联已有订单',
        content: '该提交请求已关联已创建的订单，请前往“我的订单”查看，勿重复提交；如确认订单已创建，可点击“放弃恢复该请求”。',
        showCancel: false
      })
    } else if (errorCategory === ORDER_SUBMIT_ERROR.BUSINESS_REJECTED) {
      // 明确业务拒绝（库存不足、商品失效、账号异常、参数/权限错误等）：服务端未创建订单，仅精确清理该请求暂存
      clearPendingForUser(submitUserId, requestId)
      if (!identitySame || !samePendingRequest) return
      clientRequestId.value = generateRequestId()
      uni.showToast({ title: (e && (e.msg || e.message)) || '订单提交失败，请稍后重试', icon: 'none' })
      loadPreview(false)
    } else if (errorCategory === ORDER_SUBMIT_ERROR.NETWORK_FAILURE) {
      // 网络故障：请求可能未到达服务端，保留原请求标识与原始内容，安全重试不会重复下单
      if (!identitySame || !samePendingRequest) return
      uni.showModal({
        title: '网络异常，订单未提交成功',
        content: '已保留本次请求标识与原始提交内容，请检查网络后点击“重试提交订单”，系统按请求标识幂等处理，不会重复下单。',
        showCancel: false
      })
    } else {
      // 结果未知（超时/HTTP 5xx/服务端异常/响应异常）：保留原请求标识与原始内容，安全重试，避免重复下单
      if (!identitySame || !samePendingRequest) return
      uni.showModal({
        title: '提交结果未确认',
        content: '已保留本次请求标识与原始提交内容，请点击“重试提交订单”安全重试，系统不会重复下单。',
        showCancel: false
      })
    }
  } finally {
    submitting.value = false
  }
}

const handleAbandonPending = () => {
  if (submitting.value || !pendingRequest.value) return
  // 记录确认弹窗打开时的身份、暂存所属用户与请求ID，弹窗确认期间身份或请求变化则不再清理/刷新
  const modalIdentity = userStore.captureIdentity()
  const modalUserId = currentUserId()
  const modalOwnerUserId = pendingOwnerUserId || modalUserId
  const modalRequestId = String(pendingRequest.value.clientRequestId || '')
  if (!modalUserId || !modalRequestId) return
  uni.showModal({
    title: '放弃恢复该请求',
    content: '放弃后仅移除本地待确认的请求记录，不会取消已创建的订单；如订单已创建，可在“我的订单”中查看。确定放弃吗？',
    success: (res) => {
      if (!res.confirm) return
      const identitySame = userStore.isIdentityCurrent(modalIdentity) && currentUserId() === modalUserId
      if (!identitySame) return
      // 仅当页面内待确认请求仍是打开弹窗时的同一请求时才清理与刷新
      if (!pendingRequest.value || String(pendingRequest.value.clientRequestId || '') !== modalRequestId) return
      clearPendingForUser(modalOwnerUserId, modalRequestId)
      clientRequestId.value = generateRequestId()
      loadPreview(true)
    }
  })
}

const goPickup = () => {
  if (pendingRequest.value || submitting.value) {
    uni.showToast({ title: '请先处理未确认的订单提交', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/pickup/index' })
}

const goBackCart = () => {
  if (pendingRequest.value) return
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/cart/index' })
  }
}

onLoad(() => {
  restorePendingRequest()
  if (!clientRequestId.value) {
    clientRequestId.value = generateRequestId()
  }
})

onShow(() => {
  restorePendingRequest()
  loadPreview(!loadedOnce)
})
</script>

<style scoped>
.confirm-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx calc(180rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.pending-card {
  background-color: #fdf6ec;
  border: 1rpx solid #f3dfc2;
  border-radius: 14rpx;
  padding: 18rpx 22rpx;
  margin-bottom: 20rpx;
}

.pending-title {
  display: block;
  font-size: 26rpx;
  font-weight: 600;
  color: #8a5a16;
  margin-bottom: 6rpx;
}

.pending-desc {
  font-size: 22rpx;
  color: #9a6a24;
  line-height: 1.6;
}

.pending-retry-btn {
  margin-top: 14rpx;
  display: inline-block;
  padding: 10rpx 28rpx;
  font-size: 24rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 28rpx;
}

.pending-remark {
  display: block;
  margin-top: 14rpx;
  font-size: 26rpx;
  color: #1f2d24;
  line-height: 1.6;
  word-break: break-all;
}

.abandon-area {
  margin-top: 24rpx;
  text-align: center;
}

.abandon-link {
  font-size: 24rpx;
  color: #84938a;
  text-decoration: underline;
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

.card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.card-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
}

.link-btn {
  font-size: 24rpx;
  color: #1f8a4c;
  padding: 6rpx 4rpx;
}

.pickup-name {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.4;
}

.pickup-address {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.5;
  margin-top: 8rpx;
}

.pickup-contact {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #84938a;
}

.contact-phone {
  color: #5c6b62;
}

.pickup-warning {
  margin-top: 16rpx;
  background-color: #fdeeee;
  border: 1rpx solid #f5d0cc;
  border-radius: 10rpx;
  padding: 14rpx 16rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.warning-text {
  font-size: 24rpx;
  color: #c0392b;
  line-height: 1.5;
  flex: 1;
}

.warning-btn {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding: 8rpx 22rpx;
  font-size: 24rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 28rpx;
}

.pickup-empty,
.empty-goods {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0;
}

.empty-text {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.5;
}

.date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.date-label {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
}

.date-value {
  font-size: 32rpx;
  font-weight: 700;
  color: #1f8a4c;
}

.date-tip {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #84938a;
}

.item-count {
  font-size: 24rpx;
  color: #84938a;
}

.goods-item {
  display: flex;
  align-items: stretch;
  padding: 18rpx 0;
  border-top: 1rpx solid #f0f4f1;
}

.goods-item:first-child {
  border-top: none;
  padding-top: 0;
}

.goods-cover-wrap {
  width: 148rpx;
  height: 148rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 148rpx;
  height: 148rpx;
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
  padding-left: 16rpx;
  display: flex;
  flex-direction: column;
}

.goods-name {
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

.goods-spec {
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.5;
  margin-top: 6rpx;
}

.goods-bottom {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10rpx;
}

.goods-price {
  font-size: 24rpx;
  color: #5c6b62;
}

.goods-amount {
  font-size: 28rpx;
  font-weight: 700;
  color: #e4562d;
}

.amount-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0;
}

.amount-label {
  font-size: 26rpx;
  color: #5c6b62;
}

.amount-value {
  font-size: 26rpx;
  color: #1f2d24;
}

.total-row {
  margin-top: 8rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f4f1;
}

.amount-total {
  font-size: 36rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.remark-input {
  width: 100%;
  min-height: 120rpx;
  margin-top: 16rpx;
  padding: 16rpx;
  box-sizing: border-box;
  font-size: 26rpx;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 10rpx;
  line-height: 1.6;
}

.remark-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: #9aa8a0;
  margin-top: 8rpx;
}

.submit-bar {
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

.submit-summary {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding-right: 16rpx;
}

.submit-amount-row {
  display: flex;
  align-items: baseline;
}

.submit-label {
  font-size: 24rpx;
  color: #5c6b62;
}

.submit-amount {
  font-size: 36rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.submit-sub {
  font-size: 20rpx;
  color: #84938a;
  margin-top: 2rpx;
}

.submit-block-reason {
  font-size: 20rpx;
  color: #c0392b;
  margin-top: 2rpx;
  line-height: 1.4;
}

.submit-btn {
  flex-shrink: 0;
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 48rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 40rpx;
}

.submit-btn.disabled {
  background-color: #b8cfc0;
}

.safe-bottom {
  height: 24rpx;
}
</style>
