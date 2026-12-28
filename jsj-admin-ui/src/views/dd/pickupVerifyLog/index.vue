<template>
  <div class="app-container dd-verify-log-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="88px">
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
          style="width: 190px"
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
      <el-form-item label="核销团长" prop="leaderId">
        <el-select v-model="queryParams.leaderId" placeholder="选择核销团长" clearable filterable style="width: 170px">
          <el-option
            v-for="item in leaderOptions"
            :key="item.id"
            :label="leaderLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="核销时间" prop="dateRange">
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
        <span class="page-tip">核销记录仅支持列表及详情查询（只读），与真实订单关联，订单后续进入售后退款流程时原核销记录仍保留</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="logList" border>
      <el-table-column prop="orderNo" label="订单编号" min-width="185" show-overflow-tooltip />
      <el-table-column label="消费者昵称" min-width="120" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
      </el-table-column>
      <el-table-column prop="pickupPointName" label="自提点名称" min-width="150" show-overflow-tooltip />
      <el-table-column label="核销团长" width="110" align="center">
        <template #default="scope">{{ scope.row.leaderName || '—' }}</template>
      </el-table-column>
      <el-table-column prop="totalQuantity" label="商品总数量" width="100" align="right" />
      <el-table-column label="实付金额" width="115" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="pickupCodeMasked" label="提货码（脱敏）" width="130" align="center" />
      <el-table-column label="核销时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.verifyTime ? parseTime(scope.row.verifyTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:pickupVerifyLog:query']"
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

    <!-- 核销记录详情（只读，分区展示） -->
    <el-drawer title="核销记录详情" v-model="detailOpen" size="800px" append-to-body class="dd-verify-log-drawer">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail.logId">
          <div class="detail-section-title">核销信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="核销时间">{{ detail.verifyTime ? parseTime(detail.verifyTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="提货码（脱敏）">{{ detail.pickupCodeMasked || '—' }}</el-descriptions-item>
            <el-descriptions-item label="核销记录ID">{{ detail.logId }}</el-descriptions-item>
            <el-descriptions-item label="订单编号">{{ detail.orderNo || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">核销团长信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="团长姓名">{{ detail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长手机号">{{ detail.leaderPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="后台登录账号">{{ detail.leaderUserName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长ID">{{ detail.leaderId || '—' }}</el-descriptions-item>
          </el-descriptions>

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
              <el-descriptions-item label="订单备注" :span="2">{{ order.remark || '无' }}</el-descriptions-item>
              <el-descriptions-item label="取消原因" :span="2" v-if="order.cancelReason || order.cancelTime">
                {{ order.cancelReason || '—' }}{{ order.cancelTime ? '（' + parseTime(order.cancelTime) + '）' : '' }}
              </el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">消费者信息</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="用户ID">{{ detail.orderDetail?.consumerId || '—' }}</el-descriptions-item>
              <el-descriptions-item label="昵称">{{ detail.orderDetail?.consumerNickname || '—' }}</el-descriptions-item>
              <el-descriptions-item label="手机号（脱敏）">{{ detail.orderDetail?.consumerPhone || '—' }}</el-descriptions-item>
              <el-descriptions-item label="账号状态">
                <dict-tag :options="dd_common_status" :value="detail.orderDetail?.consumerStatus" />
              </el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">商品明细（下单时快照）</div>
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

            <div class="detail-section-title">自提点快照</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="自提点名称">{{ order.pickupPointName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="联系人">{{ order.pickupContactName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="联系电话">{{ order.pickupContactPhone || '—' }}</el-descriptions-item>
              <el-descriptions-item label="自提点ID">{{ order.pickupPointId || '—' }}</el-descriptions-item>
              <el-descriptions-item label="自提地址" :span="2">{{ order.pickupPointAddress || '—' }}</el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">金额与业务时间</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="订单金额">{{ formatCent(order.totalAmountCent) }}</el-descriptions-item>
              <el-descriptions-item label="实际支付金额">{{ formatCent(order.paidAmountCent) }}</el-descriptions-item>
              <el-descriptions-item label="已退款金额">{{ formatCent(order.refundAmountCent) }}</el-descriptions-item>
              <el-descriptions-item label="下单时间">{{ order.createTime ? parseTime(order.createTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="支付时间">{{ order.payTime ? parseTime(order.payTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="发货时间">{{ order.deliveryTime ? parseTime(order.deliveryTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="自提点收货时间">{{ order.receiveTime ? parseTime(order.receiveTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="完成时间">{{ order.finishTime ? parseTime(order.finishTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="核销时间">{{ detail.verifyTime ? parseTime(detail.verifyTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="取消时间">{{ order.cancelTime ? parseTime(order.cancelTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="更新时间" :span="2">{{ order.updateTime ? parseTime(order.updateTime) : '—' }}</el-descriptions-item>
            </el-descriptions>
          </template>

          <div class="detail-tip">后台提货核销记录仅提供查询与详情查看，不开放新增、编辑、删除、撤销核销或手动完成订单操作。</div>
        </template>
        <div v-else class="detail-empty">暂无核销记录详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdPickupVerifyLog">
import { listAdminVerifyLogs, getAdminVerifyLog } from '@/api/dd/verify'
import { listConsumer } from '@/api/dd/consumer'
import { listPickupPoint, listPickupPointLeaderOptions } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  AdminVerifyLogListVo,
  AdminVerifyLogQueryParams,
  AdminVerifyLogDetailVo
} from '@/types/api/dd/verify'
import type { AdminOrderDetailInner, AdminOrderItemVo } from '@/types/api/dd/order'
import type { ConsumerListVo, ConsumerQueryParams } from '@/types/api/dd/consumer'
import type { PickupPointListVo } from '@/types/api/dd/pickup'
import type { LeaderOptionVo } from '@/types/api/dd/leader'

const { proxy } = getCurrentInstance() as any
const { dd_order_status, dd_pay_status, dd_common_status } = proxy.useDict(
  'dd_order_status',
  'dd_pay_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const logList = ref<AdminVerifyLogListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const consumerOptions = ref<ConsumerListVo[]>([])
const consumerLoading = ref<boolean>(false)
const pickupOptions = ref<PickupPointListVo[]>([])
const pickupLoading = ref<boolean>(false)
const leaderOptions = ref<LeaderOptionVo[]>([])

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<AdminVerifyLogDetailVo>({})

const queryParams = reactive<AdminVerifyLogQueryParams>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  userId: undefined,
  pickupPointId: undefined,
  leaderId: undefined
})

const order = computed<AdminOrderDetailInner>(() => (detail.value.orderDetail && detail.value.orderDetail.order) || {})
const orderItems = computed<AdminOrderItemVo[]>(() => order.value.items || [])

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

function consumerLabel(item: ConsumerListVo) {
  if (!item) return ''
  return (item.nickname || '未命名用户') + (item.phone ? '（' + item.phone + '）' : '')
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

function loadLeaderOptions() {
  listPickupPointLeaderOptions().then(response => {
    leaderOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function getList() {
  loading.value = true
  const params: AdminVerifyLogQueryParams = { ...queryParams }
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listAdminVerifyLogs(params).then(response => {
    logList.value = response.rows || []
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
  queryParams.leaderId = undefined
  handleQuery()
}

function openDetail(row: AdminVerifyLogListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  if (!row.logId) {
    detailLoading.value = false
    return
  }
  getAdminVerifyLog(row.logId).then(response => {
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    detailLoading.value = false
  })
}

searchConsumers('')
searchPickupPoints('')
loadLeaderOptions()
getList()
</script>

<style lang="scss">
.dd-verify-log-page,
.dd-verify-log-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-verify-log-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-verify-log-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-verify-log-page .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-verify-log-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-verify-log-drawer .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-verify-log-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-verify-log-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-verify-log-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-verify-log-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-verify-log-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
