<template>
  <view class="login-page">
    <!-- 商城品牌区域 -->
    <view class="brand-area">
      <view class="brand-logo">
        <text class="brand-logo-text">多</text>
      </view>
      <text class="brand-title">多多买菜</text>
      <text class="brand-subtitle">新鲜好菜 · 社区自提</text>
      <view class="brand-tags">
        <text class="brand-tag">今日下单</text>
        <text class="brand-tag">次日自提</text>
        <text class="brand-tag">邻里共享</text>
      </view>
    </view>

    <!-- 登录表单卡片 -->
    <view class="login-card">
      <text class="card-title">手机号登录</text>
      <text class="card-desc">未注册的手机号验证通过后将自动创建账号</text>

      <view class="field">
        <text class="field-label">手机号</text>
        <input
          v-model="phone"
          type="number"
          maxlength="11"
          placeholder="请输入11位手机号"
          placeholder-class="field-placeholder"
          class="field-input"
          :disabled="loading"
          @input="onPhoneInput"
        />
      </view>

      <view class="field">
        <text class="field-label">验证码</text>
        <view class="code-row">
          <input
            v-model="code"
            type="number"
            maxlength="6"
            placeholder="请输入6位验证码"
            placeholder-class="field-placeholder"
            class="field-input code-input"
            :disabled="loading"
            @input="onCodeInput"
            @confirm="handleLogin"
          />
          <view
            class="code-btn"
            :class="{ disabled: !canSendCode }"
            @click="handleSendCode"
          >{{ codeButtonText }}</view>
        </view>
      </view>

      <view
        class="submit-btn"
        :class="{ disabled: loading || !canSubmit }"
        @click="handleLogin"
      >{{ loading ? '登录中...' : '登录 / 注册' }}</view>

      <view class="register-tip">
        <text class="register-tip-dot"></text>
        <text class="register-tip-text">首次验证自动注册，无需单独设置密码</text>
      </view>
    </view>

    <view class="guest-entry" @click="goHome">暂不登录，先逛逛商城 ›</view>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed, onUnmounted } from 'vue'
import { useUserStore } from '@/store/modules/user'
import { sendCode } from '@/api/auth'

const userStore = useUserStore()

const phone = ref('')
const code = ref('')
const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
let timer = null

const phoneValid = computed(() => /^1[3-9]\d{9}$/.test(phone.value))
const codeValid = computed(() => /^\d{6}$/.test(code.value))
const canSendCode = computed(() => phoneValid.value && countdown.value <= 0 && !sending.value)
const canSubmit = computed(() => phoneValid.value && codeValid.value)

const codeButtonText = computed(() => {
  if (countdown.value > 0) return countdown.value + 's 后重发'
  if (sending.value) return '发送中...'
  return '获取验证码'
})

const clearTimer = () => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

onUnmounted(() => {
  clearTimer()
})

const onPhoneInput = (e) => {
  const value = ((e && e.detail && e.detail.value) || phone.value || '').replace(/\D/g, '').slice(0, 11)
  phone.value = value
}

const onCodeInput = (e) => {
  const value = ((e && e.detail && e.detail.value) || code.value || '').replace(/\D/g, '').slice(0, 6)
  code.value = value
}

const startCountdown = () => {
  clearTimer()
  countdown.value = 60
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      countdown.value = 0
      clearTimer()
    }
  }, 1000)
}

const handleSendCode = async () => {
  if (sending.value || countdown.value > 0) return
  if (!phoneValid.value) {
    uni.showToast({ title: '请输入正确的11位手机号', icon: 'none' })
    return
  }
  sending.value = true
  try {
    await sendCode(phone.value)
    uni.showToast({ title: '验证码已发送，请注意查收', icon: 'none' })
    startCountdown()
  } catch (e) {
    // 业务错误与网络异常已由 request.js 统一提示
  } finally {
    sending.value = false
  }
}

const handleLogin = async () => {
  if (loading.value) return
  if (!phoneValid.value) {
    uni.showToast({ title: '请输入正确的11位手机号', icon: 'none' })
    return
  }
  if (!codeValid.value) {
    uni.showToast({ title: '请输入6位数字验证码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const res = await userStore.login(phone.value, code.value)
    // 并发登录/期间退出导致旧登录响应失效时不跳转
    if (!res || !res.token) {
      uni.showToast({ title: '登录状态已变化，请重试', icon: 'none' })
      return
    }
    uni.reLaunch({ url: '/pages/index/index' })
  } catch (e) {
    // 验证码错误、账号禁用等业务提示与网络异常已由 request.js 统一提示
  } finally {
    loading.value = false
  }
}

const goHome = () => {
  uni.reLaunch({ url: '/pages/index/index' })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 64rpx 40rpx 0;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.brand-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 48rpx 0 56rpx;
}

.brand-logo {
  width: 136rpx;
  height: 136rpx;
  border-radius: 40rpx;
  background-color: #22a05a;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12rpx 28rpx rgba(34, 160, 90, 0.22);
}

.brand-logo-text {
  font-size: 64rpx;
  font-weight: 700;
  color: #ffffff;
  line-height: 1;
}

.brand-title {
  margin-top: 28rpx;
  font-size: 48rpx;
  font-weight: 700;
  color: #1f2d24;
  letter-spacing: 4rpx;
  line-height: 1.2;
}

.brand-subtitle {
  margin-top: 12rpx;
  font-size: 26rpx;
  color: #6b7a70;
  letter-spacing: 2rpx;
}

.brand-tags {
  margin-top: 28rpx;
  display: flex;
  gap: 16rpx;
}

.brand-tag {
  padding: 8rpx 22rpx;
  font-size: 22rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  border-radius: 24rpx;
  line-height: 1.4;
}

.login-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 24rpx;
  padding: 40rpx 32rpx 36rpx;
  box-shadow: 0 10rpx 30rpx rgba(31, 45, 36, 0.04);
}

.card-title {
  display: block;
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2d24;
  line-height: 1.3;
}

.card-desc {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.5;
}

.field {
  margin-top: 32rpx;
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #2f3d34;
}

.field-input {
  height: 88rpx;
  padding: 0 24rpx;
  font-size: 30rpx;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 14rpx;
  box-sizing: border-box;
}

.field-placeholder {
  color: #a5b2aa;
  font-size: 28rpx;
}

.code-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.code-input {
  flex: 1;
  min-width: 0;
}

.code-btn {
  flex-shrink: 0;
  width: 210rpx;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 26rpx;
  font-weight: 600;
  color: #1f8a4c;
  background-color: #e6f5ec;
  border-radius: 14rpx;
}

.code-btn.disabled {
  color: #9aa8a0;
  background-color: #f1f6f2;
}

.submit-btn {
  margin-top: 44rpx;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 32rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 44rpx;
}

.submit-btn.disabled {
  background-color: #b8cfc0;
}

.register-tip {
  margin-top: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.register-tip-dot {
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background-color: #22a05a;
  margin-right: 10rpx;
}

.register-tip-text {
  font-size: 22rpx;
  color: #84938a;
}

.guest-entry {
  margin-top: 36rpx;
  text-align: center;
  font-size: 26rpx;
  color: #6b7a70;
  padding: 12rpx 0;
}

.safe-bottom {
  height: calc(40rpx + env(safe-area-inset-bottom));
}
</style>
