<template>
  <view class="container">
    <view class="header">
      <text class="title">首页</text>
      <text class="subtitle" v-if="userStore.isLoggedIn">你好，{{ userStore.nickname || '用户' }}</text>
    </view>

    <!-- 当前自提点展示及切换入口 -->
    <view class="pickup-entry" v-if="userStore.isLoggedIn" @click="goPickup">
      <view class="pickup-info">
        <text class="pickup-label">当前自提点</text>
        <text class="pickup-name" v-if="currentPickup">{{ currentPickup.pointName }}</text>
        <text class="pickup-name empty" v-else>未选择自提点</text>
        <text class="pickup-address" v-if="currentPickup">{{ currentPickup.fullAddress }}</text>
        <text class="pickup-warning" v-if="currentPickup && currentPickup.available === false">当前自提点已停用，请重新选择</text>
      </view>
      <text class="pickup-switch">{{ currentPickup ? '切换' : '选择' }}</text>
    </view>

    <!-- 申请成为团长入口 -->
    <view class="leader-entry" v-if="userStore.isLoggedIn" @click="goLeaderApply">
      <view class="leader-entry-info">
        <text class="leader-entry-title">申请成为团长</text>
        <text class="leader-entry-desc">开设社区自提点，平台审核通过后即可使用团长后台</text>
      </view>
      <text class="leader-entry-arrow">›</text>
    </view>

    <view class="content">
      <text class="placeholder">业务页面由 Generator 生成</text>
    </view>

    <button v-if="!userStore.isLoggedIn" class="login-btn" @click="goLogin">去登录</button>
    <button v-else class="logout-btn" @click="handleLogout">退出登录</button>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { getCurrentPickupPoint } from '@/api/pickup'

const userStore = useUserStore()
const currentPickup = ref(null)

const loadCurrentPickup = async () => {
  if (!userStore.isLoggedIn) {
    currentPickup.value = null
    return
  }
  try {
    const res = await getCurrentPickupPoint()
    currentPickup.value = res || null
  } catch (e) {
    // 请求异常已由 request.js 统一提示（401 会跳转登录页）
  }
}

const goPickup = () => {
  uni.navigateTo({ url: '/pages/pickup/index' })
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

onShow(() => {
  loadCurrentPickup()
})
</script>

<style scoped>
.container {
  padding: 40rpx;
}
.header {
  margin-bottom: 40rpx;
}
.title {
  font-size: 48rpx;
  font-weight: bold;
  display: block;
  margin-bottom: 16rpx;
}
.subtitle {
  font-size: 28rpx;
  color: #999;
}
.pickup-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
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
.content {
  padding: 80rpx 0;
  text-align: center;
}
.placeholder {
  font-size: 28rpx;
  color: #ccc;
}
.login-btn {
  margin-top: 60rpx;
  background-color: #22a05a;
  color: #fff;
}
.logout-btn {
  margin-top: 60rpx;
  background-color: #f5f5f5;
  color: #666;
}
</style>
