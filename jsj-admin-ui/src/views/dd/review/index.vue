<template>
  <div class="app-container dd-review-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="商品名称" prop="spuName">
        <el-input
          v-model="queryParams.spuName"
          placeholder="请输入商品名称"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="订单编号" prop="orderNo">
        <el-input
          v-model="queryParams.orderNo"
          placeholder="请输入订单编号"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="消费者" prop="userId">
        <el-select
          v-model="queryParams.userId"
          placeholder="输入昵称/手机号搜索"
          filterable
          remote
          reserve-keyword
          clearable
          :remote-method="searchConsumers"
          :loading="consumerLoading"
          style="width: 185px"
        >
          <el-option
            v-for="item in consumerOptions"
            :key="item.id"
            :label="consumerLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="评分" prop="score">
        <el-select v-model="queryParams.score" placeholder="评分" clearable style="width: 110px">
          <el-option v-for="n in scoreOptions" :key="n" :label="n + ' 星'" :value="n" />
        </el-select>
      </el-form-item>
      <el-form-item label="展示状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="展示状态" clearable style="width: 120px">
          <el-option
            v-for="dict in dd_review_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="评价时间" prop="dateRange">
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
        <span class="page-tip">管理员仅可修改评价展示状态（隐藏不等于删除），不可修改评分、内容、评价人或关联订单；商品信息取订单明细历史快照</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="reviewList" border>
      <el-table-column label="商品信息" min-width="220">
        <template #default="scope">
          <div class="goods-cell">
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
            <div v-else class="goods-thumb image-slot">—</div>
            <div class="goods-meta">
              <span class="goods-name">{{ scope.row.spuName || '—' }}</span>
              <span class="sub-text">{{ skuText(scope.row) }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单编号" min-width="175" show-overflow-tooltip />
      <el-table-column label="消费者" min-width="110" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
      </el-table-column>
      <el-table-column label="评分" width="150" align="center">
        <template #default="scope">
          <el-rate :model-value="Number(scope.row.score || 0)" disabled size="small" />
        </template>
      </el-table-column>
      <el-table-column prop="content" label="评价内容" min-width="200" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.content || '仅评分' }}</template>
      </el-table-column>
      <el-table-column label="展示状态" width="95" align="center">
        <template #default="scope">
          <dict-tag :options="dd_review_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="评价时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="175" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:review:query']"
          >详情</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="danger"
            icon="Hide"
            :loading="isSubmitting(scope.row.reviewId)"
            :disabled="isSubmitting(scope.row.reviewId)"
            @click="handleStatus(scope.row, 0)"
            v-hasPermi="['dd:review:status']"
          >隐藏</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="View"
            :loading="isSubmitting(scope.row.reviewId)"
            :disabled="isSubmitting(scope.row.reviewId)"
            @click="handleStatus(scope.row, 1)"
            v-hasPermi="['dd:review:status']"
          >显示</el-button>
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

    <!-- 评价详情抽屉 -->
    <el-drawer title="评价详情" v-model="detailOpen" size="760px" append-to-body class="dd-review-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.reviewId">
          <div class="detail-section-title">评价人信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="用户ID">{{ detail.userId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="昵称">{{ detail.consumerNickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号（脱敏）">{{ detail.consumerPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="账号状态">
              <dict-tag :options="dd_common_status" :value="detail.consumerStatus" />
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">评价信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="评分">
              <el-rate :model-value="Number(detail.score || 0)" disabled size="small" />
            </el-descriptions-item>
            <el-descriptions-item label="展示状态">
              <dict-tag :options="dd_review_status" :value="detail.status" />
            </el-descriptions-item>
            <el-descriptions-item label="评价时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ detail.updateTime ? parseTime(detail.updateTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="评价内容" :span="2">
              <span class="content-full">{{ detail.content || '仅评分，未填写评价内容' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">关联订单</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单编号">{{ detail.orderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ detail.orderCreateTime ? parseTime(detail.orderCreateTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单状态">
              <dict-tag :options="dd_order_status" :value="detail.orderStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="支付状态">
              <dict-tag :options="dd_pay_status" :value="detail.payStatus" />
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">商品及规格历史快照</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="商品名称">{{ detail.spuName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="规格 / SKU">{{ skuText(detail) }}</el-descriptions-item>
            <el-descriptions-item label="销售单位">{{ detail.unitName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="成交单价">{{ formatCent(detail.unitPriceCent) }}</el-descriptions-item>
            <el-descriptions-item label="购买数量">{{ detail.quantity ?? '—' }}</el-descriptions-item>
            <el-descriptions-item label="小计">{{ formatCent(detail.amountCent) }}</el-descriptions-item>
            <el-descriptions-item label="商品图片" :span="2">
              <el-image
                v-if="detail.imageUrl"
                :src="resolveImageUrl(detail.imageUrl)"
                :preview-src-list="[resolveImageUrl(detail.imageUrl)]"
                preview-teleported
                fit="cover"
                class="detail-thumb"
              >
                <template #error>
                  <div class="image-slot">失败</div>
                </template>
              </el-image>
              <span v-else class="sub-text">—</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">
            评价展示状态仅影响消费者端公开展示（商品详情评价区、公开评价列表、评价总数及平均分同步排除隐藏评价），隐藏不等于删除，历史评价不因订单后续退款自动删除或隐藏。
          </div>
        </template>
        <div v-else class="detail-empty">暂无评价详情</div>
      </div>
      <template #footer>
        <el-button
          v-if="detail.reviewId && detail.status === 1"
          type="danger"
          plain
          :loading="isSubmitting(detail.reviewId)"
          :disabled="isSubmitting(detail.reviewId)"
          @click="handleStatus(detail, 0)"
          v-hasPermi="['dd:review:status']"
        >隐藏评价</el-button>
        <el-button
          v-if="detail.reviewId && detail.status === 0"
          type="primary"
          :loading="isSubmitting(detail.reviewId)"
          :disabled="isSubmitting(detail.reviewId)"
          @click="handleStatus(detail, 1)"
          v-hasPermi="['dd:review:status']"
        >显示评价</el-button>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdReview">
import { listAdminReviews, getAdminReview, changeReviewStatus } from '@/api/dd/review'
import { listConsumer } from '@/api/dd/consumer'
import { formatCent } from '@/utils/money'
import type {
  AdminReviewListVo,
  AdminReviewQueryParams,
  AdminReviewDetailVo
} from '@/types/api/dd/review'
import type { ConsumerListVo, ConsumerQueryParams } from '@/types/api/dd/consumer'

const { proxy } = getCurrentInstance() as any
const { dd_review_status, dd_order_status, dd_pay_status, dd_common_status } = proxy.useDict(
  'dd_review_status',
  'dd_order_status',
  'dd_pay_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API
const scoreOptions = [5, 4, 3, 2, 1]

const reviewList = ref<AdminReviewListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const consumerOptions = ref<ConsumerListVo[]>([])
const consumerLoading = ref<boolean>(false)

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<AdminReviewDetailVo>({})
// 当前抽屉对应的评价ID，用于校验异步详情响应归属，避免快速切换/关闭抽屉后旧响应覆盖
const currentDetailId = ref<string>('')
// 列表、消费者远程搜索、评价详情的请求时序号：仅最新一次请求的响应允许落地
let listSeq = 0
let consumerSeq = 0
let detailSeq = 0
// 正在提交显示/隐藏操作的评价ID，防止重复提交
const submittingMap = reactive<Record<string, boolean>>({})

const queryParams = reactive<AdminReviewQueryParams>({
  pageNum: 1,
  pageSize: 10,
  spuName: undefined,
  orderNo: undefined,
  userId: undefined,
  score: undefined,
  status: undefined
})

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function skuText(item?: { skuName?: string; specText?: string }) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
}

function consumerLabel(item: ConsumerListVo) {
  if (!item) return ''
  return (item.nickname || '未命名用户') + (item.phone ? '（' + item.phone + '）' : '')
}

function searchConsumers(keyword?: string) {
  const kw = (keyword || '').trim()
  const params: ConsumerQueryParams = { pageNum: 1, pageSize: 20 }
  if (kw) {
    if (/^\d+$/.test(kw)) {
      params.phone = kw
    } else {
      params.nickname = kw
    }
  }
  const seq = ++consumerSeq
  consumerLoading.value = true
  listConsumer(params).then(response => {
    if (seq !== consumerSeq) return
    consumerOptions.value = response.rows || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    if (seq === consumerSeq) {
      consumerLoading.value = false
    }
  })
}

function getList() {
  const seq = ++listSeq
  loading.value = true
  const params: AdminReviewQueryParams = { ...queryParams }
  if (params.score === '') params.score = undefined
  if (params.status === '') params.status = undefined
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listAdminReviews(params).then(response => {
    if (seq !== listSeq) return
    reviewList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    if (seq === listSeq) {
      loading.value = false
    }
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  dateRange.value = []
  queryParams.userId = undefined
  queryParams.score = undefined
  queryParams.status = undefined
  handleQuery()
}

// 使进行中的详情请求失效（快速切换详情或关闭抽屉时调用）
function invalidateDetail() {
  detailSeq++
  currentDetailId.value = ''
  detailLoading.value = false
}

function loadDetail(reviewId: string) {
  const seq = ++detailSeq
  currentDetailId.value = reviewId
  detailLoading.value = true
  getAdminReview(reviewId).then(response => {
    // 仅当前最新请求且抽屉仍打开并指向同一评价时才允许覆盖详情
    if (seq !== detailSeq || !detailOpen.value || currentDetailId.value !== reviewId) return
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    if (seq === detailSeq) {
      detailLoading.value = false
    }
  })
}

function openDetail(row: AdminReviewListVo) {
  if (!row.reviewId) return
  detailOpen.value = true
  detail.value = {}
  loadDetail(row.reviewId)
}

function isSubmitting(reviewId?: string) {
  return !!(reviewId && submittingMap[String(reviewId)])
}

function handleStatus(row: AdminReviewListVo | AdminReviewDetailVo, status: number) {
  const reviewId = (row as any).reviewId
  if (!reviewId) return
  const key = String(reviewId)
  if (submittingMap[key]) return
  const actionText = status === 1 ? '显示' : '隐藏'
  const message = status === 1
    ? '确认显示该评价吗？显示后该评价将在商品详情、公开评价列表及评价统计中展示。'
    : '确认隐藏该评价吗？隐藏后该评价不会在消费者端公开展示（评价总数与平均分同步排除），但不会删除评价记录。'
  proxy.$modal.confirm(message).then(() => {
    if (submittingMap[key]) return
    submittingMap[key] = true
    changeReviewStatus({ reviewId, status }).then(() => {
      proxy.$modal.msgSuccess('评价已' + actionText)
      // 仅刷新最新列表；若抽屉仍展示该评价，再刷新当前详情，不覆盖其他评价记录
      getList()
      if (detailOpen.value && currentDetailId.value === reviewId) {
        loadDetail(reviewId)
      }
    }).catch(() => {
      // 请求异常已由全局拦截器提示
    }).finally(() => {
      submittingMap[key] = false
    })
  }).catch(() => {
    // 取消操作
  })
}

// 关闭抽屉时立即使未完成的详情请求失效，并清空当前详情
watch(detailOpen, (open: boolean) => {
  if (!open) {
    invalidateDetail()
    detail.value = {}
  }
})

searchConsumers('')
getList()
</script>

<style lang="scss">
.dd-review-page,
.dd-review-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-review-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-review-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-review-page .goods-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dd-review-page .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  flex-shrink: 0;
  display: block;
}

.dd-review-page .goods-meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.dd-review-page .goods-name {
  font-size: 13px;
  color: var(--el-text-color-primary);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dd-review-page .image-slot,
.dd-review-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-review-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-review-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-review-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-review-drawer .content-full {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}

.dd-review-drawer .detail-thumb {
  width: 88px;
  height: 88px;
  border-radius: 6px;
  display: block;
}

.dd-review-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-review-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
