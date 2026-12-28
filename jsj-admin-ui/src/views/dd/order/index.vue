<template>
  <div class="app-container dd-order-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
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
          style="width: 200px"
        >
          <el-option
            v-for="item in consumerOptions"
            :key="item.id"
            :label="consumerLabel(item)"
            :value="item.id"
          />
        </el-select>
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
          style="width: 200px"
        >
          <el-option
            v-for="item in pickupOptions"
            :key="item.id"
            :label="pickupLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="订单状态" prop="orderStatus">
        <el-select v-model="queryParams.orderStatus" placeholder="订单状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_order_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="支付状态" prop="payStatus">
        <el-select v-model="queryParams.payStatus" placeholder="支付状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_pay_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="下单时间" prop="dateRange">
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
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="orderList" border>
      <el-table-column prop="orderNo" label="订单编号" min-width="190" show-overflow-tooltip />
      <el-table-column label="消费者" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.consumerNickname || '—' }}</span>
          <span class="sub-text" v-if="scope.row.consumerPhone">（{{ scope.row.consumerPhone }}）</span>
        </template>
      </el-table-column>
      <el-table-column prop="pickupPointName" label="自提点" min-width="160" show-overflow-tooltip />
      <el-table-column prop="totalQuantity" label="商品总数量" width="100" align="right" />
      <el-table-column label="订单金额" width="120" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.totalAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="实付金额" width="120" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="订单状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_order_status" :value="scope.row.orderStatus" />
        </template>
      </el-table-column>
      <el-table-column label="支付状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_pay_status" :value="scope.row.payStatus" />
        </template>
      </el-table-column>
      <el-table-column prop="pickupDate" label="提货日期" width="110" align="center">
        <template #default="scope">
          <span>{{ scope.row.pickupDate || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="下单时间" width="165" align="center">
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
            v-hasPermi="['dd:order:query']"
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

    <!-- 订单详情（只读，抽屉分区展示） -->
    <el-drawer title="订单详情" v-model="detailOpen" size="760px" append-to-body class="dd-order-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="order.orderId">
          <div class="detail-section-title">订单基础信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单编号" :span="2">{{ order.orderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单状态">
              <dict-tag :options="dd_order_status" :value="order.orderStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="支付状态">
              <dict-tag :options="dd_pay_status" :value="order.payStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="商品总数量">{{ order.totalQuantity ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ order.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="提货码（脱敏）">{{ order.pickupCode || '—' }}</el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ order.createTime ? parseTime(order.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单备注" :span="2">{{ order.remark || '无' }}</el-descriptions-item>
            <el-descriptions-item label="取消原因" :span="2" v-if="order.cancelReason || order.cancelTime">
              {{ order.cancelReason || '—' }}{{ order.cancelTime ? '（' + parseTime(order.cancelTime) + '）' : '' }}
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">消费者信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="用户ID">{{ detail.consumerId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="昵称">{{ detail.consumerNickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号（脱敏）">{{ detail.consumerPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="账号状态">
              <dict-tag :options="dd_common_status" :value="detail.consumerStatus" />
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">自提点快照</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="自提点名称">{{ order.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ order.pickupContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ order.pickupContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点ID">{{ order.pickupPointId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ order.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">商品明细（下单时快照）</div>
          <el-table :data="orderItems" border size="small">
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
            <el-table-column prop="spuName" label="商品名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="规格 / SKU" min-width="150" show-overflow-tooltip>
              <template #default="scope">
                <span>{{ skuText(scope.row) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="unitName" label="单位" width="70" align="center" />
            <el-table-column label="成交单价" width="105" align="right">
              <template #default="scope">
                <span class="amount-text">{{ formatCent(scope.row.unitPriceCent) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="70" align="right" />
            <el-table-column label="小计" width="110" align="right">
              <template #default="scope">
                <span class="amount-text">{{ formatCent(scope.row.amountCent) }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="detail-section-title">支付及金额信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单金额">{{ formatCent(order.totalAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="实际支付金额">{{ formatCent(order.paidAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="已退款金额">{{ formatCent(order.refundAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ order.payTime ? parseTime(order.payTime) : '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">订单状态及业务时间记录</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="创建时间">{{ order.createTime ? parseTime(order.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ order.payTime ? parseTime(order.payTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="发货时间">{{ order.deliveryTime ? parseTime(order.deliveryTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点收货时间">{{ order.receiveTime ? parseTime(order.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ order.finishTime ? parseTime(order.finishTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="核销时间">{{ order.verifyTime ? parseTime(order.verifyTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="取消时间">{{ order.cancelTime ? parseTime(order.cancelTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="更新时间" :span="2">{{ order.updateTime ? parseTime(order.updateTime) : '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">后台订单管理仅提供查询与详情查看，不开放修改订单状态、修改金额或强制支付操作。</div>
        </template>
        <div v-else class="detail-empty">暂无订单详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdOrder">
import { useRoute } from 'vue-router'
import { listOrder, getOrder } from '@/api/dd/order'
import { listConsumer } from '@/api/dd/consumer'
import { listPickupPoint } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type { AdminOrderListVo, AdminOrderQueryParams, AdminOrderDetailVo, AdminOrderDetailInner, AdminOrderItemVo } from '@/types/api/dd/order'
import type { ConsumerListVo, ConsumerQueryParams } from '@/types/api/dd/consumer'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance()
const { dd_order_status, dd_pay_status, dd_common_status } = proxy.useDict(
  'dd_order_status',
  'dd_pay_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const orderList = ref<AdminOrderListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const consumerOptions = ref<ConsumerListVo[]>([])
const consumerLoading = ref<boolean>(false)
const pickupOptions = ref<PickupPointListVo[]>([])
const pickupLoading = ref<boolean>(false)

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<AdminOrderDetailVo>({})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined as string | undefined,
  userId: undefined as string | undefined,
  pickupPointId: undefined as string | undefined,
  orderStatus: undefined as string | number | undefined,
  payStatus: undefined as string | number | undefined,
  pickupDate: undefined as string | undefined
})

const order = computed<AdminOrderDetailInner>(() => detail.value.order || {})
const orderItems = computed<AdminOrderItemVo[]>(() => order.value.items || [])

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function consumerLabel(item: ConsumerListVo) {
  if (!item) return ''
  return (item.nickname || '未命名用户') + (item.phone ? '（' + item.phone + '）' : '')
}

function pickupLabel(item: PickupPointListVo) {
  if (!item) return ''
  return item.pointCode ? (item.pointName || '') + '（' + item.pointCode + '）' : (item.pointName || '')
}

function skuText(item: AdminOrderItemVo) {
  const parts = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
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
  consumerLoading.value = true
  listConsumer(params).then(response => {
    consumerOptions.value = response.rows || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    consumerLoading.value = false
  })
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

function getList() {
  loading.value = true
  const params: AdminOrderQueryParams = { ...queryParams }
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listOrder(params).then(response => {
    orderList.value = response.rows || []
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
  queryParams.userId = undefined
  queryParams.pickupPointId = undefined
  handleQuery()
}

function openDetail(row: AdminOrderListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getOrder(row.orderId as string).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

searchConsumers('')
searchPickupPoints('')
const route = useRoute()

// 支持工作台通过路由查询参数带入订单状态/支付状态筛选
const routeOrderStatus = route.query && route.query.orderStatus
if (routeOrderStatus !== undefined && routeOrderStatus !== null && routeOrderStatus !== ''
  && ['0', '1', '2', '3', '4', '5', '6'].includes(String(routeOrderStatus))) {
  queryParams.orderStatus = String(routeOrderStatus)
}
const routePayStatus = route.query && route.query.payStatus
if (routePayStatus !== undefined && routePayStatus !== null && routePayStatus !== ''
  && ['0', '1', '2'].includes(String(routePayStatus))) {
  queryParams.payStatus = String(routePayStatus)
}

getList()
</script>

<style lang="scss">
.dd-order-page,
.dd-order-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-order-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-order-page .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-order-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-order-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-order-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-order-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-order-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-order-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-order-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
