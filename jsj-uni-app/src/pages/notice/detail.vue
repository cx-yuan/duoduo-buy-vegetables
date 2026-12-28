<template>
  <view class="notice-detail-page">
    <view class="state-box" v-if="loading">
      <text class="state-text">加载中...</text>
    </view>

    <view class="state-box" v-else-if="loadError || !detail">
      <text class="state-text">{{ errorText || '公告不存在或已下线' }}</text>
      <view class="state-btn" @click="goBack">返回</view>
    </view>

    <view v-else class="notice-detail-card">
      <text class="notice-title">{{ detail.noticeTitle }}</text>
      <view class="notice-meta">
        <text class="notice-type">商城公告</text>
        <text class="notice-time">{{ detail.createTime || '' }}</text>
      </view>
      <view class="notice-divider"></view>
      <view class="notice-content" v-if="noticeContent">
        <rich-text :nodes="noticeContent" />
      </view>
      <view class="notice-empty" v-else>暂无公告内容</view>
    </view>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getMallNoticeDetail } from '@/api/mall'
import { normalizeRichTextImages } from '@/utils/mall'

const noticeId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const errorText = ref('')
// 富文本内容：后端已净化并规范为相对路径，消费者端按 resourceUrl 解析图片地址
const noticeContent = computed(() => normalizeRichTextImages((detail.value && detail.value.noticeContent) || ''))

const loadDetail = async () => {
  if (!noticeId.value) {
    loading.value = false
    loadError.value = true
    errorText.value = '缺少公告ID'
    return
  }
  loading.value = true
  loadError.value = false
  try {
    const res = await getMallNoticeDetail(noticeId.value)
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
      errorText.value = '公告不存在或已下线'
    }
  } catch (e) {
    // 公告已关闭、非商城公告或不存在等业务提示已由 request.js 弹出
    loadError.value = true
    errorText.value = (e && e.msg) || '公告不存在或已下线'
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/index/index' })
  }
}

onLoad((options) => {
  noticeId.value = options && options.id ? options.id : ''
  loadDetail()
})
</script>

<style scoped>
.notice-detail-page {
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

.notice-detail-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 16rpx;
  padding: 28rpx 24rpx;
}

.notice-title {
  display: block;
  font-size: 36rpx;
  font-weight: 600;
  color: #1f2d24;
  line-height: 1.5;
  word-break: break-all;
}

.notice-meta {
  display: flex;
  align-items: center;
  margin-top: 16rpx;
}

.notice-type {
  font-size: 22rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  padding: 2rpx 12rpx;
  border-radius: 8rpx;
  margin-right: 14rpx;
}

.notice-time {
  font-size: 24rpx;
  color: #9aa8a0;
}

.notice-divider {
  height: 1rpx;
  background-color: #eef3ef;
  margin: 20rpx 0;
}

.notice-content {
  font-size: 28rpx;
  line-height: 1.8;
  color: #2f3d34;
  word-break: break-word;
}

.notice-empty {
  font-size: 26rpx;
  color: #9aa8a0;
  text-align: center;
  padding: 40rpx 0;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
