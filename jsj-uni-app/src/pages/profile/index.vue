<template>
  <view class="profile-page">
    <!-- 未登录：明确登录入口，不展示任何历史用户资料 -->
    <view class="guest-card" v-if="!isLoggedIn">
      <view class="guest-logo">
        <text class="guest-logo-text">多</text>
      </view>
      <text class="guest-title">登录后管理你的多多买菜</text>
      <text class="guest-desc">查看订单进度、收藏好物与常用自提点，享受更完整的买菜体验</text>
      <view class="guest-btn" @click="goLogin">登录 / 注册</view>
      <text class="guest-tip">首次验证自动注册，无需单独设置密码</text>
    </view>

    <!-- 用户信息区域 -->
    <view class="user-card" v-else>
      <view class="user-main" @click="goEdit">
        <view class="avatar-wrap">
          <image
            v-if="avatarUrl && !avatarError"
            class="avatar-img"
            :src="avatarUrl"
            mode="aspectFill"
            @error="onAvatarError"
          />
          <view v-else class="avatar-placeholder">
            <text class="avatar-placeholder-text">{{ avatarText }}</text>
          </view>
        </view>
        <view class="user-info">
          <text class="user-name">{{ nickname }}</text>
          <text class="user-phone">{{ maskedPhone }}</text>
          <text class="user-bio" v-if="displayProfile.bio">{{ displayProfile.bio }}</text>
        </view>
        <text class="edit-entry">编辑资料 ›</text>
      </view>
      <view class="user-error" v-if="loadError" @click="loadProfile(true)">资料刷新失败，点击重试</view>
    </view>

    <!-- 我的订单区域 -->
    <view class="section-card" v-if="isLoggedIn">
      <view class="section-head">
        <text class="section-title">我的订单</text>
        <text class="section-more" @click="goOrders(null)">全部订单 ›</text>
      </view>
      <view class="order-grid">
        <view
          class="order-entry"
          v-for="item in orderEntries"
          :key="item.status"
          @click="goOrders(item.status)"
        >
          <view class="entry-icon">
            <text class="entry-icon-text">{{ item.icon }}</text>
          </view>
          <text class="entry-label">{{ item.label }}</text>
        </view>
      </view>
    </view>

    <!-- 我的服务区域 -->
    <view class="section-card">
      <view class="section-head">
        <text class="section-title">我的服务</text>
      </view>
      <view class="service-grid">
        <view
          class="service-entry"
          v-for="item in serviceEntries"
          :key="item.url"
          @click="goService(item.url)"
        >
          <view class="entry-icon light">
            <text class="entry-icon-text green">{{ item.icon }}</text>
          </view>
          <text class="entry-label">{{ item.label }}</text>
        </view>
      </view>
    </view>

    <!-- 账号操作区域 -->
    <view class="section-card account-card" v-if="isLoggedIn">
      <view class="account-head">
        <view class="account-status">
          <text class="account-status-dot"></text>
          <text class="account-status-text">当前已登录</text>
        </view>
        <text class="account-phone">{{ maskedPhone }}</text>
      </view>
      <view class="logout-btn" :class="{ disabled: loggingOut }" @click="handleLogout">
        {{ loggingOut ? '退出中...' : '退出登录' }}
      </view>
    </view>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { resolveResourceUrl } from '@/utils/mall'

const userStore = useUserStore()

const profile = ref(null)
const loading = ref(false)
const loadError = ref(false)
const avatarError = ref(false)
const loggingOut = ref(false)
let profileSeq = 0

const orderEntries = [
  { label: '待支付', status: 0, icon: '付' },
  { label: '待配送', status: 1, icon: '配' },
  { label: '配送中', status: 2, icon: '送' },
  { label: '待自提', status: 3, icon: '提' },
  { label: '已完成', status: 4, icon: '完' }
]

const serviceEntries = [
  { label: '我的购物车', icon: '购', url: '/pages/cart/index' },
  { label: '我的收藏', icon: '藏', url: '/pages/favorite/index' },
  { label: '常用自提点', icon: '点', url: '/pages/pickup/index' },
  { label: '我的评价', icon: '评', url: '/pages/review/my' },
  { label: '我的售后', icon: '售', url: '/pages/refund/list' },
  { label: '团长入驻', icon: '团', url: '/pages/leader-apply/index' },
  { label: '商城公告', icon: '告', url: '/pages/notice/index' }
]

const isLoggedIn = computed(() => userStore.isLoggedIn)
const displayProfile = computed(() => {
  const currentId = userStore.currentUserId
  const local = profile.value
  if (local && currentId && local.userId !== undefined && local.userId !== null && local.userId !== ''
    && String(local.userId) !== currentId) {
    return userStore.userInfo || {}
  }
  return local || userStore.userInfo || {}
})
const nickname = computed(() => displayProfile.value.nickname || '多多买菜用户')
const maskedPhone = computed(() => displayProfile.value.maskedPhone || '未绑定手机号')
const avatarUrl = computed(() => resolveResourceUrl(displayProfile.value.avatar || ''))
const avatarText = computed(() => (nickname.value || '用').slice(0, 1))

const onAvatarError = () => {
  avatarError.value = true
}

