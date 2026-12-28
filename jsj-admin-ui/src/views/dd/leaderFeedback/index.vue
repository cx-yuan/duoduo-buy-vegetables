<template>
  <div class="app-container dd-leader-feedback-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="配送批次" prop="batchId">
        <el-select v-model="queryParams.batchId" placeholder="选择配送批次" clearable filterable style="width: 230px">
          <el-option
            v-for="item in batchOptions"
            :key="item.batchId"
            :label="batchOptionLabel(item)"
            :value="item.batchId"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="自提点" prop="pickupPointId">
        <el-select v-model="queryParams.pickupPointId" placeholder="本人负责的自提点" clearable style="width: 180px">
          <el-option
            v-for="item in pickupOptions"
            :key="item.id"
            :label="item.pointName || ''"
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
      <el-form-item label="反馈日期" prop="feedbackDate">
        <el-date-picker
          v-model="queryParams.feedbackDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择反馈日期"
          clearable
          style="width: 160px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="openAddDialog()"
          v-hasPermi="['dd:leaderFeedback:add']"
        >新增异常反馈</el-button>
      </el-col>
      <el-col :span="1.5">
        <span class="page-tip">仅可对本人自提点配送中/已收货批次反馈；异常反馈仅作真实记录，不修改库存、订单、配送及核销状态，提交后不可修改或删除</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="feedbackList" border>
      <el-table-column prop="batchNo" label="配送批次编号" min-width="180" show-overflow-tooltip />
      <el-table-column prop="pickupPointName" label="自提点" min-width="130" show-overflow-tooltip />
      <el-table-column label="涉及商品及规格" min-width="190" show-overflow-tooltip>
        <template #default="scope">
          <span v-if="scope.row.skuId">{{ skuText(scope.row) }}</span>
          <span v-else class="sub-text">未指定商品</span>
        </template>
      </el-table-column>
      <el-table-column label="异常类型" width="110" align="center">
        <template #default="scope">
          <dict-tag :options="dd_delivery_feedback_type" :value="scope.row.feedbackType" />
        </template>
      </el-table-column>
      <el-table-column label="异常数量" width="90" align="right">
        <template #default="scope">
          <span>{{ scope.row.quantity !== null && scope.row.quantity !== undefined ? scope.row.quantity : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="异常说明" min-width="200" show-overflow-tooltip />
      <el-table-column label="反馈团长" width="110" align="center">
        <template #default="scope">{{ scope.row.leaderName || '—' }}</template>
      </el-table-column>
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
            v-hasPermi="['dd:leaderFeedback:query']"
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

    <!-- 新增配送异常反馈弹窗 -->
    <el-dialog
      title="新增配送异常反馈"
      v-model="addOpen"
      width="880px"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="!submitting"
      :show-close="!submitting"
      :before-close="handleBeforeClose"
      class="dd-feedback-dialog"
      @closed="handleDialogClosed"
    >
      <div v-loading="summaryLoading">
        <el-form ref="addFormRef" :model="form" :rules="formRules" label-width="110px" class="feedback-form">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="配送批次" prop="batchId">
                <el-select
                  v-model="form.batchId"
                  placeholder="请选择配送批次"
                  filterable
                  style="width: 100%"
                  :disabled="submitting"
                  @change="handleBatchChange"
                >
                  <el-option
                    v-for="item in batchOptions"
                    :key="item.batchId"
                    :label="batchOptionLabel(item)"
                    :value="item.batchId"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="所属自提点">
                <el-input :model-value="summary.pickupPointName || selectedBatch?.pickupPointName || ''" disabled placeholder="选择批次后自动带出" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="提货日期">
                <el-input :model-value="summary.pickupDate || selectedBatch?.pickupDate || ''" disabled placeholder="选择批次后自动带出" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="批次状态">
                <div class="inline-field">
                  <dict-tag
                    v-if="summary.status !== undefined && summary.status !== null"
                    :options="dd_delivery_batch_status"
                    :value="summary.status"
                  />
                  <span v-else class="sub-text">选择批次后自动带出</span>
                </div>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 批次实际商品汇总 -->
          <div class="dialog-section-title">
            批次商品汇总（应配送数量来自订单明细快照，已反馈为短缺+破损累计）
          </div>
          <el-table :data="summary.skuList || []" border size="small" max-height="220" empty-text="请选择配送批次查看商品汇总">
            <el-table-column label="图片" width="60" align="center">
              <template #default="scope">
                <el-image
                  v-if="scope.row.imageUrl"
                  :src="resolveImageUrl(scope.row.imageUrl)"
                  :preview-src-list="[resolveImageUrl(scope.row.imageUrl)]"
                  preview-teleported
                  fit="cover"
                  class="goods-thumb"
                >
                  <template #error>
                    <div class="image-slot">失败</div>
                  </template>
                </el-image>
                <span v-else class="sub-text">—</span>
              </template>
            </el-table-column>
            <el-table-column prop="spuName" label="商品名称" min-width="140" show-overflow-tooltip />
            <el-table-column label="规格 / SKU" min-width="130" show-overflow-tooltip>
              <template #default="scope">
                <span>{{ skuText(scope.row) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="unitName" label="单位" width="60" align="center" />
            <el-table-column prop="deliverQuantity" label="应配送数量" width="95" align="right" />
            <el-table-column prop="abnormalQuantity" label="已反馈" width="75" align="right" />
            <el-table-column prop="availableQuantity" label="可反馈" width="75" align="right" />
          </el-table>

          <el-row :gutter="16" class="feedback-form-body">
            <el-col :span="12">
              <el-form-item label="异常类型" prop="feedbackType">
                <el-select
                  v-model="form.feedbackType"
                  placeholder="请选择异常类型"
                  style="width: 100%"
                  :disabled="submitting"
                  @change="handleFeedbackTypeChange"
                >
                  <el-option
                    v-for="dict in dd_delivery_feedback_type"
                    :key="dict.value"
                    :label="dict.label"
                    :value="Number(dict.value)"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="涉及商品" prop="skuId">
                <el-select
                  v-model="form.skuId"
                  placeholder="请选择涉及商品"
                  clearable
                  filterable
                  style="width: 100%"
                  :disabled="submitting || summaryLoading || !summaryReady"
                  @change="handleSkuChange"
                >
                  <el-option
                    v-for="item in summary.skuList || []"
                    :key="item.skuId"
                    :label="skuOptionLabel(item)"
                    :value="item.skuId"
                    :disabled="isSkuDisabled(item)"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="应收货数量">
                <el-input :model-value="selectedSku ? String(selectedSku.deliverQuantity ?? 0) : ''" disabled placeholder="选择商品后自动带出" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="异常数量" prop="quantity">
                <el-input-number
                  v-model="form.quantity"
                  :min="1"
                  :max="Math.max(1, quantityMax)"
                  :precision="0"
                  :disabled="submitting || quantityInputDisabled"
                  controls-position="right"
                  placeholder="请输入异常数量"
                  style="width: 100%"
                />
                <div class="zero-tip" v-if="zeroAvailableSelected">
                  该商品可反馈数量为0，不能继续提交商品短缺或破损反馈
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="异常说明" prop="content">
                <el-input
                  v-model="form.content"
                  type="textarea"
                  :rows="3"
                  maxlength="500"
                  show-word-limit
                  :disabled="submitting"
                  placeholder="请填写异常具体情况（必填，最长500字符）"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <div class="dialog-tip">
            商品短缺、破损必须选择具体商品并填写正整数数量，同批次同商品短缺与破损累计不得超过应配送数量；其他异常可不选择商品。反馈提交后不可修改或删除。
          </div>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button
            type="primary"
            :loading="submitting"
            :disabled="summaryLoading || submitting || !summaryReady"
            @click="submitForm"
          >提交反馈</el-button>
          <el-button :disabled="submitting" @click="addOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 反馈详情抽屉（只读） -->
    <el-drawer title="异常反馈详情" v-model="detailOpen" size="760px" append-to-body class="dd-feedback-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.feedbackId">
          <div class="detail-section-title">异常反馈信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="反馈时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="异常类型">
              <dict-tag :options="dd_delivery_feedback_type" :value="detail.feedbackType" />
            </el-descriptions-item>
            <el-descriptions-item label="异常数量">{{ detail.quantity !== null && detail.quantity !== undefined ? detail.quantity : '—' }}</el-descriptions-item>
            <el-descriptions-item label="反馈团长">{{ detail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="异常说明" :span="2">
              <span class="content-full">{{ detail.content || '—' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">配送批次信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="配送批次编号">{{ detail.batchNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="批次状态">
              <dict-tag :options="dd_delivery_batch_status" :value="detail.batchStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">反馈团长信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="团长姓名">{{ detail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.leaderPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="登录账号">{{ detail.leaderUserName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="所属自提点">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">涉及商品信息</div>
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

          <div class="detail-tip">异常反馈仅作为真实配送异常记录，不自动修改库存、订单金额、支付状态、配送状态或核销状态；反馈记录提交后不可修改、删除。</div>
        </template>
        <div v-else class="detail-empty">暂无反馈详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdLeaderFeedback">
import { useRoute, useRouter } from 'vue-router'
import { onActivated, onDeactivated } from 'vue'
import {
  listFeedbackBatchOptions,
  getFeedbackBatchSummary,
  addDeliveryFeedback,
  listLeaderFeedback,
  getLeaderFeedback
} from '@/api/dd/feedback'
import { listLeaderPickupPoints } from '@/api/dd/pickup'
import type {
  FeedbackBatchOptionVo,
  FeedbackBatchSummaryVo,
  FeedbackSkuSummaryVo,
  LeaderFeedbackListVo,
  LeaderFeedbackQueryParams,
  LeaderFeedbackDetailVo
} from '@/types/api/dd/feedback'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance() as any
const { dd_delivery_feedback_type, dd_delivery_batch_status } = proxy.useDict(
  'dd_delivery_feedback_type',
  'dd_delivery_batch_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const FEEDBACK_TYPE_SHORTAGE = 1
const FEEDBACK_TYPE_DAMAGE = 2
const FEEDBACK_TYPE_OTHER = 3

const showSearch = ref<boolean>(true)
const pickupOptions = ref<PickupPointListVo[]>([])
const batchOptions = ref<FeedbackBatchOptionVo[]>([])

const feedbackList = ref<LeaderFeedbackListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)

const queryParams = reactive<LeaderFeedbackQueryParams>({
  pageNum: 1,
  pageSize: 10,
  batchId: undefined,
  pickupPointId: undefined,
  feedbackType: undefined,
  feedbackDate: undefined
})

// ---------- 新增反馈弹窗 ----------
const addOpen = ref<boolean>(false)
const summaryLoading = ref<boolean>(false)
const summaryReady = ref<boolean>(false)
const submitting = ref<boolean>(false)
const addFormRef = ref<any>(null)
const summary = ref<FeedbackBatchSummaryVo>({})
// 批次商品汇总请求序号：仅当前有效请求可更新汇总/结束加载状态，防止旧响应覆盖当前批次
let summarySeq = 0
let activeSummarySeq = 0

const form = reactive<{
  batchId: string | undefined
  feedbackType: number | undefined
  skuId: string | undefined
  quantity: number | undefined
  content: string
}>({
  batchId: undefined,
  feedbackType: undefined,
  skuId: undefined,
  quantity: undefined,
  content: ''
})

const formRules = {
  batchId: [{ required: true, message: '请选择配送批次', trigger: 'change' }],
  feedbackType: [{ required: true, message: '请选择异常类型', trigger: 'change' }],
  content: [{ required: true, message: '请填写异常说明', trigger: 'blur' }]
}

// ---------- 详情抽屉 ----------
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<LeaderFeedbackDetailVo>({})

const selectedBatch = computed<FeedbackBatchOptionVo | undefined>(() => {
  if (!form.batchId) return undefined
  return batchOptions.value.find(item => String(item.batchId) === String(form.batchId))
})

const selectedSku = computed<FeedbackSkuSummaryVo | undefined>(() => {
  if (!form.skuId) return undefined
  return (summary.value.skuList || []).find(item => String(item.skuId) === String(form.skuId))
})

// 异常数量上限：短缺/破损不超过可反馈数量（应配送-已反馈短缺/破损）；其他异常不超过应配送数量
const quantityMax = computed<number>(() => {
  const sku = selectedSku.value
  if (!sku) return 1
  if (form.feedbackType === FEEDBACK_TYPE_SHORTAGE || form.feedbackType === FEEDBACK_TYPE_DAMAGE) {
    const available = sku.availableQuantity !== undefined && sku.availableQuantity !== null
      ? Number(sku.availableQuantity)
      : Number(sku.deliverQuantity || 0) - Number(sku.abnormalQuantity || 0)
    return Math.max(0, available)
  }
  return Math.max(0, Number(sku.deliverQuantity || 0))
})

const isShortageOrDamage = computed<boolean>(() => {
  return form.feedbackType === FEEDBACK_TYPE_SHORTAGE || form.feedbackType === FEEDBACK_TYPE_DAMAGE
})

// 可反馈数量为0的短缺/破损商品：禁止继续提交并禁用数量输入，避免输入组件最小值大于最大值
const zeroAvailableSelected = computed<boolean>(() => {
  return isShortageOrDamage.value && !!selectedSku.value && quantityMax.value <= 0
})

const quantityInputDisabled = computed<boolean>(() => {
  if (!form.skuId || !summaryReady.value) return true
  if (isShortageOrDamage.value && quantityMax.value <= 0) return true
  return false
})

function isSkuDisabled(item: FeedbackSkuSummaryVo) {
  if (!isShortageOrDamage.value) return false
  return Number(item.availableQuantity || 0) <= 0
}

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function batchOptionLabel(item?: FeedbackBatchOptionVo) {
  if (!item) return ''
  return (item.batchNo || '') + '（' + (item.pickupPointName || '') + ' · ' + (item.pickupDate || '') + '）'
}

function skuText(item?: { spuName?: string; skuName?: string; specText?: string }) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.spuName) parts.push(item.spuName)
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
}

function skuOptionLabel(item: FeedbackSkuSummaryVo) {
  const name = skuText(item)
  return name + '（应配送' + (item.deliverQuantity ?? 0) + '，可反馈' + (item.availableQuantity ?? 0) + '）'
}

// ==================== 列表 ====================

function loadOptions() {
  listFeedbackBatchOptions().then(response => {
    batchOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
  listLeaderPickupPoints().then(response => {
    pickupOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function getList() {
  loading.value = true
  const params: LeaderFeedbackQueryParams = { ...queryParams }
  if (params.feedbackDate === '') params.feedbackDate = undefined
  if (params.feedbackType === '') params.feedbackType = undefined
  listLeaderFeedback(params).then(response => {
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
  queryParams.batchId = undefined
  queryParams.pickupPointId = undefined
  queryParams.feedbackType = undefined
  queryParams.feedbackDate = undefined
  handleQuery()
}

// ==================== 新增反馈 ====================

function resetForm() {
  // 使进行中的批次汇总请求失效
  summarySeq++
  activeSummarySeq = summarySeq
  summaryLoading.value = false
  summaryReady.value = false
  form.batchId = undefined
  form.feedbackType = undefined
  form.skuId = undefined
  form.quantity = undefined
  form.content = ''
  summary.value = {}
  addFormRef.value?.clearValidate?.()
}

function openAddDialog(batchId?: string) {
  resetForm()
  addOpen.value = true
  if (batchId) {
    form.batchId = batchId
    loadSummary(batchId)
  }
}

function loadSummary(batchId: string) {
  const seq = ++summarySeq
  activeSummarySeq = seq
  summary.value = {}
  summaryReady.value = false
  if (!batchId) {
    summaryLoading.value = false
    return
  }
  summaryLoading.value = true
  getFeedbackBatchSummary(batchId).then(response => {
    // 仅当前有效请求且批次仍一致时更新汇总，防止旧响应覆盖当前批次
    if (seq !== summarySeq || String(form.batchId) !== String(batchId)) return
    summary.value = response.data || {}
    summaryReady.value = true
    // 商品列表变化后，已选商品不再属于该批次则清空
    if (form.skuId && !(summary.value.skuList || []).some(item => String(item.skuId) === String(form.skuId))) {
      form.skuId = undefined
      form.quantity = undefined
    }
    if (zeroAvailableSelected.value) {
      form.quantity = undefined
    }
  }).catch((e: any) => {
    if (seq !== summarySeq || String(form.batchId) !== String(batchId)) return
    summary.value = {}
    summaryReady.value = false
    form.skuId = undefined
    form.quantity = undefined
    proxy.$modal.msgWarning((e && (e.msg || e.message)) || '批次商品汇总加载失败，请重新选择配送批次')
  }).finally(() => {
    // 只有当前有效请求才能结束加载状态
    if (seq === activeSummarySeq) {
      summaryLoading.value = false
    }
  })
}

function handleBatchChange(batchId: string) {
  form.skuId = undefined
  form.quantity = undefined
  if (!batchId) {
    // 清空批次：立即失效旧汇总请求与数据
    summarySeq++
    activeSummarySeq = summarySeq
    summaryLoading.value = false
    summaryReady.value = false
    summary.value = {}
    return
  }
  loadSummary(batchId)
}

function handleFeedbackTypeChange() {
  const type = form.feedbackType
  if (type === FEEDBACK_TYPE_OTHER) {
    // 其他异常可不选商品，但已填写的数量需与商品匹配
    if (!form.skuId) {
      form.quantity = undefined
    }
  } else if (zeroAvailableSelected.value) {
    // 短缺/破损且可反馈数量为0：清空数量并禁止提交
    form.quantity = undefined
    proxy.$modal.msgWarning('该商品可反馈数量为0，不能继续提交商品短缺或破损反馈')
  }
  if (form.quantity !== undefined && (quantityMax.value <= 0 || form.quantity > quantityMax.value)) {
    form.quantity = quantityMax.value > 0 ? quantityMax.value : undefined
  }
}

function handleSkuChange() {
  form.quantity = undefined
  if (zeroAvailableSelected.value) {
    proxy.$modal.msgWarning('该商品可反馈数量为0，不能继续提交商品短缺或破损反馈')
  }
}

function submitForm() {
  if (submitting.value || summaryLoading.value) return
  if (!summaryReady.value || !form.batchId || String(summary.value.batchId || '') !== String(form.batchId)) {
    proxy.$modal.msgWarning('批次商品汇总未成功加载，请重新选择配送批次后再提交')
    return
  }
  addFormRef.value?.validate((valid: boolean) => {
    if (!valid) return
    if (submitting.value) return
    const type = form.feedbackType
    const content = (form.content || '').trim()
    if (!content) {
      proxy.$modal.msgWarning('请填写异常说明')
      return
    }
    if (type === FEEDBACK_TYPE_SHORTAGE || type === FEEDBACK_TYPE_DAMAGE) {
      if (!form.skuId) {
        proxy.$modal.msgWarning('商品短缺或破损必须选择涉及商品')
        return
      }
      if (zeroAvailableSelected.value || quantityMax.value <= 0) {
        proxy.$modal.msgWarning('该商品可反馈数量为0，不能继续提交商品短缺或破损反馈')
        return
      }
      if (!form.quantity || form.quantity <= 0) {
        proxy.$modal.msgWarning('异常数量必须为正整数')
        return
      }
    } else if (form.skuId || form.quantity !== undefined) {
      if (!form.skuId) {
        proxy.$modal.msgWarning('填写异常数量时必须选择涉及商品')
        return
      }
      if (!form.quantity || form.quantity <= 0) {
        proxy.$modal.msgWarning('选择涉及商品时异常数量必须为正整数')
        return
      }
    }
    if (form.skuId && form.quantity && form.quantity > quantityMax.value) {
      proxy.$modal.msgWarning('异常数量不能超过可反馈数量上限（' + quantityMax.value + '）')
      return
    }
    submitting.value = true
    addDeliveryFeedback({
      batchId: form.batchId,
      feedbackType: type,
      skuId: form.skuId || undefined,
      quantity: form.quantity || undefined,
      content: content
    }).then(() => {
      proxy.$modal.msgSuccess('异常反馈提交成功')
      addOpen.value = false
      getList()
    }).catch(() => {
      // 请求异常已由全局拦截器提示，保留弹窗内容便于修改后重试
    }).finally(() => {
      submitting.value = false
    })
  })
}

// 提交期间禁止通过关闭按钮/遮罩/ESC 关闭弹窗
function handleBeforeClose(done: () => void) {
  if (submitting.value) return
  done()
}

function handleDialogClosed() {
  if (submitting.value) return
  resetForm()
}

// ==================== 详情 ====================

function openDetail(row: LeaderFeedbackListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  if (!row.feedbackId) {
    detailLoading.value = false
    return
  }
  getLeaderFeedback(row.feedbackId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

// 从配送收货页“异常反馈”入口进入：自动带入配送批次并打开新增弹窗
// 兼容 KeepAlive 页面缓存：监听路由参数变化并在页面激活时处理，处理后立即清理路由参数
let consumingRoute = false

function isCurrentFeedbackRoute() {
  const path = (route.path || '').replace(/\/$/, '')
  return route.name === 'DdLeaderFeedback' || path === '/leader-center/feedback'
}

function consumeRouteBatchId() {
  // 仅当前页面处于激活路由时才消费 batchId，避免 KeepAlive 缓存页面错误消费其他页面的路由参数
  if (!isCurrentFeedbackRoute()) return
  const raw = route.query && route.query.batchId ? String(route.query.batchId) : ''
  if (!raw || consumingRoute) return
  consumingRoute = true
  // 立即清理路由参数，避免再次进入页面或刷新时错误打开旧批次
  const nextQuery: Record<string, any> = { ...route.query }
  delete nextQuery.batchId
  router.replace({ path: route.path, query: nextQuery }).catch(() => {
    // 忽略路由替换异常
  }).finally(() => {
    consumingRoute = false
  })
  if (submitting.value) return
  openAddDialog(raw)
}

watch(() => route.query.batchId, (val: any) => {
  if (val) consumeRouteBatchId()
}, { immediate: true })

onActivated(() => {
  // 页面从缓存激活时若仍携带批次参数则处理（正常已被 replace 清理，幂等兜底）
  consumeRouteBatchId()
})

onDeactivated(() => {
  // 离开页面时关闭并重置未提交的表单，避免缓存页面残留旧弹窗/旧批次内容
  if (!submitting.value) {
    addOpen.value = false
    resetForm()
  }
})

loadOptions()
getList()
</script>

<style lang="scss">
.dd-leader-feedback-page,
.dd-feedback-dialog,
.dd-feedback-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-feedback-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-leader-feedback-page .sub-text,
.dd-feedback-dialog .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-feedback-dialog .dialog-section-title,
.dd-feedback-drawer .detail-section-title {
  margin: 16px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-feedback-dialog .feedback-form-body {
  margin-top: 16px;
}

.dd-feedback-dialog .zero-tip {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-color-danger);
  line-height: 1.5;
}

.dd-feedback-dialog .inline-field {
  min-height: 32px;
  display: flex;
  align-items: center;
}

.dd-feedback-dialog .dialog-tip,
.dd-feedback-drawer .detail-tip {
  margin-top: 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-feedback-dialog .goods-thumb,
.dd-feedback-drawer .goods-thumb {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-feedback-dialog .image-slot,
.dd-feedback-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-feedback-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-feedback-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-feedback-drawer .content-full {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}

.dd-feedback-drawer .no-sku-tip {
  padding: 12px 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.dd-feedback-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
