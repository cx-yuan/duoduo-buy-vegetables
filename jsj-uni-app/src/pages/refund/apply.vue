<template>
  <view class="refund-apply-page">
    <!-- 加载中 -->
    <view class="state-box" v-if="loading && !info">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 加载失败 -->
    <view class="state-box" v-else-if="loadError && !info">
      <text class="state-text">退款申请信息加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadInfo(true)">重新加载</view>
    </view>

    <template v-else-if="info">
      <!-- 不可申请提示 -->
      <view class="block-card" v-if="!info.canApply">
        <text class="block-title">暂不可申请退款</text>
        <text class="block-desc">{{ info.blockReason || '当前订单不满足退款申请条件' }}</text>
        <view class="state-btn" @click="goBack">返回订单</view>
      </view>

      <template v-else>
        <!-- 退款金额卡片 -->
        <view class="amount-card">
          <text class="amount-label">本次申请退款金额</text>
          <text class="amount-value">{{ formatPrice(info.refundableAmountCent) }}</text>
          <text class="amount-tip">整单全额退款，金额由系统按实付金额计算，不可修改</text>
          <view class="amount-line">
            <text class="amount-sub">订单实付 {{ formatPrice(info.paidAmountCent) }}</text>
            <text class="amount-sub">共 {{ info.totalQuantity || 0 }} 件商品</text>
          </view>
        </view>

        <!-- 订单商品 -->
        <view class="card">
          <view class="card-head">
            <text class="card-title">退款商品</text>
            <text class="item-count">{{ info.orderNo || '' }}</text>
          </view>
          <view class="goods-item" v-for="item in info.items || []" :key="item.id || item.skuId">
            <view class="goods-cover-wrap">
              <image v-if="item.imageUrl" class="goods-cover" :src="resolveResourceUrl(item.imageUrl)" mode="aspectFill" />
              <view v-else class="goods-cover placeholder"><text class="placeholder-text">暂无图片</text></view>
            </view>
            <view class="goods-info">
              <text class="goods-name">{{ item.spuName }}</text>
              <text class="goods-spec">{{ specLine(item) }}</text>
              <view class="goods-bottom">
                <text class="goods-price">{{ formatPrice(item.unitPriceCent) }} × {{ item.quantity }}</text>
                <text class="goods-amount">{{ formatPrice(item.amountCent) }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 退款原因 -->
        <view class="card">
          <text class="card-title">退款原因<text class="required">*</text></text>
          <view class="reason-chips">
            <view
              class="reason-chip"
              v-for="item in reasonOptions"
              :key="item"
              :class="{ active: item === reason.trim() }"
              @click="selectReason(item)"
            >{{ item }}</view>
          </view>
          <input
            class="reason-input"
            v-model="reason"
            maxlength="128"
            placeholder="请选择或填写退款原因（必填，最长128字符）"
            :disabled="submitting"
          />
          <text class="input-count">{{ reason.length }}/128</text>
        </view>

        <!-- 退款说明 -->
        <view class="card">
          <text class="card-title">退款说明</text>
          <textarea
            class="desc-input"
            v-model="description"
            maxlength="500"
            placeholder="选填，可补充具体情况说明（最长500字符）"
            auto-height
            :disabled="submitting"
          />
          <text class="input-count">{{ description.length }}/500</text>
        </view>

        <!-- 凭证图片 -->
        <view class="card">
          <view class="card-head">
            <text class="card-title">凭证图片</text>
            <text class="item-count">选填，最多3张，单张不超过5MB</text>
          </view>
          <view class="proof-grid">
            <view class="proof-item" v-for="(item, index) in proofImages" :key="item.key">
              <image class="proof-thumb" :src="item.localPath" mode="aspectFill" @click="previewLocal(index)" />
              <view class="proof-remove" v-if="!submitting" @click="removeProof(index)">×</view>
            </view>
            <view class="proof-add" v-if="proofImages.length < MAX_PROOF" @click="chooseImages">
              <text class="proof-add-plus">+</text>
              <text class="proof-add-text">{{ uploading ? '上传中...' : '上传凭证' }}</text>
            </view>
          </view>
          <text class="proof-tip">支持 jpg / jpeg / png / gif / bmp / webp 图片，凭证仅本人与平台管理员可查看</text>
        </view>

        <!-- 提交按钮 -->
        <view class="submit-area">
          <view
            class="submit-btn"
            :class="{ disabled: submitting || uploading }"
            @click="submitApply"
          >{{ submitting ? '提交中...' : '提交退款申请' }}</view>
          <text class="submit-tip">提交后订单状态不变，平台审核通过并完成退款后订单将变为已退款</text>
        </view>
      </template>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getRefundApplyInfo, applyRefund, uploadRefundProof } from '@/api/refund'
