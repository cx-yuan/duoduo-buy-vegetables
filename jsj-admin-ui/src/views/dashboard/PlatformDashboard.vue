<template>
  <div class="dashboard-page platform-dashboard">
    <div class="dashboard-header">
      <div class="header-main">
        <h2 class="dashboard-title">平台运营工作台</h2>
        <p class="dashboard-sub">
          <template v-if="data">
            今日统计日期：{{ data.statDate }} 自然日（{{ data.timezone }}，{{ data.statStartTime }} ~ {{ data.statEndTime }}）
            <span class="sub-dot">·</span>
            销售/订单指标为今日统计，待办与商品/库存概况为当前实时数据
            <span class="sub-dot">·</span>
            数据更新于 {{ data.updateTime || '—' }}
          </template>
          <template v-else>今日销售、订单统计与当前待办、商品、库存概况</template>
        </p>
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

    <div v-if="loading && !data" class="dashboard-loading" v-loading="true" element-loading-text="正在加载平台工作台数据..."></div>

    <template v-if="data">
      <!-- 第一行：核心指标 -->
      <el-row :gutter="16" class="metric-row">
        <el-col v-for="card in coreCards" :key="card.key" :xs="24" :sm="12" :lg="6">
          <div class="metric-card" :class="'tone-' + card.tone">
            <div class="metric-head">
              <span class="metric-label">{{ card.label }}</span>
              <el-icon class="metric-icon"><component :is="card.icon" /></el-icon>
            </div>
            <div class="metric-value" :class="{ negative: card.negative }">{{ card.value }}</div>
            <div class="metric-sub">{{ card.sub }}</div>
          </div>
        </el-col>
      </el-row>

      <!-- 第二行：销售趋势 + 运营待办 -->
      <el-row :gutter="16" class="middle-row">
        <el-col :xs="24" :lg="16">
          <el-card shadow="never" class="panel-card trend-card">
            <template #header>
              <div class="panel-header">
                <div class="panel-header-main">
                  <span class="panel-title">销售趋势</span>
                  <span class="panel-desc">按自然日统计（近7天 / 近30天），净销售金额 = 支付金额 - 退款金额（允许为负）</span>
                </div>
                <el-button-group size="small">
                  <el-button :type="activeRange === '7d' ? 'primary' : 'default'" @click="activeRange = '7d'">近7天</el-button>
                  <el-button :type="activeRange === '30d' ? 'primary' : 'default'" @click="activeRange = '30d'">近30天</el-button>
                </el-button-group>
              </div>
            </template>
            <div class="trend-chart-wrap">
              <div ref="chartEl" class="trend-chart"></div>
              <div v-if="!currentTrend.length" class="chart-empty">暂无销售趋势数据</div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="8">
          <el-card shadow="never" class="panel-card todo-card">
            <template #header>
              <div class="panel-header">
                <div class="panel-header-main">
                  <span class="panel-title">当前运营待办</span>
                  <span class="panel-desc">实时待处理数据，点击进入对应处理页面</span>
                </div>
              </div>
            </template>
            <div class="todo-list">
              <div v-for="item in todoItems" :key="item.key" class="todo-item" @click="go(item.path)">
                <div class="todo-main">
                  <span class="todo-label">{{ item.label }}</span>
                  <span class="todo-desc">{{ item.desc }}</span>
                </div>
                <div class="todo-right">
                  <span class="todo-count" :class="{ warning: item.warning }">{{ item.count }}</span>
                  <el-icon class="todo-arrow"><ArrowRight /></el-icon>
                </div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 第三行：商品、库存与配送概况 -->
      <el-row :gutter="16" class="overview-row">
        <el-col v-for="card in overviewCards" :key="card.key" :xs="12" :sm="12" :lg="6">
          <div class="overview-card" @click="go(card.path)">
            <div class="overview-top">
              <span class="overview-label">{{ card.label }}</span>
              <el-icon class="overview-icon"><component :is="card.icon" /></el-icon>
            </div>
            <div class="overview-value" :class="{ warning: card.warning }">{{ card.value }}</div>
            <div class="overview-sub">{{ card.sub }}</div>
          </div>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup lang="ts" name="PlatformDashboard">
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import {
  Money,
  CircleClose,
  TrendCharts,
  Tickets,
  Goods,
  Warning,
  Van,
  ArrowRight
} from '@element-plus/icons-vue'
import { getPlatformDashboard } from '@/api/dd/dashboard'
import { formatCent } from '@/utils/money'
import type { PlatformDashboardVo, SalesTrendPointVo } from '@/types/api/dd/dashboard'

