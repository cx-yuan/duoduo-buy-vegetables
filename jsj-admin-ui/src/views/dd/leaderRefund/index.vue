<template>
  <div class="app-container dd-leader-refund-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="退款单号" prop="refundNo">
        <el-input
          v-model="queryParams.refundNo"
          placeholder="请输入退款单号"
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
      <el-form-item label="退款状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="退款状态" clearable style="width: 130px">
          <el-option
            v-for="dict in dd_refund_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="申请时间" prop="dateRange">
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
        <span class="page-tip">仅展示当前账号负责自提点关联的退款申请（只读），不提供审核、退款执行及金额修改操作</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="refundList" border>
      <el-table-column prop="refundNo" label="退款单号" min-width="185" show-overflow-tooltip />
      <el-table-column prop="orderNo" label="订单编号" min-width="180" show-overflow-tooltip />
      <el-table-column label="消费者" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.consumerNickname || '—' }}</span>
          <span class="sub-text" v-if="scope.row.consumerPhone">（{{ scope.row.consumerPhone }}）</span>
        </template>
      </el-table-column>
      <el-table-column prop="pickupPointName" label="自提点" min-width="130" show-overflow-tooltip />
      <el-table-column label="退款商品" min-width="180" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ itemsSummary(scope.row.items) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="退款金额" width="105" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.refundAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="退款原因" min-width="120" show-overflow-tooltip />
      <el-table-column label="退款状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_refund_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="审核意见" min-width="130" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.auditRemark || '—' }}</template>
      </el-table-column>
      <el-table-column label="申请时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="openDetail(scope.row)">详情</el-button>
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

    <!-- 售后记录详情（只读） -->
    <el-drawer title="售后记录详情" v-model="detailOpen" size="760px" append-to-body class="dd-leader-refund-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.refundId">
          <div class="detail-section-title">退款申请信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="退款单号">{{ detail.refundNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款状态">
              <dict-tag :options="dd_refund_status" :value="detail.status" />
            </el-descriptions-item>
            <el-descriptions-item label="申请退款金额">
              <span class="amount-text strong">{{ formatCent(detail.refundAmountCent) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="订单实付金额">{{ formatCent(detail.orderPaidAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单编号">{{ detail.orderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款原因" :span="2">{{ detail.reason || '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款说明" :span="2">
              <span class="content-full">{{ detail.description || '无' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <el-alert
            v-if="detail.waitReason"
            type="warning"
            :closable="false"
            show-icon
            class="detail-alert"
            title="退款进度提示"
            :description="detail.waitReason"
          />

          <div class="detail-section-title">审核及退款进度</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="审核时间">{{ detail.auditTime ? parseTime(detail.auditTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款完成时间">{{ detail.refundTime ? parseTime(detail.refundTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核意见" :span="2">
              <span class="content-full">{{ detail.auditRemark || '—' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="退款凭证" :span="2">
              <span v-if="detail.imageUrls && detail.imageUrls.length > 0">共 {{ detail.imageUrls.length }} 张（仅消费者与平台管理员可查看）</span>
              <span v-else>无</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">消费者信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="昵称">{{ detail.consumerNickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号（脱敏）">{{ detail.consumerPhone || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">退款商品（订单快照）</div>
          <el-table :data="detail.items || []" border size="small">
            <el-table-column label="图片" width="66" align="center">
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
            <el-table-column prop="spuName" label="商品名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="规格 / SKU" min-width="140" show-overflow-tooltip>
              <template #default="scope">
                <span>{{ skuText(scope.row) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="unitName" label="单位" width="70" align="center" />
            <el-table-column label="成交单价" width="100" align="right">
              <template #default="scope">
                <span class="amount-text">{{ formatCent(scope.row.unitPriceCent) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="65" align="right" />
            <el-table-column label="小计" width="105" align="right">
              <template #default="scope">
                <span class="amount-text">{{ formatCent(scope.row.amountCent) }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="detail-section-title">自提点及订单信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ detail.pickupContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.pickupContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单状态">
              <dict-tag :options="dd_order_status" :value="detail.orderStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="支付状态">
              <dict-tag :options="dd_pay_status" :value="detail.payStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="商品总数量">{{ detail.totalQuantity ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">团长端售后记录仅提供所属自提点查询与详情查看，不提供审核、执行退款、修改退款金额或库存操作。</div>
        </template>
        <div v-else class="detail-empty">暂无售后详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdLeaderRefund">
import { listLeaderRefunds, getLeaderRefund } from '@/api/dd/refund'
import { listLeaderPickupPoints } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  LeaderRefundListVo,
  LeaderRefundQueryParams,
  LeaderRefundDetailVo
} from '@/types/api/dd/refund'
import type { AdminOrderItemVo } from '@/types/api/dd/order'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const { dd_refund_status, dd_order_status, dd_pay_status } = proxy.useDict(
  'dd_refund_status',
  'dd_order_status',
  'dd_pay_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const refundList = ref<LeaderRefundListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])
const pickupOptions = ref<PickupPointListVo[]>([])

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<LeaderRefundDetailVo>({})

const queryParams = reactive<LeaderRefundQueryParams>({
  pageNum: 1,
  pageSize: 10,
  refundNo: undefined,
  orderNo: undefined,
  pickupPointId: undefined,
  status: undefined
})

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function skuText(item?: AdminOrderItemVo) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
}

function itemsSummary(items?: AdminOrderItemVo[]) {
  if (!items || items.length === 0) return '—'
  const first = items[0]
  const name = first.spuName || '商品'
  const qty = first.quantity ?? 0
  return items.length > 1 ? name + ' ×' + qty + ' 等' + items.length + '种商品' : name + ' ×' + qty
}

function loadPickupOptions() {
  listLeaderPickupPoints().then(response => {
    pickupOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function getList() {
  loading.value = true
  const params: LeaderRefundQueryParams = { ...queryParams }
  if (params.status === '') params.status = undefined
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listLeaderRefunds(params).then(response => {
    refundList.value = response.rows || []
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
  queryParams.status = undefined
  handleQuery()
}

function openDetail(row: LeaderRefundListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  if (!row.refundId) {
    detailLoading.value = false
    return
  }
  getLeaderRefund(row.refundId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

loadPickupOptions()
getList()
</script>

<style lang="scss">
.dd-leader-refund-page,
.dd-leader-refund-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-refund-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-leader-refund-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-leader-refund-page .amount-text,
.dd-leader-refund-drawer .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-leader-refund-drawer .amount-text.strong {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.dd-leader-refund-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-leader-refund-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-leader-refund-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-leader-refund-drawer .detail-alert {
  margin-top: 10px;
}

.dd-leader-refund-drawer .content-full {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}

.dd-leader-refund-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-leader-refund-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-leader-refund-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-leader-refund-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
