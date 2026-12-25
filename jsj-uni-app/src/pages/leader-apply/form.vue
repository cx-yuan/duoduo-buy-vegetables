<template>
  <view class="apply-form-page">
    <!-- 资格预检中 -->
    <view class="state-box" v-if="checking">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 已有待审核或已通过申请：不提供重复提交 -->
    <view class="state-box" v-else-if="blocked">
      <view class="block-card">
        <text class="block-title">{{ blockTitle }}</text>
        <text class="block-desc">{{ blockDesc }}</text>
        <view class="primary-btn" @click="goMine">查看我的申请</view>
      </view>
    </view>

    <template v-else>
      <view class="form-section">
        <text class="section-title">申请人信息</text>
        <view class="form-item">
          <text class="form-label">申请人姓名 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.applicantName"
            placeholder="请输入真实姓名"
            maxlength="64"
            :disabled="submitting"
          />
        </view>
        <view class="form-item">
          <text class="form-label">联系电话 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.phone"
            type="number"
            placeholder="请输入11位手机号"
            maxlength="11"
            :disabled="submitting"
          />
        </view>
      </view>

      <view class="form-section">
        <text class="section-title">拟经营自提点</text>
        <view class="form-item">
          <text class="form-label">自提点名称 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.pointName"
            placeholder="如：幸福里社区自提点"
            maxlength="128"
            :disabled="submitting"
          />
        </view>
        <view class="form-item">
          <text class="form-label">所在省份 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.province"
            placeholder="如：广东省"
            maxlength="64"
            :disabled="submitting"
          />
        </view>
        <view class="form-item">
          <text class="form-label">所在城市 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.city"
            placeholder="如：深圳市"
            maxlength="64"
            :disabled="submitting"
          />
        </view>
        <view class="form-item">
          <text class="form-label">所在区县 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.district"
            placeholder="如：南山区"
            maxlength="64"
            :disabled="submitting"
          />
        </view>
        <view class="form-item">
          <text class="form-label">详细地址 <text class="required">*</text></text>
          <input
            class="form-input"
            v-model="form.address"
            placeholder="请输入自提点详细地址（街道、门牌号）"
            maxlength="255"
            :disabled="submitting"
          />
        </view>
      </view>

      <view class="form-section">
        <text class="section-title">补充说明</text>
        <view class="form-item">
          <text class="form-label">申请说明（选填）</text>
          <textarea
            class="form-textarea"
            v-model="form.applyRemark"
            placeholder="可补充经营时间、场地情况等，便于平台审核"
            maxlength="500"
            auto-height
            :disabled="submitting"
          />
          <text class="textarea-count">{{ form.applyRemark.length }}/500</text>
        </view>
        <text class="form-tip">提交后申请将进入平台审核，审核期间不可重复提交；审核通过后平台将为您创建团长后台账号及自提点。</text>
      </view>

      <view class="submit-area">
        <button
          class="submit-btn"
          :loading="submitting"
          :disabled="submitting"
          @click="handleSubmit"
        >{{ submitting ? '提交中...' : '提交申请' }}</button>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyLeaderApplications, submitLeaderApplication } from '@/api/leaderApply'

const checking = ref(true)
const blocked = ref(false)
const blockTitle = ref('暂不可提交申请')
const blockDesc = ref('')
const submitting = ref(false)

const form = reactive({
  applicantName: '',
  phone: '',
  pointName: '',
  province: '',
  city: '',
  district: '',
  address: '',
  applyRemark: ''
})

const phonePattern = /^1[3-9]\d{9}$/