const router = useRouter()

const data = ref<PlatformDashboardVo | null>(null)
const loading = ref<boolean>(false)
const errorMsg = ref<string>('')
const activeRange = ref<'7d' | '30d'>('7d')
const chartEl = ref<HTMLDivElement | null>(null)

let chart: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null
let requestSeq = 0
let unmounted = false

const currentTrend = computed<SalesTrendPointVo[]>(() => {
  const d = data.value
  if (!d) return []
  return activeRange.value === '7d' ? (d.trend7d || []) : (d.trend30d || [])
})

const coreCards = computed(() => {
  const d = data.value
  if (!d) return []
  const net = Number(d.netSalesCent || 0)
  return [
    {
      key: 'paid',
      label: '今日支付金额',
      value: formatCent(d.paidAmountCent),
      sub: '按真实支付时间统计（含之后退款的已支付订单）',
      tone: 'green',
      icon: Money,
      negative: false
    },
    {
      key: 'refund',
      label: '今日退款金额',
      value: formatCent(d.refundAmountCent),
      sub: '按真实退款完成时间统计（已退款记录）',
      tone: 'orange',
      icon: CircleClose,
      negative: false
    },
    {
      key: 'net',
      label: '今日净销售金额',
      value: formatCent(d.netSalesCent),
      sub: net < 0 ? '退款金额大于支付金额，净销售为负' : '支付金额 - 退款金额',
      tone: net < 0 ? 'danger' : 'blue',
      icon: TrendCharts,
      negative: net < 0
    },
    {
      key: 'orders',
      label: '今日订单数量',
      value: String(d.orderCount ?? 0),
      sub: `按创建时间统计 · 今日支付订单 ${d.paidOrderCount ?? 0} 单`,
      tone: 'slate',
      icon: Tickets,
      negative: false
    }
  ]
})

const todoItems = computed(() => {
  const d = data.value
  if (!d) return []
  return [
    {
      key: 'delivery',
      label: '当前待配送订单',
      desc: '已支付待配送，需创建批次并发货',
      count: d.pendingDeliveryOrderCount ?? 0,
      warning: (d.pendingDeliveryOrderCount || 0) > 0,
      path: '/mall/delivery?tab=pending'
    },
    {
      key: 'stockWarning',
      label: '当前库存预警 SKU',
      desc: '已初始化库存且 0 < 库存 ≤ 预警值',
      count: d.stockWarningSkuCount ?? 0,
      warning: (d.stockWarningSkuCount || 0) > 0,
      path: '/dd/stock?stockStatus=2'
    },
    {
      key: 'stockOut',
      label: '当前缺货 SKU',
      desc: '已初始化库存且当前库存 ≤ 0',
      count: d.outOfStockSkuCount ?? 0,
      warning: (d.outOfStockSkuCount || 0) > 0,
      path: '/dd/stock?stockStatus=1'
    },
    {
      key: 'refund',
      label: '当前待审核退款',
      desc: '消费者提交的售后退款申请待审核',
      count: d.pendingRefundCount ?? 0,
      warning: (d.pendingRefundCount || 0) > 0,
      path: '/mall/refund?status=0'
    },
    {
      key: 'leaderApply',
      label: '当前待审核团长入驻',
      desc: '团长入驻申请待审核',
      count: d.pendingLeaderApplicationCount ?? 0,
      warning: (d.pendingLeaderApplicationCount || 0) > 0,
      path: '/consumer/leaderApplication?auditStatus=0'
    }
  ]
})

