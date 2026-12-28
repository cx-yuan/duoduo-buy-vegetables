<template>
  <div class="app-container dd-delivery-page">
    <el-tabs v-model="activeTab" class="delivery-tabs">
      <!-- ==================== 待配送订单 ==================== -->
      <el-tab-pane label="待配送订单" name="pending">
        <el-form :model="pendingQuery" ref="pendingQueryRef" :inline="true" v-show="showSearch" label-width="80px">
          <el-form-item label="自提点" prop="pickupPointId">
            <el-select
              v-model="pendingQuery.pickupPointId"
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
          <el-form-item label="提货日期" prop="pickupDate">
            <el-date-picker
              v-model="pendingQuery.pickupDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择提货日期"
              clearable
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handlePendingQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetPendingQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <span class="page-tip">仅汇总已支付、待配送且尚未分配配送批次的订单，商品明细按下单快照按SKU聚合</span>
          </el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getPendingList"></right-toolbar>
        </el-row>

        <el-table v-loading="pendingLoading" :data="pendingList" border :row-key="pendingRowKey">
          <el-table-column type="expand">
            <template #default="scope">
              <div class="expand-wrap">
                <div class="expand-title">商品配送明细（按SKU汇总）</div>
                <el-table :data="scope.row.skuList || []" border size="small">
                  <el-table-column label="图片" width="66" align="center">
                    <template #default="skuScope">
                      <el-image
                        v-if="skuScope.row.imageUrl"
                        :src="resolveImageUrl(skuScope.row.imageUrl)"
                        :preview-src-list="[resolveImageUrl(skuScope.row.imageUrl)]"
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
                  <el-table-column prop="spuName" label="商品名称" min-width="180" show-overflow-tooltip />
                  <el-table-column label="规格 / SKU" min-width="160" show-overflow-tooltip>
                    <template #default="skuScope">
                      <span>{{ skuText(skuScope.row) }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="unitName" label="销售单位" width="90" align="center" />
                  <el-table-column prop="quantity" label="配送数量" width="100" align="right" />
                </el-table>
                <div v-if="!scope.row.skuList || scope.row.skuList.length === 0" class="expand-empty">暂无商品明细</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="pickupPointName" label="自提点名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="pickupPointAddress" label="自提点地址" min-width="200" show-overflow-tooltip />
          <el-table-column prop="pickupDate" label="预计提货日期" width="120" align="center" />
          <el-table-column prop="orderCount" label="待配送订单数" width="115" align="right" />
          <el-table-column prop="totalQuantity" label="商品总件数" width="105" align="right" />
          <el-table-column label="操作" width="190" align="center" fixed="right" class-name="small-padding fixed-width">
            <template #default="scope">
              <el-button
                link
                type="primary"
                icon="View"
                @click="openPendingOrders(scope.row)"
                v-hasPermi="['dd:delivery:query']"
              >查看订单</el-button>
              <el-button
                link
                type="primary"
                icon="Plus"
                @click="openCreateDialog(scope.row)"
                v-hasPermi="['dd:delivery:create']"
              >创建批次</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination
          v-show="pendingTotal > 0"
          :total="pendingTotal"
          v-model:page="pendingQuery.pageNum"
          v-model:limit="pendingQuery.pageSize"
          @pagination="getPendingList"
        />
      </el-tab-pane>

      <!-- ==================== 配送批次 ==================== -->
      <el-tab-pane label="配送批次" name="batch">
        <el-form :model="batchQuery" ref="batchQueryRef" :inline="true" v-show="showSearch" label-width="80px">
          <el-form-item label="批次编号" prop="batchNo">
            <el-input
              v-model="batchQuery.batchNo"
              placeholder="请输入配送批次编号"
              clearable
              style="width: 190px"
              @keyup.enter="handleBatchQuery"
            />
          </el-form-item>
          <el-form-item label="自提点" prop="pickupPointId">
            <el-select
              v-model="batchQuery.pickupPointId"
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
          <el-form-item label="提货日期" prop="pickupDate">
            <el-date-picker
              v-model="batchQuery.pickupDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择提货日期"
              clearable
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item label="配送状态" prop="status">
            <el-select v-model="batchQuery.status" placeholder="配送状态" clearable style="width: 140px">
              <el-option
                v-for="dict in dd_delivery_batch_status"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleBatchQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetBatchQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getBatchList"></right-toolbar>
        </el-row>

        <el-table v-loading="batchLoading" :data="batchList" border>
          <el-table-column prop="batchNo" label="批次编号" min-width="190" show-overflow-tooltip />
          <el-table-column prop="pickupPointName" label="自提点" min-width="150" show-overflow-tooltip />
          <el-table-column prop="pickupDate" label="提货日期" width="110" align="center" />
          <el-table-column prop="orderCount" label="订单数量" width="90" align="right" />
          <el-table-column prop="totalQuantity" label="商品总件数" width="100" align="right" />
          <el-table-column label="配送状态" width="100" align="center">
            <template #default="scope">
              <dict-tag :options="dd_delivery_batch_status" :value="scope.row.status" />
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="165" align="center">
            <template #default="scope">
              <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="发货时间" width="165" align="center">
            <template #default="scope">
              <span>{{ scope.row.dispatchTime ? parseTime(scope.row.dispatchTime) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="收货时间" width="165" align="center">
            <template #default="scope">
              <span>{{ scope.row.receiveTime ? parseTime(scope.row.receiveTime) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" align="center" fixed="right" class-name="small-padding fixed-width">
            <template #default="scope">
              <el-button
                link
                type="primary"
                icon="View"
                @click="openBatchDetail(scope.row)"
                v-hasPermi="['dd:delivery:query']"
              >详情</el-button>
              <el-button
                v-if="scope.row.status === 0"
                link
                type="primary"
                icon="Promotion"
                :loading="dispatchingId === scope.row.batchId"
                :disabled="dispatchingId !== ''"
                @click="handleDispatch(scope.row)"
                v-hasPermi="['dd:delivery:dispatch']"
              >确认发货</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination
          v-show="batchTotal > 0"
          :total="batchTotal"
          v-model:page="batchQuery.pageNum"
          v-model:limit="batchQuery.pageSize"
          @pagination="getBatchList"
        />
      </el-tab-pane>
    </el-tabs>

    <!-- 待配送分组订单弹窗（查看具体订单） -->
    <el-dialog title="待配送订单明细" v-model="pendingOrdersOpen" width="860px" append-to-body class="dd-delivery-dialog">
      <div v-loading="pendingDetailLoading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="自提点名称">{{ pendingDetail.pickupPointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="预计提货日期">{{ pendingDetail.pickupDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点地址" :span="2">{{ pendingDetail.pickupPointAddress || '—' }}</el-descriptions-item>
          <el-descriptions-item label="待配送订单数">{{ pendingDetail.orderCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="商品总件数">{{ pendingDetail.totalQuantity ?? 0 }}</el-descriptions-item>
        </el-descriptions>
        <div class="dialog-section-title">商品配送明细（按SKU汇总）</div>
        <el-table :data="pendingDetail.skuList || []" border size="small">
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
          <el-table-column prop="spuName" label="商品名称" min-width="160" show-overflow-tooltip />
          <el-table-column label="规格 / SKU" min-width="140" show-overflow-tooltip>
            <template #default="scope">
              <span>{{ skuText(scope.row) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="unitName" label="销售单位" width="80" align="center" />
          <el-table-column prop="quantity" label="配送数量" width="90" align="right" />
        </el-table>
        <div class="dialog-section-title">订单清单</div>
        <el-table :data="pendingDetail.orders || []" border size="small">
          <el-table-column prop="orderNo" label="订单编号" min-width="180" show-overflow-tooltip />
          <el-table-column prop="consumerNickname" label="消费者" min-width="110" show-overflow-tooltip>
            <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
          </el-table-column>
          <el-table-column prop="totalQuantity" label="商品件数" width="85" align="right" />
          <el-table-column label="实付金额" width="110" align="right">
            <template #default="scope">
              <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="160" align="center">
            <template #default="scope">
              <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <el-button @click="pendingOrdersOpen = false">关 闭</el-button>
      </template>
    </el-dialog>

    <!-- 创建配送批次弹窗 -->
    <el-dialog title="创建配送批次" v-model="createOpen" width="900px" append-to-body class="dd-delivery-dialog" :close-on-click-modal="false">
      <div v-loading="createDetailLoading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="自提点名称">{{ createDetail.pickupPointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="预计提货日期">{{ createDetail.pickupDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点地址" :span="2">{{ createDetail.pickupPointAddress || '—' }}</el-descriptions-item>
        </el-descriptions>
        <div class="dialog-section-title">商品汇总清单（按SKU汇总）</div>
        <el-table :data="createDetail.skuList || []" border size="small">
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
          <el-table-column prop="spuName" label="商品名称" min-width="160" show-overflow-tooltip />
          <el-table-column label="规格 / SKU" min-width="140" show-overflow-tooltip>
            <template #default="scope">
              <span>{{ skuText(scope.row) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="unitName" label="销售单位" width="80" align="center" />
          <el-table-column prop="quantity" label="配送数量" width="90" align="right" />
        </el-table>

        <div class="dialog-section-title">
          选择订单（已选 {{ selectedOrderIds.length }} / {{ createDetail.orders ? createDetail.orders.length : 0 }} 单）
        </div>
        <el-table
          ref="createOrderTableRef"
          :data="createDetail.orders || []"
          border
          size="small"
          row-key="orderId"
          @selection-change="handleOrderSelectionChange"
        >
          <el-table-column type="selection" width="46" align="center" :selectable="isOrderSelectable" />
          <el-table-column prop="orderNo" label="订单编号" min-width="180" show-overflow-tooltip />
          <el-table-column prop="consumerNickname" label="消费者" min-width="100" show-overflow-tooltip>
            <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
          </el-table-column>
          <el-table-column label="售后标记" width="110" align="center">
            <template #default="scope">
              <el-tag v-if="scope.row.hasActiveRefund" type="warning" size="small">退款处理中</el-tag>
              <span v-else class="sub-text">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="totalQuantity" label="商品件数" width="85" align="right" />
          <el-table-column label="实付金额" width="110" align="right">
            <template #default="scope">
              <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="160" align="center">
            <template #default="scope">
              <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
            </template>
          </el-table-column>
        </el-table>
        <div class="dialog-tip">
          同一批次中的订单必须属于同一自提点、同一提货日期；创建后订单仍为待配送状态，确认发货后才进入配送中；同一订单只能加入一个配送批次；存在待审核或审核通过退款申请的订单不可加入配送批次。
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button
            type="primary"
            :loading="creating"
            :disabled="createDetailLoading || selectedOrderIds.length === 0"
            @click="submitCreateBatch"
          >创建批次（{{ selectedOrderIds.length }} 单）</el-button>
          <el-button :disabled="creating" @click="createOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 配送批次详情抽屉（复用组件，异常反馈详情页同样使用） -->
    <DeliveryBatchDetailDrawer
      ref="batchDetailRef"
      v-model="detailOpen"
      :batch-id="detailBatchId"
      allow-dispatch
      :dispatching="dispatchingId !== '' && dispatchingId === detailBatchId"
      :dispatch-disabled="dispatchingId !== ''"
      @dispatch="handleDispatch"
    />
  </div>
</template>

<script setup lang="ts" name="DdDelivery">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import { listPendingGroups, getPendingGroupDetail, createDeliveryBatch, listDeliveryBatch, dispatchDeliveryBatch } from '@/api/dd/delivery'
import DeliveryBatchDetailDrawer from './components/DeliveryBatchDetailDrawer.vue'
import { listPickupPoint } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  DeliveryPendingGroupVo,
  DeliveryPendingGroupDetailVo,
  DeliverySkuSummaryVo,
  DeliveryPendingQueryParams,
  DeliveryBatchListVo,
  DeliveryBatchDetailVo,
  DeliveryBatchQueryParams
} from '@/types/api/dd/delivery'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const { dd_delivery_batch_status, dd_order_status, dd_common_status } = proxy.useDict(
  'dd_delivery_batch_status',
  'dd_order_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const activeTab = ref<string>('pending')
const showSearch = ref<boolean>(true)

// ---------- 自提点远程选项 ----------
const pickupOptions = ref<PickupPointListVo[]>([])
const pickupLoading = ref<boolean>(false)

// ---------- 待配送订单 ----------
const pendingList = ref<DeliveryPendingGroupVo[]>([])
const pendingTotal = ref<number>(0)
const pendingLoading = ref<boolean>(true)
const pendingQuery = reactive<DeliveryPendingQueryParams>({
  pageNum: 1,
  pageSize: 10,
  pickupPointId: undefined,
  pickupDate: undefined
})

const pendingOrdersOpen = ref<boolean>(false)
const pendingDetailLoading = ref<boolean>(false)
const pendingDetail = ref<DeliveryPendingGroupDetailVo>({})

// ---------- 创建批次 ----------
const createOpen = ref<boolean>(false)
const createDetailLoading = ref<boolean>(false)
const createDetail = ref<DeliveryPendingGroupDetailVo>({})
const createOrderTableRef = ref<any>(null)
const selectedOrderIds = ref<string[]>([])
const creating = ref<boolean>(false)

// ---------- 配送批次 ----------
const batchList = ref<DeliveryBatchListVo[]>([])
const batchTotal = ref<number>(0)
const batchLoading = ref<boolean>(true)
const batchQuery = reactive<DeliveryBatchQueryParams>({
  pageNum: 1,
  pageSize: 10,
  batchNo: undefined,
  pickupPointId: undefined,
  pickupDate: undefined,
  status: undefined
})

const detailOpen = ref<boolean>(false)
const detailBatchId = ref<string>('')
const batchDetailRef = ref<any>(null)
const dispatchingId = ref<string>('')

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function pickupLabel(item: PickupPointListVo) {
  if (!item) return ''
  return item.pointCode ? (item.pointName || '') + '（' + item.pointCode + '）' : (item.pointName || '')
}

function pendingRowKey(row: DeliveryPendingGroupVo) {
  return String(row.pickupPointId) + '-' + String(row.pickupDate)
}

function skuText(item?: DeliverySkuSummaryVo) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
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

// ==================== 待配送订单 ====================

function getPendingList() {
  pendingLoading.value = true
  const params: DeliveryPendingQueryParams = { ...pendingQuery }
  if (params.pickupDate === '') params.pickupDate = undefined
  listPendingGroups(params).then(response => {
    pendingList.value = response.rows || []
    pendingTotal.value = response.total || 0
    pendingLoading.value = false
  }).catch(() => {
    pendingLoading.value = false
  })
}

function handlePendingQuery() {
  pendingQuery.pageNum = 1
  getPendingList()
}

function resetPendingQuery() {
  proxy.resetForm('pendingQueryRef')
  pendingQuery.pickupPointId = undefined
  pendingQuery.pickupDate = undefined
  handlePendingQuery()
}

function openPendingOrders(row: DeliveryPendingGroupVo) {
  pendingOrdersOpen.value = true
  pendingDetailLoading.value = true
  pendingDetail.value = {}
  getPendingGroupDetail(row.pickupPointId as string, row.pickupDate as string).then(response => {
    pendingDetail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    pendingDetailLoading.value = false
  })
}

// ==================== 创建批次 ====================

function openCreateDialog(row: DeliveryPendingGroupVo) {
  createOpen.value = true
  createDetailLoading.value = true
  createDetail.value = {}
  selectedOrderIds.value = []
  getPendingGroupDetail(row.pickupPointId as string, row.pickupDate as string).then(response => {
    const data: DeliveryPendingGroupDetailVo = response.data || {}
    createDetail.value = data
    const orders = data.orders || []
    // 默认全选该分组下可加入批次的待配送订单（存在进行中退款申请的订单不可选），管理员可取消部分订单
    nextTick(() => {
      const table = createOrderTableRef.value
      const selectableOrders = orders.filter(order => !order.hasActiveRefund)
      if (table) {
        selectableOrders.forEach(order => {
          table.toggleRowSelection(order, true)
        })
      }
      selectedOrderIds.value = selectableOrders.map(order => order.orderId as string).filter(id => !!id)
    })
  }).catch(() => {
    createOpen.value = false
  }).finally(() => {
    createDetailLoading.value = false
  })
}

function isOrderSelectable(row: any) {
  return !row || !row.hasActiveRefund
}

function handleOrderSelectionChange(selection: any[]) {
  selectedOrderIds.value = (selection || [])
    .map((item: any) => item.orderId)
    .filter((id: any) => id !== undefined && id !== null && id !== '')
}

function submitCreateBatch() {
  if (creating.value || createDetailLoading.value) return
  if (!createDetail.value.pickupPointId || !createDetail.value.pickupDate) {
    proxy.$modal.msgWarning('待配送分组信息不完整，请刷新后重试')
    return
  }
  if (selectedOrderIds.value.length === 0) {
    proxy.$modal.msgWarning('请至少选择一个待配送订单')
    return
  }
  creating.value = true
  createDeliveryBatch({
    pickupPointId: createDetail.value.pickupPointId,
    pickupDate: createDetail.value.pickupDate,
    orderIds: selectedOrderIds.value
  }).then(() => {
    proxy.$modal.msgSuccess('配送批次创建成功，订单仍为待配送状态，确认发货后进入配送中')
    createOpen.value = false
    getPendingList()
    getBatchList()
  }).catch(() => {
    // 请求异常已由全局拦截器提示；可能因并发被其他批次占用，刷新待配送汇总
    getPendingList()
  }).finally(() => {
    creating.value = false
  })
}

// ==================== 配送批次 ====================

function getBatchList() {
  batchLoading.value = true
  const params: DeliveryBatchQueryParams = { ...batchQuery }
  if (params.pickupDate === '') params.pickupDate = undefined
  if (params.status === '') params.status = undefined
  listDeliveryBatch(params).then(response => {
    batchList.value = response.rows || []
    batchTotal.value = response.total || 0
    batchLoading.value = false
  }).catch(() => {
    batchLoading.value = false
  })
}

function handleBatchQuery() {
  batchQuery.pageNum = 1
  getBatchList()
}

function resetBatchQuery() {
  proxy.resetForm('batchQueryRef')
  batchQuery.pickupPointId = undefined
  batchQuery.pickupDate = undefined
  batchQuery.status = undefined
  handleBatchQuery()
}

function openBatchDetail(row: DeliveryBatchListVo) {
  if (!row.batchId) return
  detailBatchId.value = row.batchId
  detailOpen.value = true
}

function handleDispatch(row: DeliveryBatchListVo | DeliveryBatchDetailVo) {
  const batchId = (row as any).batchId
  const batchNo = row.batchNo || ''
  if (!batchId || dispatchingId.value) return
  proxy.$modal.confirm(
    '确认将配送批次"' + batchNo + '"标记为配送中吗？确认后批次内全部订单将同步进入配送中状态，且不可撤销。'
  ).then(() => {
    if (dispatchingId.value) return
    dispatchingId.value = batchId
    dispatchDeliveryBatch(batchId).then(() => {
      proxy.$modal.msgSuccess('发货成功，批次及关联订单已进入配送中')
      getBatchList()
      if (detailOpen.value && detailBatchId.value === batchId) {
        batchDetailRef.value?.reload()
      }
    }).catch(() => {
      // 请求异常已由全局拦截器提示；状态可能已变化，刷新列表与详情
      getBatchList()
      if (detailOpen.value && detailBatchId.value === batchId) {
        batchDetailRef.value?.reload()
      }
    }).finally(() => {
      dispatchingId.value = ''
    })
  }).catch(() => {
    // 取消操作
  })
}

searchPickupPoints('')
const route = useRoute()
// 支持工作台通过路由查询参数带入标签页与批次状态（tab=pending|batch，status=0待配送 1配送中 2已收货）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新对应列表
function applyRouteQuery(query: Record<string, any>) {
  const tab = queryValue(query, 'tab')
  const status = queryValue(query, 'status')
  const validStatus = ['0', '1', '2'].includes(status) ? status : ''
  if (tab !== 'pending' && tab !== 'batch' && !validStatus) return false
  if (tab === 'batch' || validStatus) {
    activeTab.value = 'batch'
    batchQuery.pageNum = 1
    if (validStatus) {
      batchQuery.status = validStatus
    }
  } else {
    activeTab.value = 'pending'
    pendingQuery.pageNum = 1
  }
  return true
}

function reloadByRoute() {
  if (activeTab.value === 'batch') {
    getBatchList()
  } else {
    getPendingList()
  }
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/mall/delivery', applyRouteQuery, reloadByRoute)

getPendingList()
getBatchList()
</script>

<style lang="scss">
.dd-delivery-page,
.dd-delivery-dialog,
.dd-delivery-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-delivery-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-delivery-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-delivery-page .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-delivery-page .expand-wrap {
  padding: 8px 16px 12px 48px;
}

.dd-delivery-page .expand-title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.dd-delivery-page .expand-empty {
  padding: 12px 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.dd-delivery-dialog .dialog-section-title,
.dd-delivery-drawer .detail-section-title {
  margin: 16px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-delivery-dialog .dialog-tip {
  margin-top: 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-delivery-dialog .goods-thumb,
.dd-delivery-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-delivery-dialog .image-slot,
.dd-delivery-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-delivery-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-delivery-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-delivery-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
