<template>
  <view class="pickup-page">
    <!-- 当前已选 -->
    <view class="current-card" v-if="current">
      <view class="current-head">
        <text class="current-label">当前自提点</text>
        <text class="current-tag" v-if="current.available === false">已停用</text>
        <text class="current-tag selected" v-else>使用中</text>
      </view>
      <text class="current-name">{{ current.pointName }}</text>
      <text class="current-address">{{ current.fullAddress }}</text>
      <view class="current-notice" v-if="current.available === false">
        当前自提点已停用，请重新选择自提点
      </view>
    </view>
    <view class="current-card empty" v-else>
      <text class="current-label">当前未选择自提点</text>
      <text class="current-address">请从下方列表选择常用自提点</text>
    </view>

    <!-- 搜索 -->
    <view class="search-bar">
      <input
        class="search-input"
        v-model="keyword"
        placeholder="搜索自提点名称 / 地区 / 地址"
        confirm-type="search"
        @confirm="loadList"
      />
      <view class="search-btn" @click="loadList">搜索</view>
    </view>

    <!-- 列表 -->
    <view class="list">
      <view class="empty-tip" v-if="!loading && list.length === 0">暂无可选的自提点</view>
      <view
        class="pickup-card"
        v-for="item in list"
        :key="item.pickupPointId"
        :class="{ active: item.selected }"
        @click="handleSelect(item)"
      >
        <view class="card-main">
          <view class="card-title-row">
            <text class="card-name">{{ item.pointName }}</text>
            <text class="card-selected" v-if="item.selected">已选</text>
          </view>
          <text class="card-address">{{ item.fullAddress }}</text>
          <view class="card-meta">
            <text class="meta-item">联系人：{{ item.contactName || '—' }}</text>
            <text class="meta-item">电话：{{ item.contactPhone || '—' }}</text>
          </view>
          <text class="card-meta" v-if="item.businessHours">营业时间：{{ item.businessHours }}</text>
        </view>
        <view class="card-action">
          <view class="select-btn" :class="{ disabled: item.selected }" @click.stop="handleSelect(item)">
            {{ item.selected ? '当前' : '选择' }}
          </view>
        </view>
      </view>
    </view>

    <view class="loading-tip" v-if="loading">加载中...</view>
    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listPickupPoints, getCurrentPickupPoint, selectPickupPoint } from '@/api/pickup'

const keyword = ref('')
const list = ref([])
const current = ref(null)
const loading = ref(false)
const selecting = ref(false)

const loadCurrent = async () => {
  try {
    const res = await getCurrentPickupPoint()
    current.value = res || null
  } catch (e) {
    // 请求异常已由 request.js 统一提示
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await listPickupPoints(keyword.value.trim())
    list.value = res || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

const handleSelect = async (item) => {
  if (selecting.value || item.selected) return
  selecting.value = true
  try {
    // 服务端会再次校验自提点是否可用，并仅保存当前登录用户的常用自提点
    const res = await selectPickupPoint(item.pickupPointId)
    current.value = res || null
    uni.showToast({ title: '已选择自提点', icon: 'none' })
    setTimeout(() => {
      const pages = getCurrentPages()
      if (pages && pages.length > 1) {
        uni.navigateBack()
      } else {
        uni.reLaunch({ url: '/pages/index/index' })
      }
    }, 400)
  } catch (e) {
    // 自提点不可用等业务提示已由 request.js 弹出
    loadCurrent()
    loadList()
  } finally {
    selecting.value = false
  }
}

onShow(() => {
  loadCurrent()
  loadList()
})
</script>

<style scoped>
.pickup-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.current-card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  border: 1rpx solid #e6efe8;
}

.current-card.empty {
  border-style: dashed;
}

.current-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.current-label {
  font-size: 26rpx;
  color: #6b7a70;
}

.current-tag {
  font-size: 22rpx;
  color: #d9534f;
  background-color: #fdeeee;
  padding: 4rpx 14rpx;
  border-radius: 20rpx;
}

.current-tag.selected {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.current-name {
  display: block;
  font-size: 34rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 8rpx;
}

.current-address {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.5;
}

.current-notice {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #c0392b;
  background-color: #fdf0ee;
  padding: 12rpx 16rpx;
  border-radius: 8rpx;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 24rpx;
}

.search-input {
  flex: 1;
  height: 80rpx;
  background-color: #ffffff;
  border-radius: 12rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #1f2d24;
  border: 1rpx solid #e6efe8;
}

.search-btn {
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 32rpx;
  background-color: #22a05a;
  color: #ffffff;
  font-size: 28rpx;
  border-radius: 12rpx;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.empty-tip {
  text-align: center;
  font-size: 26rpx;
  color: #9aa8a0;
  padding: 80rpx 0;
}

.pickup-card {
  display: flex;
  align-items: center;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  border: 2rpx solid transparent;
}

.pickup-card.active {
  border-color: #22a05a;
  background-color: #f4fbf6;
}

.card-main {
  flex: 1;
  min-width: 0;
}

.card-title-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 8rpx;
}

.card-name {
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-selected {
  font-size: 22rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  padding: 2rpx 12rpx;
  border-radius: 20rpx;
  flex-shrink: 0;
}

.card-address {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.5;
  margin-bottom: 8rpx;
}

.card-meta {
  display: block;
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.6;
}

.meta-item {
  margin-right: 24rpx;
}

.card-action {
  margin-left: 20rpx;
  flex-shrink: 0;
}

.select-btn {
  min-width: 112rpx;
  height: 64rpx;
  line-height: 64rpx;
  text-align: center;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 32rpx;
  padding: 0 12rpx;
}

.select-btn.disabled {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.loading-tip {
  text-align: center;
  font-size: 24rpx;
  color: #9aa8a0;
  padding: 24rpx 0;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