import { resolveResourceUrl, formatPrice } from '@/utils/mall'
import { REFUND_REASONS } from '@/utils/refund'

const MAX_PROOF = 3
const MAX_SIZE = 5 * 1024 * 1024

const orderId = ref('')
const info = ref(null)
const loading = ref(true)
const loadError = ref(false)
const loadedOnce = ref(false)

const reason = ref('')
const description = ref('')
const proofImages = ref([])
const uploading = ref(false)
const submitting = ref(false)
const reasonOptions = REFUND_REASONS

let proofKeySeq = 0

function specLine(item) {
  if (!item) return ''
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  if (item.unitName) parts.push(item.unitName)
  return parts.join(' · ') || '默认'
}

const loadInfo = async (showLoading) => {
  if (!orderId.value) {
    loading.value = false
    loadError.value = true
    return
  }
  if (showLoading || !info.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await getRefundApplyInfo(orderId.value)
    info.value = res || null
    if (!info.value) {
      loadError.value = true
    }
    loadedOnce.value = true
  } catch (e) {
    if (!info.value) {
      loadError.value = true
    }
  } finally {
    loading.value = false
  }
}

const selectReason = (value) => {
  if (submitting.value) return
  reason.value = value
}

const chooseImages = () => {
  if (uploading.value || submitting.value) return
  const remain = MAX_PROOF - proofImages.value.length
  if (remain <= 0) {
    uni.showToast({ title: '最多上传3张凭证图片', icon: 'none' })
    return
  }
  uni.chooseImage({
    count: remain,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (res) => {
      const files = (res.tempFiles || []).map((file, index) => ({
        path: file.path || (res.tempFilePaths || [])[index],
        size: file.size
      })).filter(file => !!file.path)
      if (files.length === 0) return
      uploading.value = true
      try {
        for (const file of files) {
          if (proofImages.value.length >= MAX_PROOF) break
          if (file.size && Number(file.size) > MAX_SIZE) {
            uni.showToast({ title: '单张凭证图片不能超过5MB', icon: 'none' })
            continue
          }
          try {
            const result = await uploadRefundProof(file.path)
            if (!result || !result.path) {
              throw new Error('上传结果异常')
            }
            proofImages.value.push({
              key: 'proof_' + (++proofKeySeq),
              localPath: file.path,
              path: result.path
            })
          } catch (e) {
            uni.showToast({ title: (e && e.msg) || '凭证上传失败，请重试', icon: 'none' })
          }
        }
      } finally {
        uploading.value = false
      }
    }
  })
}

const previewLocal = (index) => {
  const urls = proofImages.value.map(item => item.localPath)
  if (urls.length === 0) return
  uni.previewImage({ current: urls[index], urls })
}

const removeProof = (index) => {
  if (submitting.value) return
  proofImages.value.splice(index, 1)
}

