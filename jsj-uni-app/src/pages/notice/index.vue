<template>
  <view class="notice-list-page">
    <view class="state-box" v-if="loading && list.length === 0">
      <text class="state-text">加载中...</text>
    </view>

    <view class="state-box" v-else-if="loadError && list.length === 0">
      <text class="state-text">加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadList">重新加载</view>
    </view>

    <view class="state-box" v-else-if="list.length === 0">
      <text class="state-text">暂无商城公告</text>
    </view>

    <view v-else class="notice-list">
      <view class="notice-item" v-for="item in list" :key="item.noticeId" @click="goDetail(item)">
        <view class="notice-item-main">
          <text class="notice-item-title">{{ item.noticeTitle }}</text>
          <text class="notice-item-date">{{ item.createTime || '' }}</text>
        </view>
        <text class="notice-arrow">›</text>
      </view>
    </view>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listMallNotices } from '@/api/mall'

const list = ref([])
const loading = ref(true)
const loadError = ref(false)

const loadList = async () => {
  loading.value = true
  loadError.value = false
  try {
    const res = await listMallNotices()
    list.value = res || []
  } catch (e) {
    // 请求异常已由 request.js 统一提示
    loadError.value = true
  } finally {
    loading.value = false
  }
}

const goDetail = (item) => {
  uni.navigateTo({ url: '/pages/notice/detail?id=' + item.noticeId })
}

onShow(() => {
  loadList()
})
</script>

<style scoped>
.notice-list-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 160rpx 0;
}

.state-text {
  font-size: 28rpx;
  color: #84938a;
}

.state-btn {
  margin-top: 28rpx;
  padding: 16rpx 48rpx;
  font-size: 28rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 40rpx;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.notice-item {
  display: flex;
  align-items: center;
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 24rpx;
}

.notice-item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.notice-item-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.5;
  word-break: break-all;
}

.notice-item-date {
  font-size: 22rpx;
  color: #9aa8a0;
  margin-top: 10rpx;
}

.notice-arrow {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 36rpx;
  color: #b8c5bc;
  line-height: 1;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