const overviewCards = computed(() => {
  const d = data.value
  if (!d) return []
  return [
    {
      key: 'spu',
      label: '当前商品 SPU 数量',
      value: d.spuCount ?? 0,
      sub: '未逻辑删除的商品 SPU（累计）',
      icon: Goods,
      path: '/dd/product',
      warning: false
    },
    {
      key: 'stockWarning',
      label: '当前库存预警 SKU',
      value: d.stockWarningSkuCount ?? 0,
      sub: '已初始化库存 · 0 < 当前库存 ≤ 预警值',
      icon: Warning,
      path: '/dd/stock?stockStatus=2',
      warning: (d.stockWarningSkuCount || 0) > 0
    },
    {
      key: 'stockOut',
      label: '当前缺货 SKU',
      value: d.outOfStockSkuCount ?? 0,
      sub: '已初始化库存 · 当前库存 ≤ 0',
      icon: CircleClose,
      path: '/dd/stock?stockStatus=1',
      warning: (d.outOfStockSkuCount || 0) > 0
    },
    {
      key: 'delivery',
      label: '当前待配送订单',
      value: d.pendingDeliveryOrderCount ?? 0,
      sub: '已支付且待配送（order_status=1 且 pay_status=1）',
      icon: Van,
      path: '/mall/delivery?tab=pending',
      warning: (d.pendingDeliveryOrderCount || 0) > 0
    }
  ]
})

function toChartNumber(value?: string | number | null): number {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

function disposeChart() {
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (chart) {
    chart.dispose()
    chart = null
  }
}

function observeChartContainer() {
  if (resizeObserver || !chartEl.value || typeof ResizeObserver === 'undefined') return
  resizeObserver = new ResizeObserver(() => {
    if (chart) {
      chart.resize()
    }
  })
  resizeObserver.observe(chartEl.value)
}

function renderChart() {
  if (unmounted || !chartEl.value) return
  const points = currentTrend.value
  if (!points.length) {
    disposeChart()
    return
  }
  if (!chart) {
    chart = echarts.init(chartEl.value)
  }
  observeChartContainer()
  const dates = points.map((p) => p.date)
  const paid = points.map((p) => toChartNumber(p.paidAmountCent))
  const refund = points.map((p) => toChartNumber(p.refundAmountCent))
  const net = points.map((p) => toChartNumber(p.netSalesCent))
  const showSymbol = points.length <= 10
  chart.setOption(
    {
      color: ['#22a05a', '#e6a23c', '#409eff'],
      tooltip: {
        trigger: 'axis',
        formatter: (params: any) => {
          const list = Array.isArray(params) ? params : [params]
          if (!list.length) return ''
          const index = list[0].dataIndex
          const title = (points[index] && points[index].date) || list[0].axisValue || ''
          const rows = list.map((item: any) => `${item.marker}${item.seriesName}：${formatCent(item.value)}`)
          return [title, ...rows].join('<br/>')
        }
      },
      legend: {
        data: ['支付金额', '退款金额', '净销售金额'],
        top: 0,
        right: 0,
        textStyle: { color: '#606266' }
      },
      grid: { left: 16, right: 16, top: 44, bottom: 8, containLabel: true },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: dates,
        axisLine: { lineStyle: { color: '#dcdfe6' } },
        axisLabel: {
          color: '#909399',
          hideOverlap: true,
          formatter: (value: string) => (value && value.length >= 10 ? value.slice(5) : value)
        }
      },
      yAxis: {
        type: 'value',
        name: '金额（元）',
        nameTextStyle: { color: '#909399' },
        axisLabel: {
          color: '#909399',
          formatter: (value: number) => (value / 100).toFixed(0)
        },
        splitLine: { lineStyle: { color: '#f0f2f5' } }
      },
      series: [
        {
          name: '支付金额',
          type: 'line',
          smooth: true,
          showSymbol,
          data: paid,
          lineStyle: { width: 2 },
          areaStyle: { opacity: 0.08 }
        },
        {
          name: '退款金额',
          type: 'line',
          smooth: true,
          showSymbol,
          data: refund,
          lineStyle: { width: 2 }
        },
        {
          name: '净销售金额',
          type: 'line',
          smooth: true,
          showSymbol,
          data: net,
          lineStyle: { width: 2, type: 'dashed' }
        }
      ]
    },
    true
  )
  chart.resize()
}

