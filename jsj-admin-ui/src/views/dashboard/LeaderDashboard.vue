<template>
  <div class="dashboard-page leader-dashboard">
    <div class="dashboard-header">
      <div class="header-main">
        <h2 class="dashboard-title">社区自提工作台</h2>
        <p class="dashboard-sub" v-if="data">
          当前团长：{{ data.leaderName || '—' }}
          <span class="sub-dot">·</span>
          联系电话：{{ data.phone || '—' }}
          <span class="sub-dot">·</span>
          今日核销统计日期：{{ data.todayVerifyDate || data.statDate }}（{{ data.timezone }}）
          <span class="sub-dot">·</span>
          待办与累计指标为当前实时数据
          <span class="sub-dot">·</span>
          数据更新于 {{ data.updateTime || '—' }}
        </p>
        <p class="dashboard-sub" v-else>仅展示当前登录团长所属自提点的配送、自提订单与核销数据</p>
      </div>
      <el-button type="primary" plain :loading="loading" icon="Refresh" @click="loadData">刷新数据</el-button>
    </div>

    <el-alert
      v-if="errorMsg"
      :title="errorMsg"
      type="error"
      show-icon
      :closable="false"
      class="dashboard-alert"
    >
      <template #default>
        <el-button size="small" type="primary" plain @click="loadData">重新加载</el-button>
      </template>
    </el-alert>

    <div v-if="loading && !data" class="dashboard-loading" v-loading="true" element-loading-text="正在加载团长工作台数据..."></div>

    <template v-if="data">
      <!-- 未关联自提点：正常展示空状态 -->
      <el-card v-if="!pickupPoints.length" shadow="never" class="empty-card">
        <el-empty description="当前团长暂未关联自提点，暂无可展示的工作台数据">
          <template #extra>
            <el-button type="primary" plain @click="go('/user/profile')">查看个人中心</el-button>
          </template>
        </el-empty>
      </el-card>

      <template v-else>
        <!-- 所属自提点信息 -->
        <el-card shadow="never" class="panel-card point-card">
          <template #header>
            <div class="panel-header">
              <div class="panel-header-main">
                <span class="panel-title">所属自提点</span>
                <span class="panel-desc">共 {{ pickupPoints.length }} 个自提点，以下数据均限定本人所属自提点</span>
              </div>
            </div>
          </template>
          <div class="point-list">
            <div v-for="point in pickupPoints" :key="String(point.id)" class="point-item">
              <div class="point-main">
                <div class="point-title-row">
                  <span class="point-name">{{ point.pointName || '未命名自提点' }}</span>
                  <el-tag :type="point.status === 1 ? 'success' : 'info'" size="small">
                    {{ point.status === 1 ? '启用中' : '已停用' }}
                  </el-tag>
                </div>
                <span class="point-address">{{ point.fullAddress || '—' }}</span>
                <span class="point-code" v-if="point.pointCode">自提点编码：{{ point.pointCode }}</span>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 核心指标 -->
        <el-row :gutter="16" class="metric-row">
          <el-col v-for="card in metricCards" :key="card.key" :xs="24" :sm="12" :lg="6">
            <div class="metric-card" :class="['tone-' + card.tone, { clickable: !!card.path }]" @click="card.path && go(card.path)">
              <div class="metric-head">
                <span class="metric-label">{{ card.label }}</span>
                <el-icon class="metric-icon"><component :is="card.icon" /></el-icon>
              </div>
              <div class="metric-value" :class="{ warning: card.warning }">{{ card.value }}</div>
              <div class="metric-sub">{{ card.sub }}</div>
              <div class="metric-breakdown" v-if="card.key === 'pendingPickup'">
                <span class="breakdown-item available">可直接核销 {{ data.pendingPickupAvailableCount ?? 0 }} 单</span>
                <span class="breakdown-item blocked" v-if="(data.pendingPickupBlockedCount || 0) > 0">
                  退款处理中暂不可核销 {{ data.pendingPickupBlockedCount }} 单
                </span>
              </div>
            </div>
          </el-col>
        </el-row>

        <el-alert
          v-if="(data.pendingPickupBlockedCount || 0) > 0"
          type="warning"
          show-icon
          :closable="false"
          class="dashboard-alert"
          :title="`当前有 ${data.pendingPickupBlockedCount} 笔待自提订单存在进行中的退款申请，暂不可核销，请先处理售后再核销。`"
        />

        <!-- 快捷入口 -->
        <el-card shadow="never" class="panel-card quick-card">
          <template #header>
            <div class="panel-header">
              <div class="panel-header-main">
                <span class="panel-title">快捷操作</span>
                <span class="panel-desc">进入已有业务页面处理日常收货、核销与售后</span>
              </div>
            </div>
          </template>
          <div class="quick-grid">
            <div v-for="item in quickEntries" :key="item.key" class="quick-item" @click="go(item.path)">
              <div class="quick-icon">
                <el-icon><component :is="item.icon" /></el-icon>
              </div>
              <div class="quick-main">
                <span class="quick-label">{{ item.label }}</span>
                <span class="quick-desc">{{ item.desc }}</span>
              </div>
              <el-icon class="quick-arrow"><ArrowRight /></el-icon>
            </div>
          </div>
        </el-card>
      </template>
    </template>
  </div>