const loadProfile = async (showLoading = false) => {
  if (!userStore.isLoggedIn) {
    profileSeq++
    profile.value = null
    loading.value = false
    loadError.value = false
    return
  }
  const seq = ++profileSeq
  const identity = userStore.captureIdentity()
  if (showLoading && !profile.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await userStore.refreshProfile()
    if (seq !== profileSeq || !userStore.isIdentityCurrent(identity, res && res.userId)) return
    if (res) {
      profile.value = res
      avatarError.value = false
    }
  } catch (e) {
    if (e && e.stale) return
    if (seq === profileSeq && userStore.isIdentityCurrent(identity) && !profile.value) {
      loadError.value = true
    }
  } finally {
    if (seq === profileSeq) {
      loading.value = false
    }
  }
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

const goEdit = () => {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/profile/edit' })
}

const goOrders = (status) => {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  const url = status === null || status === undefined
    ? '/pages/order/list'
    : '/pages/order/list?status=' + status
  uni.navigateTo({ url })
}

const goService = (url) => {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  uni.navigateTo({ url })
}

const handleLogout = () => {
  if (loggingOut.value || userStore.loggingOut) return
  uni.showModal({
    title: '退出登录',
    content: '退出后将清除当前账号的登录状态与本地缓存，并断开消息连接',
    confirmText: '退出',
    success: (res) => {
      if (!res.confirm) return
      loggingOut.value = true
      profile.value = null
      Promise.resolve(userStore.logout()).finally(() => {
        loggingOut.value = false
      })
    }
  })
}

onShow(() => {
  loadProfile(true)
})

// 切换账号或退出登录时清除页面内旧用户资料，避免短暂展示其他账号信息
watch(() => userStore.token, () => {
  profileSeq++
  profile.value = null
  loading.value = false
  loadError.value = false
  avatarError.value = false
  if (userStore.isLoggedIn) {
    loadProfile(true)
  }
})

onPullDownRefresh(async () => {
  await loadProfile(false)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.profile-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.guest-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 64rpx 36rpx 56rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.guest-logo {
  width: 120rpx;
  height: 120rpx;
  border-radius: 36rpx;
  background-color: #22a05a;
  display: flex;
  align-items: center;
  justify-content: center;
}

.guest-logo-text {
  font-size: 56rpx;
  font-weight: 700;
  color: #ffffff;
  line-height: 1;
}

.guest-title {
  margin-top: 28rpx;
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2d24;
}

.guest-desc {
  margin-top: 14rpx;
  font-size: 26rpx;
  color: #6b7a70;
  line-height: 1.6;
  text-align: center;
}

.guest-btn {
  margin-top: 40rpx;
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 44rpx;
}

.guest-tip {
  margin-top: 20rpx;
  font-size: 22rpx;
  color: #9aa8a0;
}

.user-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
}

.user-main {
  display: flex;
  align-items: center;
}

.avatar-wrap {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  overflow: hidden;
  background-color: #e6f5ec;
  flex-shrink: 0;
}

.avatar-img {
  width: 120rpx;
  height: 120rpx;
  display: block;
}

.avatar-placeholder {
  width: 120rpx;
  height: 120rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-placeholder-text {
  font-size: 48rpx;
  font-weight: 700;
  color: #1f8a4c;
}

.user-info {
  flex: 1;
  min-width: 0;
  margin-left: 24rpx;
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2d24;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-phone {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #6b7a70;
}

.user-bio {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #9aa8a0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.edit-entry {
  flex-shrink: 0;
  margin-left: 12rpx;
  font-size: 24rpx;
  color: #1f8a4c;
}

.user-error {
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f4f1;
  font-size: 22rpx;
  color: #c0392b;
  text-align: center;
}

.section-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
}

.section-more {
  font-size: 24rpx;
  color: #84938a;
}

.order-grid {
  display: flex;
  justify-content: space-between;
}

.order-entry {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.entry-icon {
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;
  background-color: #f1f6f2;
  display: flex;
  align-items: center;
  justify-content: center;
}

.entry-icon.light {
  background-color: #e6f5ec;
}

.entry-icon-text {
  font-size: 30rpx;
  font-weight: 700;
  color: #2f3d34;
  line-height: 1;
}

.entry-icon-text.green {
  color: #1f8a4c;
}

.entry-label {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #2f3d34;
  text-align: center;
}

.service-grid {
  display: flex;
  flex-wrap: wrap;
}

.service-entry {
  width: 25%;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 28rpx;
}

.account-card {
  padding-bottom: 28rpx;
}

.account-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.account-status {
  display: flex;
  align-items: center;
}

.account-status-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background-color: #22a05a;
  margin-right: 10rpx;
}

.account-status-text {
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
}

.account-phone {
  font-size: 24rpx;
  color: #6b7a70;
}

.logout-btn {
  height: 80rpx;
  line-height: 80rpx;
  text-align: center;
  font-size: 28rpx;
  font-weight: 600;
  color: #c0392b;
  background-color: #ffffff;
  border: 1rpx solid #f0d6d2;
  border-radius: 40rpx;
}

.logout-btn.disabled {
  color: #c2ccc5;
  border-color: #e6efe8;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