async function loadData() {
  const seq = ++requestSeq
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await getPlatformDashboard()
    if (unmounted || seq !== requestSeq) return
    const payload = res && res.data ? res.data : null
    if (!payload) {
      data.value = null
      errorMsg.value = '暂无可展示的工作台数据'
      disposeChart()
      return
    }
    data.value = payload
    await nextTick()
    if (!unmounted && seq === requestSeq) {
      renderChart()
    }
  } catch (e: any) {
    if (unmounted || seq !== requestSeq) return
    errorMsg.value = (e && (e.msg || e.message)) || '工作台数据加载失败，请稍后重试'
    if (!data.value) {
      disposeChart()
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

function handleResize() {
  if (chart) {
    chart.resize()
  }
}

watch(activeRange, async () => {
  await nextTick()
  renderChart()
})

onMounted(() => {
  window.addEventListener('resize', handleResize)
  loadData()
})

onBeforeUnmount(() => {
  unmounted = true
  requestSeq += 1
  window.removeEventListener('resize', handleResize)
  disposeChart()
})
</script>

<style scoped>
.platform-dashboard {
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
}

.sub-dot {
  margin: 0 6px;
  color: #c2ccc5;
}

.dashboard-alert {
  margin-bottom: 16px;
}

.dashboard-loading {
  min-height: 320px;
  background-color: #ffffff;
  border: 1px solid var(--dash-border);
  border-radius: 10px;
}

.metric-row,
.middle-row,
.overview-row {
  margin-bottom: 4px;
}

.metric-card,
.overview-card {
  background-color: #ffffff;
  border: 1px solid var(--dash-border);
  border-radius: 10px;
  padding: 18px 20px;
  margin-bottom: 16px;
  box-sizing: border-box;
}

.metric-card {
  border-top: 3px solid var(--dash-primary);
}

.metric-card.tone-orange {
  border-top-color: #e6a23c;
}

.metric-card.tone-blue {
  border-top-color: #409eff;
}

.metric-card.tone-danger {
  border-top-color: #f56c6c;
}

.metric-card.tone-slate {
  border-top-color: #909399;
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
  word-break: break-all;
}

.metric-value.negative {
  color: #f56c6c;
}

.metric-sub {
  margin-top: 8px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.5;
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

.trend-chart-wrap {
  position: relative;
  width: 100%;
}

.trend-chart {
  width: 100%;
  height: 340px;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #9aa8a0;
  background-color: #ffffff;
}

.todo-list {
  display: flex;
  flex-direction: column;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 4px;
  border-bottom: 1px solid #f0f4f1;
  cursor: pointer;
  transition: background-color 0.15s;
}

.todo-item:last-child {
  border-bottom: none;
}

.todo-item:hover {
  background-color: #f7faf8;
}

.todo-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.todo-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--dash-text);
  line-height: 1.4;
}

.todo-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.4;
}

.todo-right {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 6px;
}

.todo-count {
  min-width: 32px;
  text-align: right;
  font-size: 20px;
  font-weight: 700;
  color: var(--dash-text);
  font-variant-numeric: tabular-nums;
}

.todo-count.warning {
  color: #e6a23c;
}

.todo-arrow {
  color: #b8c5bc;
}

.overview-card {
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.overview-card:hover {
  border-color: #b8dcc6;
  box-shadow: 0 4px 12px rgba(31, 45, 36, 0.06);
}

.overview-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.overview-label {
  font-size: 14px;
  color: #5c6b62;
}

.overview-icon {
  font-size: 18px;
  color: #9aa8a0;
}

.overview-value {
  margin-top: 10px;
  font-size: 26px;
  font-weight: 700;
  color: var(--dash-text);
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.overview-value.warning {
  color: #e6a23c;
}

.overview-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--dash-sub);
  line-height: 1.5;
}

@media (max-width: 768px) {
  .dashboard-header {
    flex-direction: column;
    align-items: stretch;
  }

  .trend-chart {
    height: 280px;
  }
}
</style>