const checkApplyStatus = async () => {
  checking.value = true
  try {
    const res = await getMyLeaderApplications()
    const status = res ? res.blockingStatus : null
    if (status === 0) {
      blocked.value = true
      blockTitle.value = '您已有待审核的入驻申请'
      blockDesc.value = '平台正在审核您的申请，审核期间无需重复提交，请耐心等待审核结果。'
    } else if (status === 1) {
      blocked.value = true
      blockTitle.value = '您已成为社区团长'
      blockDesc.value = '您已有审核通过的入驻申请，无需重复申请，可在「我的申请」中查看关联自提点及后台登录账号。'
    } else {
      blocked.value = false
    }
  } catch (e) {
    // 请求异常已由 request.js 统一提示；校验失败时仍允许填写，由服务端最终校验
    blocked.value = false
  } finally {
    checking.value = false
  }
}

const validate = () => {
  const applicantName = form.applicantName.trim()
  const phone = form.phone.trim()
  const pointName = form.pointName.trim()
  const province = form.province.trim()
  const city = form.city.trim()
  const district = form.district.trim()
  const address = form.address.trim()
  const applyRemark = form.applyRemark.trim()
  if (!applicantName) return '请输入申请人姓名'
  if (applicantName.length > 64) return '申请人姓名不能超过64个字符'
  if (!phonePattern.test(phone)) return '请输入正确的11位手机号'
  if (!pointName) return '请输入拟经营自提点名称'
  if (pointName.length > 128) return '自提点名称不能超过128个字符'
  if (!province || !city || !district) return '请完整填写省、市、区县'
  if (province.length > 64 || city.length > 64 || district.length > 64) return '省、市、区县长度不能超过64个字符'
  if (!address) return '请输入自提点详细地址'
  if (address.length > 255) return '详细地址不能超过255个字符'
  if (applyRemark.length > 500) return '申请说明不能超过500个字符'
  return ''
}

const handleSubmit = async () => {
  if (submitting.value) return
  const error = validate()
  if (error) {
    uni.showToast({ title: error, icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await submitLeaderApplication({
      applicantName: form.applicantName.trim(),
      phone: form.phone.trim(),
      pointName: form.pointName.trim(),
      province: form.province.trim(),
      city: form.city.trim(),
      district: form.district.trim(),
      address: form.address.trim(),
      applyRemark: form.applyRemark.trim()
    })
    uni.showToast({ title: '申请已提交', icon: 'success' })
    setTimeout(() => {
      const pages = getCurrentPages()
      if (pages && pages.length > 1) {
        uni.navigateBack()
      } else {
        uni.redirectTo({ url: '/pages/leader-apply/index' })
      }
    }, 500)
  } catch (e) {
    // 业务错误（如已存在待审核申请、账号禁用等）已由 request.js 提示
  } finally {
    submitting.value = false
  }
}

const goMine = () => {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.redirectTo({ url: '/pages/leader-apply/index' })
  }
}

onShow(() => {
  checkApplyStatus()
})
</script>

<style scoped>
.apply-form-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 120rpx 0;
}

.state-text {
  font-size: 28rpx;
  color: #84938a;
}

.block-card {
  width: 100%;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 36rpx 28rpx;
  border: 1rpx solid #e6efe8;
  box-sizing: border-box;
}

.block-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 14rpx;
}

.block-desc {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.7;
}

.form-section {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx 24rpx 8rpx;
  margin-bottom: 24rpx;
  border: 1rpx solid #e6efe8;
}

.section-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 16rpx;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
}

.form-item {
  margin-bottom: 24rpx;
}

.form-label {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  margin-bottom: 10rpx;
}

.required {
  color: #d9534f;
}

.form-input {
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 20rpx;
  font-size: 28rpx;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  box-sizing: border-box;
}

.form-textarea {
  width: 100%;
  min-height: 160rpx;
  padding: 16rpx 20rpx;
  font-size: 28rpx;
  line-height: 1.6;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 12rpx;
  box-sizing: border-box;
}

.textarea-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: #9aa8a0;
  margin-top: 8rpx;
}

.form-tip {
  display: block;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.7;
  margin-bottom: 16rpx;
}

.submit-area {
  padding: 8rpx 0 16rpx;
}

.submit-btn {
  height: 88rpx;
  line-height: 88rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 44rpx;
  border: none;
}

.submit-btn::after {
  border: none;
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

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
