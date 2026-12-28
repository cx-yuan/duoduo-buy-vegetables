<template>
  <div class="app-container dd-feedback-manage-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="88px">
      <el-form-item label="批次编号" prop="batchNo">
        <el-input
          v-model="queryParams.batchNo"
          placeholder="请输入配送批次编号"
          clearable
          style="width: 185px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="自提点" prop="pickupPointId">
        <el-select
          v-model="queryParams.pickupPointId"
          placeholder="输入自提点名称搜索"
          filterable
          remote
          reserve-keyword
          clearable
          :remote-method="searchPickupPoints"
          :loading="pickupLoading"
          style="width: 190px"
        >
          <el-option
            v-for="item in pickupOptions"
            :key="item.id"
            :label="pickupLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="反馈团长" prop="leaderId">
        <el-select v-model="queryParams.leaderId" placeholder="选择反馈团长" clearable filterable style="width: 170px">
          <el-option
            v-for="item in leaderOptions"
            :key="item.id"
            :label="leaderLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="异常类型" prop="feedbackType">
        <el-select v-model="queryParams.feedbackType" placeholder="异常类型" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_delivery_feedback_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="反馈时间" prop="dateRange">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <span class="page-tip">仅提供配送异常查询与追溯（只读），不提供异常处理状态、审批、赔偿或退款操作</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="feedbackList" border>
      <el-table-column prop="batchNo" label="配送批次编号" min-width="180" show-overflow-tooltip />
      <el-table-column prop="pickupPointName" label="自提点名称" min-width="130" show-overflow-tooltip />
      <el-table-column label="反馈团长" width="105" align="center">
        <template #default="scope">{{ scope.row.leaderName || '—' }}</template>
      </el-table-column>
      <el-table-column label="商品名称及规格" min-width="180" show-overflow-tooltip>
        <template #default="scope">
          <span v-if="scope.row.skuId">{{ skuText(scope.row) }}</span>
          <span v-else class="sub-text">未指定商品</span>
        </template>
      </el-table-column>
      <el-table-column label="应配送数量" width="100" align="right">
        <template #default="scope">
          <span>{{ scope.row.skuId && scope.row.deliverQuantity !== null && scope.row.deliverQuantity !== undefined ? scope.row.deliverQuantity : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="异常数量" width="90" align="right">
        <template #default="scope">
          <span>{{ scope.row.quantity !== null && scope.row.quantity !== undefined ? scope.row.quantity : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="异常类型" width="105" align="center">
        <template #default="scope">
          <dict-tag :options="dd_delivery_feedback_type" :value="scope.row.feedbackType" />
        </template>
      </el-table-column>
      <el-table-column prop="content" label="异常说明" min-width="190" show-overflow-tooltip />
      <el-table-column label="反馈时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:deliveryFeedback:query']"
          >详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 异常反馈详情抽屉 -->
    <el-drawer title="配送异常反馈详情" v-model="detailOpen" size="780px" append-to-body class="dd-feedback-manage-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.feedbackId">
          <div class="detail-section-title">配送批次信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="配送批次编号">{{ detail.batchNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="批次状态">
              <dict-tag :options="dd_delivery_batch_status" :value="detail.batchStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="发货时间">{{ detail.dispatchTime ? parseTime(detail.dispatchTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货时间">{{ detail.receiveTime ? parseTime(detail.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="批次操作">
              <el-button
                link
                type="primary"
                icon="View"
                @click="openBatchDetail"
                v-hasPermi="['dd:delivery:query']"
              >查看配送批次详情</el-button>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">自提点信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ detail.pickupPointContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.pickupPointContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点ID">{{ detail.pickupPointId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">反馈团长信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="团长姓名">{{ detail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.leaderPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="后台登录账号">{{ detail.leaderUserName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长ID">{{ detail.leaderId || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">涉及商品信息（订单明细快照）</div>
          <template v-if="detail.skuId">
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="商品名称">{{ detail.spuName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="规格 / SKU">{{ skuText(detail) }}</el-descriptions-item>
              <el-descriptions-item label="销售单位">{{ detail.unitName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="应配送数量">{{ detail.deliverQuantity ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="本次异常数量">{{ detail.quantity ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="该商品累计异常数量（短缺+破损）">{{ detail.abnormalQuantity ?? 0 }}</el-descriptions-item>
            </el-descriptions>
          </template>
          <div v-else class="no-sku-tip">本次反馈未指定具体商品</div>

          <div class="detail-section-title">异常反馈信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="异常类型">
              <dict-tag :options="dd_delivery_feedback_type" :value="detail.feedbackType" />
            </el-descriptions-item>
            <el-descriptions-item label="异常数量">{{ detail.quantity !== null && detail.quantity !== undefined ? detail.quantity : '—' }}</el-descriptions-item>
            <el-descriptions-item label="反馈时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="反馈团长">{{ detail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="异常说明" :span="2">
              <span class="content-full">{{ detail.content || '—' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">异常反馈仅作为真实配送异常记录，管理员仅具备查询、追溯权限，不提供异常处理状态或退款操作。</div>
        </template>
        <div v-else class="detail-empty">暂无反馈详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>

    <!-- 配送批次详情抽屉（复用已有配送详情组件与接口） -->
    <DeliveryBatchDetailDrawer v-model="batchDetailOpen" :batch-id="detail.batchId || ''" />
  </div>
</template>

<script setup lang="ts" name="DdDeliveryFeedback">
import { listAdminFeedback, getAdminFeedback } from '@/api/dd/feedback'
import { listPickupPoint, listPickupPointLeaderOptions } from '@/api/dd/pickup'
import DeliveryBatchDetailDrawer from '../delivery/components/DeliveryBatchDetailDrawer.vue'
import type {
  AdminFeedbackListVo,
  AdminFeedbackQueryParams,
  AdminFeedbackDetailVo
} from '@/types/api/dd/feedback'
import type { PickupPointListVo } from '@/types/api/dd/pickup'
import type { LeaderOptionVo } from '@/types/api/dd/leader'

const { proxy } = getCurrentInstance() as any
const { dd_delivery_feedback_type, dd_delivery_batch_status } = proxy.useDict(
  'dd_delivery_feedback_type',
  'dd_delivery_batch_status'
)

const feedbackList = ref<AdminFeedbackListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const pickupOptions = ref<PickupPointListVo[]>([])
const pickupLoading = ref<boolean>(false)
const leaderOptions = ref<LeaderOptionVo[]>([])

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<AdminFeedbackDetailVo>({})
const batchDetailOpen = ref<boolean>(false)

const queryParams = reactive<AdminFeedbackQueryParams>({
  pageNum: 1,
  pageSize: 10,
  batchNo: undefined,
  pickupPointId: undefined,
  leaderId: undefined,
  feedbackType: undefined
})

function skuText(item?: { spuName?: string; skuName?: string; specText?: string }) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.spuName) parts.push(item.spuName)
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
}

function pickupLabel(item: PickupPointListVo) {
  if (!item) return ''
  return item.pointCode ? (item.pointName || '') + '（' + item.pointCode + '）' : (item.pointName || '')
}

function leaderLabel(item: LeaderOptionVo) {
  if (!item) return ''
  const parts: string[] = []
  if (item.leaderName) parts.push(item.leaderName)
  if (item.phone) parts.push(item.phone)
  return parts.join('（') + (parts.length > 1 ? '）' : '')
}

function searchPickupPoints(keyword?: string) {
  const kw = (keyword || '').trim()
  pickupLoading.value = true
  listPickupPoint({ pageNum: 1, pageSize: 20, pointName: kw || undefined }).then(response => {
    pickupOptions.value = response.rows || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    pickupLoading.value = false
  })
}

function loadLeaderOptions() {
  listPickupPointLeaderOptions().then(response => {
    leaderOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function getList() {
  loading.value = true
  const params: AdminFeedbackQueryParams = { ...queryParams }
  if (params.feedbackType === '') params.feedbackType = undefined
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listAdminFeedback(params).then(response => {
    feedbackList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  dateRange.value = []
  queryParams.pickupPointId = undefined
  queryParams.leaderId = undefined
  queryParams.feedbackType = undefined
  handleQuery()
}

function openDetail(row: AdminFeedbackListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  if (!row.feedbackId) {
    detailLoading.value = false
    return
  }
  getAdminFeedback(row.feedbackId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

function openBatchDetail() {
  if (!detail.value.batchId) return
  batchDetailOpen.value = true
}

searchPickupPoints('')
loadLeaderOptions()
getList()
</script>

<style lang="scss">
.dd-feedback-manage-page,
.dd-feedback-manage-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-feedback-manage-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-feedback-manage-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-feedback-manage-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-feedback-manage-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-feedback-manage-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-feedback-manage-drawer .content-full {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}

.dd-feedback-manage-drawer .no-sku-tip {
  padding: 12px 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.dd-feedback-manage-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-feedback-manage-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