</template>

<script setup lang="ts" name="LeaderDashboard">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import {
  Van,
  List,
  Checked,
  CircleCheck,
  Warning,
  Money,
  User,
  ArrowRight
} from '@element-plus/icons-vue'
import { getLeaderDashboard } from '@/api/dd/dashboard'
import type { LeaderDashboardVo, LeaderDashboardPointVo } from '@/types/api/dd/dashboard'

const router = useRouter()

const data = ref<LeaderDashboardVo | null>(null)
const loading = ref<boolean>(false)
const errorMsg = ref<string>('')
let requestSeq = 0
let unmounted = false

const pickupPoints = computed<LeaderDashboardPointVo[]>(() => (data.value && data.value.pickupPoints) || [])

const metricCards = computed(() => {
  const d = data.value
  if (!d) return []
  const blocked = d.pendingPickupBlockedCount || 0
  return [
    {
      key: 'pendingReceive',
      label: '当前待收货批次',
      value: d.pendingReceiveBatchCount ?? 0,
      sub: '配送中且尚未确认收货的批次（当前实时）',
      tone: 'green',
      icon: Van,
      path: '/leader-center/delivery?status=1',
      warning: (d.pendingReceiveBatchCount || 0) > 0
    },
    {
      key: 'pendingPickup',
      label: '当前待自提订单',
      value: d.pendingPickupOrderCount ?? 0,
      sub: '待自提且已支付（当前实时，可直接核销不含退款处理中订单）',
      tone: blocked > 0 ? 'orange' : 'blue',
      icon: List,
      path: '/leader-center/order?orderStatus=3',
      warning: false
    },
    {
      key: 'completed',
      label: '累计已完成订单',
      value: d.completedOrderCount ?? 0,
      sub: '历史累计已提货核销完成的订单',
      tone: 'slate',
      icon: Checked,
      path: '/leader-center/order?orderStatus=4',
      warning: false
    },
    {
      key: 'todayVerified',
      label: '今日实际核销',
      value: d.todayVerifiedCount ?? 0,
      sub: `统计日期 ${d.todayVerifyDate || '—'} · 来源真实核销记录`,
      tone: 'teal',
      icon: CircleCheck,
      path: '/leader-center/verify?tab=log',
      warning: false
    }
  ]
})

const quickEntries = [
  { key: 'delivery', label: '配送收货', desc: '查看配送批次并确认收货', icon: Van, path: '/leader-center/delivery' },
  { key: 'order', label: '自提订单', desc: '查看本人自提点待自提及已完成订单', icon: List, path: '/leader-center/order' },
  { key: 'verify', label: '提货核销', desc: '按提货码查询并核销待自提订单', icon: Checked, path: '/leader-center/verify' },
  { key: 'feedback', label: '配送异常反馈', desc: '提交配送异常并查看历史反馈', icon: Warning, path: '/leader-center/feedback' },
  { key: 'refund', label: '售后记录', desc: '查看本人自提点售后记录（只读）', icon: Money, path: '/leader-center/refund' },
  { key: 'profile', label: '个人中心', desc: '查看团长资料、修改头像与密码', icon: User, path: '/user/profile' }
]

async function loadData() {
  const seq = ++requestSeq
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await getLeaderDashboard()
    if (unmounted || seq !== requestSeq) return
    const payload = res && res.data ? res.data : null
    if (!payload) {
      data.value = null
      errorMsg.value = '暂无可展示的工作台数据'
      return
    }
    data.value = payload
  } catch (e: any) {
    if (unmounted || seq !== requestSeq) return
    errorMsg.value = (e && (e.msg || e.message)) || '工作台数据加载失败，请稍后重试'
    if (!data.value) {
      data.value = null
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
    }
  }
}

