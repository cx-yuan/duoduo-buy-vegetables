<template>
  <div class="app-container dd-leader-order-page">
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
      <el-form-item label="自提点" prop="pickupPointId">
        <el-select v-model="queryParams.pickupPointId" placeholder="本人负责的自提点" clearable style="width: 190px">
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
      <el-form-item label="订单状态" prop="orderStatus">
        <el-select v-model="queryParams.orderStatus" placeholder="订单状态" clearable style="width: 130px">
          <el-option
            v-for="dict in orderStatusOptions"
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
        <span class="page-tip">仅展示当前账号负责自提点的待自提及已完成订单，默认待自提订单优先</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="orderList" border>
      <el-table-column prop="orderNo" label="订单编号" min-width="185" show-overflow-tooltip />
      <el-table-column label="消费者昵称" min-width="120" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
      </el-table-column>
      <el-table-column prop="pickupPointName" label="自提点" min-width="140" show-overflow-tooltip />
      <el-table-column prop="totalQuantity" label="商品数量" width="90" align="right" />
      <el-table-column label="实付金额" width="110" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="pickupDate" label="提货日期" width="110" align="center" />
      <el-table-column label="订单状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_order_status" :value="scope.row.orderStatus" />
        </template>
      </el-table-column>
      <el-table-column label="售后状态" width="100" align="center">
        <template #default="scope">
          <dict-tag
            v-if="scope.row.refundStatus !== null && scope.row.refundStatus !== undefined"
            :options="dd_refund_status"
            :value="scope.row.refundStatus"
          />
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="收货时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.receiveTime ? parseTime(scope.row.receiveTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:leaderOrder:query']"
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

    <!-- 订单详情（只读，分组展示） -->
    <el-drawer title="订单详情" v-model="detailOpen" size="760px" append-to-body class="dd-leader-order-drawer">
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
            <el-descriptions-item label="下单时间">{{ order.createTime ? parseTime(order.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单备注">{{ order.remark || '无' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">关联售后状态</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="退款状态">
              <dict-tag
                v-if="order.refundStatus !== null && order.refundStatus !== undefined"
                :options="dd_refund_status"
                :value="order.refundStatus"
              />
              <span v-else>无售后申请</span>
            </el-descriptions-item>
            <el-descriptions-item label="退款单号">{{ order.refundNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单已退款金额">{{ formatCent(order.refundAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="退款等待原因">{{ order.refundWaitReason || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">消费者信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="昵称">{{ detail.consumerNickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号（脱敏）">{{ detail.consumerPhone || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">自提点信息（下单快照）</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="自提点名称">{{ order.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ order.pickupContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ order.pickupContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="提货日期">{{ order.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ order.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">商品快照</div>
          <el-table :data="orderItems" border size="small">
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

          <div class="detail-section-title">订单金额和支付信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单金额">{{ formatCent(order.totalAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="实际支付金额">{{ formatCent(order.paidAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="已退款金额">{{ formatCent(order.refundAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ order.payTime ? parseTime(order.payTime) : '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">配送、收货及完成时间</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="发货时间">{{ order.deliveryTime ? parseTime(order.deliveryTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货时间">{{ order.receiveTime ? parseTime(order.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ order.finishTime ? parseTime(order.finishTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="核销时间">{{ order.verifyTime ? parseTime(order.verifyTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ order.createTime ? parseTime(order.createTime) : '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">团长端订单仅提供所属自提点待自提及已完成订单的查询与详情查看，不提供修改状态、取消订单、退款或直接完成订单操作。</div>
        </template>
        <div v-else class="detail-empty">暂无订单详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdLeaderOrder">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import { listLeaderOrders, getLeaderOrder } from '@/api/dd/delivery'
import { listLeaderPickupPoints } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  LeaderOrderListVo,
  LeaderOrderQueryParams,
  LeaderOrderDetailVo,
  LeaderOrderDetailInner,
  LeaderOrderItemVo
} from '@/types/api/dd/delivery'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const route = useRoute()
const { dd_order_status, dd_pay_status, dd_refund_status } = proxy.useDict('dd_order_status', 'dd_pay_status', 'dd_refund_status')
const baseUrl = import.meta.env.VITE_APP_BASE_API

const pickupOptions = ref<PickupPointListVo[]>([])
const orderList = ref<LeaderOrderListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<LeaderOrderDetailVo>({})

const queryParams = reactive<LeaderOrderQueryParams>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  pickupPointId: undefined,
  pickupDate: undefined,
  orderStatus: undefined
})

// 团长端仅支持待自提(3)、已完成(4)筛选
const orderStatusOptions = computed(() => {
  const list = dd_order_status.value || []
  return list.filter((item: any) => String(item.value) === '3' || String(item.value) === '4')
})

const order = computed<LeaderOrderDetailInner>(() => detail.value.order || {})
const orderItems = computed<LeaderOrderItemVo[]>(() => order.value.items || [])

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function skuText(item: LeaderOrderItemVo) {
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
  const params: LeaderOrderQueryParams = { ...queryParams }
  if (params.pickupDate === '') params.pickupDate = undefined
  if (params.orderStatus === '') params.orderStatus = undefined
  listLeaderOrders(params).then(response => {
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
  queryParams.pickupPointId = undefined
  queryParams.pickupDate = undefined
  queryParams.orderStatus = undefined
  handleQuery()
}

function openDetail(row: LeaderOrderListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  if (!row.orderId) {
    detailLoading.value = false
    return
  }
  getLeaderOrder(row.orderId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

// 支持工作台通过路由查询参数带入订单状态筛选（仅支持 3待自提 4已完成）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新数据
function applyRouteQuery(query: Record<string, any>) {
  const orderStatus = queryValue(query, 'orderStatus')
  if (!['3', '4'].includes(orderStatus)) return false
  queryParams.orderStatus = orderStatus
  queryParams.pageNum = 1
  return true
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/leader-center/order', applyRouteQuery, getList)

loadPickupOptions()
getList()
</script>

<style lang="scss">
.dd-leader-order-page,
.dd-leader-order-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-order-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-leader-order-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-leader-order-page .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-leader-order-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-leader-order-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-leader-order-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-leader-order-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-leader-order-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-leader-order-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-leader-order-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
