<template>
  <div class="app-container dd-leader-delivery-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="自提点" prop="pickupPointId">
        <el-select v-model="queryParams.pickupPointId" placeholder="本人负责的自提点" clearable style="width: 200px">
          <el-option
            v-for="item in pickupOptions"
            :key="item.id"
            :label="item.pointName || ''"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="提货日期" prop="pickupDate">
        <el-date-picker
          v-model="queryParams.pickupDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择提货日期"
          clearable
          style="width: 160px"
        />
      </el-form-item>
      <el-form-item label="配送状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="配送状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_delivery_batch_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <span class="page-tip">仅展示当前账号负责自提点的配送批次，确认收货前请核对到货商品及数量</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="batchList" border>
      <el-table-column prop="batchNo" label="批次编号" min-width="190" show-overflow-tooltip />
      <el-table-column prop="pickupPointName" label="自提点" min-width="140" show-overflow-tooltip />
      <el-table-column prop="pickupDate" label="提货日期" width="110" align="center" />
      <el-table-column label="商品总件数" width="110" align="right">
        <template #default="scope">
          <span class="qty-strong">{{ scope.row.totalQuantity ?? 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="orderCount" label="订单数量" width="90" align="right" />
      <el-table-column label="发货时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.dispatchTime ? parseTime(scope.row.dispatchTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="收货状态" width="110" align="center">
        <template #default="scope">
          <dict-tag :options="dd_delivery_batch_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="收货时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.receiveTime ? parseTime(scope.row.receiveTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:leaderDelivery:query']"
          >查看详情</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="primary"
            icon="CircleCheck"
            :loading="receivingId === scope.row.batchId"
            :disabled="receivingId !== ''"
            @click="handleReceive(scope.row)"
            v-hasPermi="['dd:leaderDelivery:receive']"
          >确认收货</el-button>
          <el-button
            v-if="scope.row.status === 1 || scope.row.status === 2"
            link
            type="primary"
            icon="Warning"
            @click="goFeedback(scope.row)"
            v-hasPermi="['dd:leaderFeedback:add']"
          >异常反馈</el-button>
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

    <!-- 批次详情（重点展示应收货商品清单） -->
    <el-drawer title="配送批次详情" v-model="detailOpen" size="780px" append-to-body class="dd-leader-delivery-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.batchId">
          <div class="detail-section-title">配送批次及自提点信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="批次编号">{{ detail.batchNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货状态">
              <dict-tag :options="dd_delivery_batch_status" :value="detail.status" />
            </el-descriptions-item>
            <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点联系人">{{ detail.pickupPointContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.pickupPointContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单数量">{{ detail.orderCount ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="商品总件数">{{ detail.totalQuantity ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="配送备注" :span="2">{{ detail.remark || '无' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">应收货商品清单（按SKU汇总）</div>
          <el-table :data="detail.skuList || []" border size="small">
            <el-table-column label="图片" width="70" align="center">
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
            <el-table-column prop="spuName" label="商品名称" min-width="160" show-overflow-tooltip />
            <el-table-column label="规格 / SKU" min-width="140" show-overflow-tooltip>
              <template #default="scope">
                <span>{{ skuText(scope.row) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="unitName" label="销售单位" width="85" align="center" />
            <el-table-column label="应收货数量" width="105" align="right">
              <template #default="scope">
                <span class="qty-strong">{{ scope.row.quantity ?? 0 }}</span>
              </template>
            </el-table-column>
          </el-table>
          <div class="detail-tip">以上为应收货数量，请按实际到货商品逐一核对；本页面仅记录确认收货结果，不登记实收差异。</div>

          <div class="detail-section-title">关联订单</div>
          <el-table :data="detail.orders || []" border size="small">
            <el-table-column prop="orderNo" label="订单编号" min-width="170" show-overflow-tooltip />
            <el-table-column prop="consumerNickname" label="消费者" min-width="100" show-overflow-tooltip>
              <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
            </el-table-column>
            <el-table-column prop="totalQuantity" label="件数" width="65" align="right" />
            <el-table-column label="订单状态" width="95" align="center">
              <template #default="scope">
                <dict-tag :options="dd_order_status" :value="scope.row.orderStatus" />
              </template>
            </el-table-column>
            <el-table-column label="发货时间" width="150" align="center">
              <template #default="scope">
                <span>{{ scope.row.deliveryTime ? parseTime(scope.row.deliveryTime) : '—' }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="detail-section-title">配送时间及收货时间</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="创建时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="发货时间">{{ detail.dispatchTime ? parseTime(detail.dispatchTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货时间">{{ detail.receiveTime ? parseTime(detail.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货团长">{{ detail.receiveLeaderName || '—' }}</el-descriptions-item>
          </el-descriptions>
        </template>
        <div v-else class="detail-empty">暂无批次详情</div>
      </div>
      <template #footer>
        <el-button
          v-if="detail.batchId && detail.status === 1"
          type="primary"
          :loading="receivingId === detail.batchId"
          :disabled="receivingId !== ''"
          @click="handleReceive(detail)"
          v-hasPermi="['dd:leaderDelivery:receive']"
        >确认收货</el-button>
        <el-button
          v-if="detail.batchId && (detail.status === 1 || detail.status === 2)"
          type="primary"
          plain
          @click="goFeedback(detail)"
          v-hasPermi="['dd:leaderFeedback:add']"
        >异常反馈</el-button>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdLeaderDelivery">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import { listLeaderDeliveryBatches, getLeaderDeliveryBatch, receiveLeaderDeliveryBatch } from '@/api/dd/delivery'
import { listLeaderPickupPoints } from '@/api/dd/pickup'
import type {
  DeliveryBatchListVo,
  DeliveryBatchDetailVo,
  DeliverySkuSummaryVo,
  LeaderDeliveryBatchQueryParams
} from '@/types/api/dd/delivery'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const route = useRoute()
const { dd_delivery_batch_status, dd_order_status } = proxy.useDict(
  'dd_delivery_batch_status',
  'dd_order_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const pickupOptions = ref<PickupPointListVo[]>([])
const batchList = ref<DeliveryBatchListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<DeliveryBatchDetailVo>({})
const receivingId = ref<string>('')

const queryParams = reactive<LeaderDeliveryBatchQueryParams>({
  pageNum: 1,
  pageSize: 10,
  pickupPointId: undefined,
  pickupDate: undefined,
  status: undefined
})

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function skuText(item?: DeliverySkuSummaryVo) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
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
  const params: LeaderDeliveryBatchQueryParams = { ...queryParams }
  if (params.pickupDate === '') params.pickupDate = undefined
  if (params.status === '') params.status = undefined
  listLeaderDeliveryBatches(params).then(response => {
    batchList.value = response.rows || []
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
  queryParams.pickupPointId = undefined
  queryParams.pickupDate = undefined
  queryParams.status = undefined
  handleQuery()
}

function loadDetail(batchId: string, showLoading: boolean) {
  if (showLoading) {
    detailLoading.value = true
  }
  getLeaderDeliveryBatch(batchId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

function openDetail(row: DeliveryBatchListVo) {
  detailOpen.value = true
  detail.value = {}
  if (!row.batchId) return
  loadDetail(row.batchId, true)
}

function handleReceive(row: DeliveryBatchListVo | DeliveryBatchDetailVo) {
  const batchId = (row as any).batchId
  const batchNo = row.batchNo || ''
  if (!batchId || receivingId.value) return
  proxy.$modal.confirm(
    '请先核对到货商品的品种、数量及质量，确认全部无误后再确认收货。\n确认后批次"' + batchNo + '"将标记为已收货，关联订单进入待自提并生成提货码；如商品不符合收货条件，请勿确认收货并联系平台处理。'
  ).then(() => {
    if (receivingId.value) return
    receivingId.value = batchId
    receiveLeaderDeliveryBatch(batchId).then(() => {
      proxy.$modal.msgSuccess('确认收货成功，关联订单已进入待自提状态')
      getList()
      if (detailOpen.value && detail.value.batchId === batchId) {
        loadDetail(batchId, false)
      }
    }).catch(() => {
      // 请求异常已由全局拦截器提示；状态可能已变化，刷新列表与详情
      getList()
      if (detailOpen.value && detail.value.batchId === batchId) {
        loadDetail(batchId, false)
      }
    }).finally(() => {
      receivingId.value = ''
    })
  }).catch(() => {
    // 取消操作
  })
}

function goFeedback(row: DeliveryBatchListVo | DeliveryBatchDetailVo) {
  const batchId = (row as any).batchId
  if (!batchId) return
  // 自动带入当前配送批次，进入配送异常反馈页后直接打开新增反馈弹窗
  proxy.$router.push({ path: '/leader-center/feedback', query: { batchId } })
}

// 支持工作台通过路由查询参数带入批次状态筛选（0待配送 1配送中 2已收货）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新数据
function applyRouteQuery(query: Record<string, any>) {
  const status = queryValue(query, 'status')
  if (!['0', '1', '2'].includes(status)) return false
  queryParams.status = status
  queryParams.pageNum = 1
  return true
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/leader-center/delivery', applyRouteQuery, getList)

loadPickupOptions()
getList()
</script>

<style lang="scss">
.dd-leader-delivery-page,
.dd-leader-delivery-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-delivery-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-leader-delivery-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-leader-delivery-page .qty-strong,
.dd-leader-delivery-drawer .qty-strong {
  font-weight: 600;
  color: var(--el-text-color-primary);
  font-variant-numeric: tabular-nums;
}

.dd-leader-delivery-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-leader-delivery-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-leader-delivery-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-leader-delivery-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-leader-delivery-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-leader-delivery-drawer .detail-tip {
  margin-top: 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-leader-delivery-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
