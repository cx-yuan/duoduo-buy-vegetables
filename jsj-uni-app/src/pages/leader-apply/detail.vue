<template>
  <view class="detail-page">
    <view class="state-box" v-if="loading">
      <text class="state-text">加载中...</text>
    </view>

    <view class="state-box" v-else-if="loadError || !detail">
      <text class="state-text">{{ errorText || '申请记录不存在' }}</text>
      <view class="state-btn" @click="goBack">返回我的申请</view>
    </view>

    <template v-else>
      <!-- 状态与审核信息 -->
      <view class="status-card">
        <view class="status-head">
          <text class="status-title">{{ detail.pointName }}</text>
          <text class="status-tag" :class="statusClass(detail.auditStatus)">{{ statusText(detail.auditStatus) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">申请时间</text>
          <text class="info-value">{{ detail.createTime || '—' }}</text>
        </view>
        <view class="info-row" v-if="detail.auditTime">
          <text class="info-label">审核时间</text>
          <text class="info-value">{{ detail.auditTime }}</text>
        </view>
        <view class="info-row" v-if="detail.auditRemark">
          <text class="info-label">{{ detail.auditStatus === 2 ? '拒绝原因' : '审核意见' }}</text>
          <text class="info-value" :class="{ reject: detail.auditStatus === 2 }">{{ detail.auditRemark }}</text>
        </view>
        <view class="status-notice pending" v-if="detail.auditStatus === 0">申请正在审核中，请耐心等待审核结果，无需重复提交。</view>
      </view>

      <!-- 申请信息 -->
      <view class="card">
        <text class="card-title">申请信息</text>
        <view class="info-row">
          <text class="info-label">申请人</text>
          <text class="info-value">{{ detail.applicantName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">联系电话</text>
          <text class="info-value">{{ detail.phone || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">拟经营自提点</text>
          <text class="info-value">{{ detail.pointName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">所在地区</text>
          <text class="info-value">{{ regionText }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">详细地址</text>
          <text class="info-value">{{ detail.address || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">申请说明</text>
          <text class="info-value">{{ detail.applyRemark || '—' }}</text>
        </view>
      </view>

      <!-- 审核通过后关联信息 -->
      <view class="card" v-if="detail.auditStatus === 1">
        <text class="card-title">团长与自提点</text>
        <view class="info-row">
          <text class="info-label">团长姓名</text>
          <text class="info-value">{{ detail.approvedLeaderName || detail.applicantName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">后台登录账号</text>
          <text class="info-value strong">{{ detail.approvedLeaderUserName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提点编码</text>
          <text class="info-value">{{ detail.approvedPointCode || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提点名称</text>
          <text class="info-value">{{ detail.approvedPointName || detail.pointName || '—' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">自提点地址</text>
          <text class="info-value">{{ detail.approvedPointFullAddress || regionText + (detail.address || '') }}</text>
        </view>
        <view class="info-row" v-if="detail.approvedContactName">
          <text class="info-label">联系人</text>
          <text class="info-value">{{ detail.approvedContactName }} {{ detail.approvedContactPhone || '' }}</text>
        </view>
        <view class="info-row" v-if="detail.approvedBusinessHours">
          <text class="info-label">营业时间</text>
          <text class="info-value">{{ detail.approvedBusinessHours }}</text>
        </view>
        <view class="info-row" v-if="detail.approvedPointStatus !== undefined && detail.approvedPointStatus !== null">
          <text class="info-label">自提点状态</text>
          <text class="info-value">{{ detail.approvedPointStatus === 1 ? '启用中' : '已停用' }}</text>
        </view>
        <text class="info-tip">初始密码由平台管理员通过安全方式告知，系统不会在页面展示。</text>
      </view>

      <view class="back-btn" @click="goBack">返回我的申请</view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getMyLeaderApplicationDetail } from '@/api/leaderApply'

const detailId = ref('')
const detail = ref(null)
const loading = ref(true)
const loadError = ref(false)
const errorText = ref('')

const regionText = computed(() => {
  if (!detail.value) return '—'
  const text = (detail.value.province || '') + (detail.value.city || '') + (detail.value.district || '')
  return text || '—'
})

const statusText = (status) => {
  if (status === 0) return '待审核'
  if (status === 1) return '已通过'
  if (status === 2) return '已拒绝'
  return '未知状态'
}

const statusClass = (status) => {
  if (status === 0) return 'pending'
  if (status === 1) return 'approved'
  if (status === 2) return 'rejected'
  return ''
}

const loadDetail = async () => {
  if (!detailId.value) {
    loading.value = false
    loadError.value = true
    errorText.value = '缺少申请记录ID'
    return
  }
  loading.value = true
  loadError.value = false
  try {
    const res = await getMyLeaderApplicationDetail(detailId.value)
    detail.value = res || null
    if (!detail.value) {
      loadError.value = true
      errorText.value = '申请记录不存在'
    }
  } catch (e) {
    // 业务错误（记录不存在或不属于当前用户）已由 request.js 提示
    loadError.value = true
    errorText.value = (e && e.msg) || '申请记录不存在'
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.redirectTo({ url: '/pages/leader-apply/index' })
  }
}

onLoad((options) => {
  detailId.value = options && options.id ? options.id : ''
  loadDetail()
})
</script>

<style scoped>
.detail-page {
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

.status-card,
.card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  border: 1rpx solid #e6efe8;
}

.status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.status-title {
  flex: 1;
  min-width: 0;
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-right: 12rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-tag {
  flex-shrink: 0;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
}

.status-tag.pending {
  color: #b88230;
  background-color: #fdf6ec;
}

.status-tag.approved {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.status-tag.rejected {
  color: #c0392b;
  background-color: #fdeeee;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 16rpx;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
}

.info-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 12rpx;
}

.info-label {
  flex-shrink: 0;
  width: 168rpx;
  font-size: 25rpx;
  color: #84938a;
  line-height: 1.6;
}

.info-value {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #2f3d34;
  line-height: 1.6;
  word-break: break-all;
}

.info-value.strong {
  font-weight: 600;
  color: #1f2d24;
}

.info-value.reject {
  color: #b05a52;
}

.status-notice {
  margin-top: 8rpx;
  font-size: 24rpx;
  line-height: 1.6;
  padding: 12rpx 16rpx;
  border-radius: 8rpx;
}

.status-notice.pending {
  color: #b88230;
  background-color: #fdf6ec;
}

.info-tip {
  display: block;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.6;
  margin-top: 8rpx;
}

.back-btn {
  margin: 8rpx 0 16rpx;
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  font-size: 28rpx;
  color: #1f8a4c;
  background-color: #e6f5ec;
  border-radius: 42rpx;
}

.safe-bottom {
  height: calc(32rpx + env(safe-area-inset-bottom));
}
</style>