const submitApply = async () => {
  if (submitting.value || uploading.value) return
  if (!info.value || !info.value.canApply) return
  const reasonText = (reason.value || '').trim()
  if (!reasonText) {
    uni.showToast({ title: '请选择或填写退款原因', icon: 'none' })
    return
  }
  if (reasonText.length > 128) {
    uni.showToast({ title: '退款原因不能超过128个字符', icon: 'none' })
    return
  }
  const descText = (description.value || '').trim()
  if (descText.length > 500) {
    uni.showToast({ title: '退款说明不能超过500个字符', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    const res = await applyRefund({
      orderId: orderId.value,
      reason: reasonText,
      description: descText || undefined,
      imageUrls: proofImages.value.map(item => item.path)
    })
    const refundId = res && res.refundId
    uni.showToast({ title: '退款申请已提交', icon: 'none' })
    if (refundId) {
      uni.redirectTo({ url: '/pages/refund/detail?refundId=' + refundId })
    } else {
      uni.redirectTo({ url: '/pages/refund/list' })
    }
  } catch (e) {
    uni.showToast({ title: (e && (e.msg || e.message)) || '退款申请提交失败，请稍后重试', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.redirectTo({ url: '/pages/order/list' })
  }
}

onLoad((options) => {
  orderId.value = options && options.orderId ? String(options.orderId) : ''
})

onShow(() => {
  loadInfo(!loadedOnce.value)
})
</script>

<style scoped>
.refund-apply-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 20rpx 24rpx calc(60rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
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

.block-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 60rpx 32rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.block-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.block-desc {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
  text-align: center;
}

.amount-card {
  background-color: #ffffff;
  border: 1rpx solid #bfe3cd;
  border-radius: 16rpx;
  padding: 30rpx 24rpx 24rpx;
  margin-bottom: 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.amount-label {
  font-size: 24rpx;
  color: #6b7a70;
}

.amount-value {
  margin-top: 10rpx;
  font-size: 56rpx;
  font-weight: 700;
  color: #e4562d;
  line-height: 1.2;
}

.amount-tip {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #84938a;
  line-height: 1.5;
  text-align: center;
}

.amount-line {
  margin-top: 16rpx;
  width: 100%;
  display: flex;
  justify-content: space-between;
  border-top: 1rpx solid #f0f4f1;
  padding-top: 14rpx;
}

.amount-sub {
  font-size: 24rpx;
  color: #5c6b62;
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
  margin-bottom: 14rpx;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
  margin-bottom: 14rpx;
}

.card-head .card-title {
  margin-bottom: 0;
}

.required {
  color: #e4562d;
  margin-left: 4rpx;
}

.item-count {
  font-size: 22rpx;
  color: #84938a;
}

.goods-item {
  display: flex;
  align-items: stretch;
  padding: 16rpx 0;
  border-top: 1rpx solid #f0f4f1;
}

.goods-item:first-child {
  border-top: none;
  padding-top: 0;
}

.goods-cover-wrap {
  width: 120rpx;
  height: 120rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.goods-cover {
  width: 120rpx;
  height: 120rpx;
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
  font-size: 26rpx;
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
  font-size: 22rpx;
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
  font-size: 26rpx;
  font-weight: 700;
  color: #e4562d;
}

.reason-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-bottom: 16rpx;
}

.reason-chip {
  padding: 10rpx 24rpx;
  font-size: 24rpx;
  color: #5c6b62;
  background-color: #f7f9f8;
  border: 1rpx solid #e6efe8;
  border-radius: 30rpx;
}

.reason-chip.active {
  color: #ffffff;
  background-color: #22a05a;
  border-color: #22a05a;
  font-weight: 600;
}

.reason-input {
  height: 76rpx;
  padding: 0 20rpx;
  font-size: 26rpx;
  color: #1f2d24;
  background-color: #f7f9f8;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  box-sizing: border-box;
}

.desc-input {
  width: 100%;
  min-height: 140rpx;
  padding: 16rpx 20rpx;
  font-size: 26rpx;
  color: #1f2d24;
  background-color: #f7f9f8;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  box-sizing: border-box;
  line-height: 1.6;
}

.input-count {
  display: block;
  margin-top: 8rpx;
  text-align: right;
  font-size: 20rpx;
  color: #9aa8a0;
}

.proof-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.proof-item {
  position: relative;
  width: 150rpx;
  height: 150rpx;
  border-radius: 12rpx;
  overflow: hidden;
  background-color: #f1f6f2;
}

.proof-thumb {
  width: 150rpx;
  height: 150rpx;
  display: block;
}

.proof-remove {
  position: absolute;
  top: 0;
  right: 0;
  width: 40rpx;
  height: 40rpx;
  line-height: 36rpx;
  text-align: center;
  font-size: 30rpx;
  color: #ffffff;
  background-color: rgba(0, 0, 0, 0.55);
  border-bottom-left-radius: 12rpx;
}

.proof-add {
  width: 150rpx;
  height: 150rpx;
  border: 1rpx dashed #b8d8c4;
  border-radius: 12rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background-color: #f7fcf9;
}

.proof-add-plus {
  font-size: 44rpx;
  color: #22a05a;
  line-height: 1;
}

.proof-add-text {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #5c6b62;
}

.proof-tip {
  display: block;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.5;
}

.submit-area {
  padding: 10rpx 0 24rpx;
}

.submit-btn {
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 44rpx;
}

.submit-btn.disabled {
  background-color: #a7d8bd;
}

.submit-tip {
  display: block;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #84938a;
  text-align: center;
  line-height: 1.5;
}

.safe-bottom {
  height: calc(20rpx + env(safe-area-inset-bottom));
}
</style>