function go(path: string) {
  if (!path) return
  router.push(path)
}

onMounted(() => {
  loadData()
})

onBeforeUnmount(() => {
  unmounted = true
  requestSeq += 1
})
</script>

<style scoped>
.leader-dashboard {
  --dash-primary: #22a05a;
  --dash-border: #e6efe8;
  --dash-bg: #f5f7f5;
  --dash-text: #1f2d24;
  --dash-sub: #84938a;
}

.dashboard-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.header-main {
  min-width: 0;
}

.dashboard-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--dash-text);
  line-height: 1.3;
}

.dashboard-sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--dash-sub);
  line-height: 1.6;
  word-break: break-word;
}

.sub-dot {
  margin: 0 6px;
  color: #c2ccc5;
}

.dashboard-alert {
  margin-bottom: 16px;
}

.dashboard-loading {
  min-height: 280px;
  background-color: #ffffff;
  border: 1px solid var(--dash-border);
  border-radius: 10px;
}

.empty-card {
  border: 1px solid var(--dash-border);
  border-radius: 10px;
}

.panel-card {
  border: 1px solid var(--dash-border);
  border-radius: 10px;
  margin-bottom: 16px;
}

.panel-card :deep(.el-card__header) {
  padding: 14px 18px;
  border-bottom: 1px solid #f0f4f1;
}

.panel-card :deep(.el-card__body) {
  padding: 16px 18px;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-header-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--dash-text);
  line-height: 1.4;
}

.panel-desc {
  margin-top: 2px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.5;
}

.point-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.point-item {
  flex: 1 1 320px;
  min-width: 0;
  padding: 14px 16px;
  background-color: #f7faf8;
  border: 1px solid #e6efe8;
  border-radius: 8px;
}

.point-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.point-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.point-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--dash-text);
}

.point-address {
  font-size: 13px;
  color: #5c6b62;
  line-height: 1.5;
  word-break: break-all;
}

.point-code {
  font-size: 12px;
  color: var(--dash-sub);
}

.metric-row {
  margin-bottom: 0;
}

.metric-card {
  background-color: #ffffff;
  border: 1px solid var(--dash-border);
  border-top: 3px solid var(--dash-primary);
  border-radius: 10px;
  padding: 18px 20px;
  margin-bottom: 16px;
  box-sizing: border-box;
}

.metric-card.clickable {
  cursor: pointer;
  transition: box-shadow 0.15s, border-color 0.15s;
}

.metric-card.clickable:hover {
  box-shadow: 0 4px 12px rgba(31, 45, 36, 0.06);
}

.metric-card.tone-orange {
  border-top-color: #e6a23c;
}

.metric-card.tone-blue {
  border-top-color: #409eff;
}

.metric-card.tone-slate {
  border-top-color: #909399;
}

.metric-card.tone-teal {
  border-top-color: #36b3a8;
}

.metric-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.metric-label {
  font-size: 14px;
  color: #5c6b62;
}

.metric-icon {
  font-size: 20px;
  color: #9aa8a0;
}

.metric-value {
  margin-top: 10px;
  font-size: 28px;
  font-weight: 700;
  color: var(--dash-text);
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.metric-value.warning {
  color: #e6a23c;
}

.metric-sub {
  margin-top: 8px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.5;
}

.metric-breakdown {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #e6efe8;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.breakdown-item {
  font-size: 12px;
  line-height: 1.5;
}

.breakdown-item.available {
  color: #1f8a4c;
}

.breakdown-item.blocked {
  color: #c07a1a;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background-color: #f7faf8;
  border: 1px solid #e6efe8;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.15s, background-color 0.15s;
}

.quick-item:hover {
  border-color: #b8dcc6;
  background-color: #f1f8f3;
}

.quick-icon {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background-color: #e6f5ec;
  color: #1f8a4c;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.quick-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.quick-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--dash-text);
  line-height: 1.4;
}

.quick-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-arrow {
  flex-shrink: 0;
  color: #b8c5bc;
}

@media (max-width: 1200px) {
  .quick-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .dashboard-header {
    flex-direction: column;
    align-items: stretch;
  }

  .quick-grid {
    grid-template-columns: 1fr;
  }
}
</style>
