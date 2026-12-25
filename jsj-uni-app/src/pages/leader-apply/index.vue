<template>
  <view class="leader-apply-page">
    <!-- 加载中 -->
    <view class="state-box" v-if="loading">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 加载失败 -->
    <view class="state-box" v-else-if="loadError">
      <text class="state-text">加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadData">重新加载</view>
    </view>

    <template v-else>
      <!-- 待审核：展示审核进度，不提供重复申请入口 -->
      <view class="status-card pending" v-if="blockingStatus === 0">
        <view class="status-head">
          <text class="status-title">申请审核中</text>
          <text class="status-tag pending">待审核</text>
        </view>
        <text class="status-desc">平台正在审核您的入驻申请，请耐心等待，审核期间无需重复提交。</text>
        <view class="progress">
          <view class="progress-item done">
            <view class="progress-dot"></view>
            <text class="progress-label">提交申请</text>
          </view>
          <view class="progress-line active"></view>
          <view class="progress-item active">
            <view class="progress-dot"></view>
            <text class="progress-label">平台审核</text>
          </view>
          <view class="progress-line"></view>
          <view class="progress-item">
            <view class="progress-dot"></view>
            <text class="progress-label">审核结果</text>
          </view>
        </view>
      </view>

      <!-- 已通过：展示关联自提点及本人团长后台登录账号 -->
      <view class="status-card approved" v-else-if="blockingStatus === 1 && approvedApplication">
        <view class="status-head">
          <text class="status-title">入驻申请已通过</text>
          <text class="status-tag approved">已通过</text>
        </view>
        <text class="status-desc">您已成为社区团长，可使用下方后台登录账号登录团长中心管理自提点。</text>

        <view class="info-block">
          <text class="info-block-title">团长后台登录账号</text>
          <view class="info-row">
            <text class="info-label">登录账号</text>
            <text class="info-value strong">{{ approvedApplication.approvedLeaderUserName || '—' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">团长姓名</text>
            <text class="info-value">{{ approvedApplication.approvedLeaderName || approvedApplication.applicantName || '—' }}</text>
          </view>
          <text class="info-tip">初始密码由平台管理员通过安全方式告知，系统不会在页面展示。</text>
        </view>

        <view class="info-block">
          <text class="info-block-title">关联自提点</text>
          <view class="info-row">
            <text class="info-label">自提点名称</text>
            <text class="info-value strong">{{ approvedApplication.approvedPointName || approvedApplication.pointName || '—' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">自提点编码</text>
            <text class="info-value">{{ approvedApplication.approvedPointCode || '—' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">自提点地址</text>
            <text class="info-value">{{ approvedApplication.approvedPointFullAddress || fullAddress(approvedApplication) }}</text>
          </view>
          <view class="info-row" v-if="approvedApplication.approvedContactName">
            <text class="info-label">联系人</text>
            <text class="info-value">{{ approvedApplication.approvedContactName }} {{ approvedApplication.approvedContactPhone || '' }}</text>
          </view>
          <view class="info-row" v-if="approvedApplication.approvedBusinessHours">
            <text class="info-label">营业时间</text>
            <text class="info-value">{{ approvedApplication.approvedBusinessHours }}</text>
          </view>
          <view class="info-row" v-if="approvedApplication.approvedPointStatus !== undefined && approvedApplication.approvedPointStatus !== null">
            <text class="info-label">自提点状态</text>
            <text class="info-value">{{ approvedApplication.approvedPointStatus === 1 ? '启用中' : '已停用' }}</text>
          </view>
        </view>
      </view>

      <!-- 已拒绝：展示真实拒绝原因及重新申请入口 -->
      <view class="status-card rejected" v-else-if="lastRejected">
        <view class="status-head">
          <text class="status-title">入驻申请未通过</text>
          <text class="status-tag rejected">已拒绝</text>
        </view>
        <view class="reject-reason">
          <text class="reject-reason-label">拒绝原因</text>
          <text class="reject-reason-text">{{ lastRejected.auditRemark || '平台未填写拒绝原因' }}</text>
          <text class="reject-reason-time" v-if="lastRejected.auditTime">审核时间：{{ lastRejected.auditTime }}</text>
        </view>
        <text class="status-desc">您可以根据拒绝原因修改申请资料后重新提交申请。</text>
        <view class="primary-btn" @click="goForm">重新申请</view>
      </view>

      <!-- 未申请过 -->
      <view class="status-card intro" v-else>
        <text class="intro-title">申请成为社区团长</text>
        <text class="intro-desc">提交申请并通过平台审核后，您将拥有自己的社区自提点与团长后台账号，可管理自提点信息并处理后续提货业务。</text>
        <view class="intro-steps">
          <text class="intro-step">1. 填写申请人及拟经营自提点信息</text>
          <text class="intro-step">2. 平台审核（待审核期间不可重复提交）</text>
          <text class="intro-step">3. 审核通过后开通团长账号与自提点</text>
        </view>
        <view class="primary-btn" @click="goForm">立即申请</view>
      </view>

      <!-- 申请记录（保留历次申请，支持查看详情） -->
      <view class="section" v-if="applications.length > 0">
        <view class="section-head">
          <text class="section-title">申请记录</text>
          <text class="section-count">共 {{ applications.length }} 条</text>
        </view>
        <view
          class="record-card"
          v-for="item in applications"
          :key="item.id"
          @click="goDetail(item)"
        >
          <view class="record-main">
            <view class="record-title-row">
              <text class="record-name">{{ item.pointName }}</text>
              <text class="record-status" :class="statusClass(item.auditStatus)">{{ statusText(item.auditStatus) }}</text>
            </view>
            <text class="record-line">申请时间：{{ item.createTime || '—' }}</text>
            <text class="record-line" v-if="item.auditTime">审核时间：{{ item.auditTime }}</text>
            <text class="record-line reject" v-if="item.auditStatus === 2 && item.auditRemark">拒绝原因：{{ item.auditRemark }}</text>
          </view>
          <text class="record-arrow">›</text>
        </view>
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyLeaderApplications } from '@/api/leaderApply'

const loading = ref(true)
const loadError = ref(false)
const overview = ref({ canApply: false, blockingStatus: null, applications: [] })

const applications = computed(() => overview.value.applications || [])
const blockingStatus = computed(() => overview.value.blockingStatus)
const approvedApplication = computed(() => applications.value.find(item => item.auditStatus === 1) || null)
const lastRejected = computed(() => {
  if (overview.value.blockingStatus !== null && overview.value.blockingStatus !== undefined) return null
  const latest = applications.value[0]
  return latest && latest.auditStatus === 2 ? latest : null
})

const loadData = async () => {
  loading.value = true
  loadError.value = false
  try {
    const res = await getMyLeaderApplications()
    overview.value = res || { canApply: false, blockingStatus: null, applications: [] }
  } catch (e) {
    // 请求异常（含 401）已由 request.js 统一提示
    loadError.value = true
  } finally {
    loading.value = false
  }
}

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

const fullAddress = (item) => {
  if (!item) return '—'
  return (item.province || '') + (item.city || '') + (item.district || '') + (item.address || '') || '—'
}

const goForm = () => {
  uni.navigateTo({ url: '/pages/leader-apply/form' })
}

const goDetail = (item) => {
  uni.navigateTo({ url: '/pages/leader-apply/detail?id=' + item.id })
}

onShow(() => {
  loadData()
})
</script>

<style scoped>
.leader-apply-page {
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

.status-card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 24rpx;
  border: 1rpx solid #e6efe8;
}

.status-card.pending {
  border-top: 6rpx solid #e6a23c;
}

.status-card.approved {
  border-top: 6rpx solid #22a05a;
}

.status-card.rejected {
  border-top: 6rpx solid #d9534f;
}

.status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14rpx;
}

.status-title {
  font-size: 34rpx;
  font-weight: 600;
  color: #1f2d24;
}

.status-tag {
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  flex-shrink: 0;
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

.status-desc {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.6;
}

.progress {
  display: flex;
  align-items: center;
  margin-top: 32rpx;
  padding: 0 8rpx;
}

.progress-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 120rpx;
  flex-shrink: 0;
}

.progress-dot {
  width: 22rpx;
  height: 22rpx;
  border-radius: 50%;
  background-color: #d9e2dc;
  margin-bottom: 10rpx;
}

.progress-label {
  font-size: 22rpx;
  color: #9aa8a0;
}

.progress-item.done .progress-dot,
.progress-item.active .progress-dot {
  background-color: #22a05a;
}

.progress-item.done .progress-label,
.progress-item.active .progress-label {
  color: #1f8a4c;
  font-weight: 600;
}

.progress-line {
  flex: 1;
  height: 4rpx;
  background-color: #d9e2dc;
  margin-bottom: 32rpx;
}

.progress-line.active {
  background-color: #22a05a;
}

.info-block {
  margin-top: 24rpx;
  background-color: #f7faf8;
  border-radius: 12rpx;
  padding: 20rpx;
}

.info-block-title {
  display: block;
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.info-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 8rpx;
}

.info-label {
  flex-shrink: 0;
  width: 150rpx;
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

.info-tip {
  display: block;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.6;
  margin-top: 8rpx;
}

.reject-reason {
  background-color: #fdf3f2;
  border-radius: 12rpx;
  padding: 20rpx;
  margin-bottom: 16rpx;
}

.reject-reason-label {
  display: block;
  font-size: 24rpx;
  color: #b05a52;
  margin-bottom: 8rpx;
}

.reject-reason-text {
  display: block;
  font-size: 28rpx;
  color: #7d2b22;
  line-height: 1.6;
  word-break: break-all;
}

.reject-reason-time {
  display: block;
  font-size: 22rpx;
  color: #b05a52;
  margin-top: 10rpx;
}

.intro-title {
  display: block;
  font-size: 34rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 14rpx;
}

.intro-desc {
  display: block;
  font-size: 26rpx;
  color: #5c6b62;
  line-height: 1.7;
}

.intro-steps {
  margin: 20rpx 0 4rpx;
  padding: 18rpx 20rpx;
  background-color: #f7faf8;
  border-radius: 12rpx;
}

.intro-step {
  display: block;
  font-size: 24rpx;
  color: #5c6b62;
  line-height: 1.9;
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

.section {
  margin-top: 8rpx;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
  padding: 0 4rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
}

.section-count {
  font-size: 24rpx;
  color: #84938a;
}

.record-card {
  display: flex;
  align-items: center;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 18rpx;
  border: 1rpx solid #e6efe8;
}

.record-main {
  flex: 1;
  min-width: 0;
}

.record-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.record-name {
  flex: 1;
  min-width: 0;
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2d24;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 12rpx;
}

.record-status {
  flex-shrink: 0;
  font-size: 22rpx;
  padding: 2rpx 14rpx;
  border-radius: 20rpx;
}

.record-status.pending {
  color: #b88230;
  background-color: #fdf6ec;
}

.record-status.approved {
  color: #1f8a4c;
  background-color: #e6f5ec;
}

.record-status.rejected {
  color: #c0392b;
  background-color: #fdeeee;
}

.record-line {
  display: block;
  font-size: 24rpx;
  color: #84938a;
  line-height: 1.7;
}

.record-line.reject {
  color: #b05a52;
  word-break: break-all;
}

.record-arrow {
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
