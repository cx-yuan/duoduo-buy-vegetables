<template>
  <div class="app-container dd-refund-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="88px">
      <el-form-item label="退款单号" prop="refundNo">
        <el-input
          v-model="queryParams.refundNo"
          placeholder="请输入退款单号"
          clearable
          style="width: 185px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="订单编号" prop="orderNo">
        <el-input
          v-model="queryParams.orderNo"
          placeholder="请输入订单编号"
          clearable
          style="width: 185px"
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
          style="width: 185px"
        >
          <el-option
            v-for="item in pickupOptions"
            :key="item.id"
            :label="pickupLabel(item)"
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
        <span class="page-tip">仅支持整单全额退款；审核通过不直接修改订单/支付状态、不返还库存，需执行模拟退款完成退款</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="refundList" border>
      <el-table-column prop="refundNo" label="退款单号" min-width="190" show-overflow-tooltip />
      <el-table-column prop="orderNo" label="订单编号" min-width="185" show-overflow-tooltip />
      <el-table-column label="消费者" min-width="110" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
      </el-table-column>
      <el-table-column prop="pickupPointName" label="自提点" min-width="130" show-overflow-tooltip />
      <el-table-column label="订单实付金额" width="115" align="right">
        <template #default="scope">
          <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="申请退款金额" width="115" align="right">
        <template #default="scope">
          <span class="amount-text strong">{{ formatCent(scope.row.refundAmountCent) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="退款原因" min-width="130" show-overflow-tooltip />
      <el-table-column label="退款状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_refund_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="申请时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="210" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="openDetail(scope.row)"
            v-hasPermi="['dd:refund:query']"
          >详情</el-button>
          <el-button
            v-if="scope.row.status === 0"
            link
            type="primary"
            icon="Edit"
            @click="openAudit(scope.row)"
            v-hasPermi="['dd:refund:audit']"
          >审核</el-button>
          <template v-if="scope.row.status === 1">
            <el-button
              v-if="scope.row.canExecuteRefund"
              link
              type="primary"
              icon="Money"
              :loading="executingId === scope.row.refundId"
              :disabled="executingId !== ''"
              @click="handleExecute(scope.row)"
              v-hasPermi="['dd:refund:execute']"
            >模拟退款</el-button>
            <el-tooltip
              v-else
              :content="scope.row.executeBlockReason || '暂不可执行退款'"
              placement="top"
            >
              <span class="disabled-action">
                <el-button link type="info" disabled v-hasPermi="['dd:refund:execute']">等待收货</el-button>
              </span>
            </el-tooltip>
          </template>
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

    <!-- 退款详情抽屉 -->
    <el-drawer title="退款详情" v-model="detailOpen" size="820px" append-to-body class="dd-refund-drawer" @closed="handleDetailClosed">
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
            <el-descriptions-item label="申请时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款原因" :span="2">{{ detail.reason || '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款说明" :span="2">
              <span class="content-full">{{ detail.description || '无' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">审核及退款记录</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="审核人">{{ detail.auditByName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ detail.auditTime ? parseTime(detail.auditTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核意见" :span="2">
              <span class="content-full">{{ detail.auditRemark || '无' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="退款完成时间" :span="2">{{ detail.refundTime ? parseTime(detail.refundTime) : '—' }}</el-descriptions-item>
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

          <div class="detail-section-title">订单信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单编号">{{ detail.orderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="订单状态">
              <dict-tag :options="dd_order_status" :value="detail.orderStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="支付状态">
              <dict-tag :options="dd_pay_status" :value="detail.payStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="订单金额">{{ formatCent(detail.orderTotalAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="订单实付金额">{{ formatCent(detail.orderPaidAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="订单已退款金额">{{ formatCent(detail.orderRefundAmountCent) }}</el-descriptions-item>
            <el-descriptions-item label="商品总数量">{{ detail.orderTotalQuantity ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="订单备注" :span="2">{{ detail.orderRemark || '无' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">商品明细及历史快照</div>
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

          <div class="detail-section-title">自提点及配送状态</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ detail.pickupContactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.pickupContactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点ID">{{ detail.pickupPointId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
            <el-descriptions-item label="配送批次">{{ detail.batchNo || '未分配配送批次' }}</el-descriptions-item>
            <el-descriptions-item label="批次状态">
              <dict-tag v-if="detail.batchStatus !== null && detail.batchStatus !== undefined" :options="dd_delivery_batch_status" :value="detail.batchStatus" />
              <span v-else>—</span>
            </el-descriptions-item>
            <el-descriptions-item label="批次发货时间">{{ detail.batchDispatchTime ? parseTime(detail.batchDispatchTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="批次收货时间">{{ detail.batchReceiveTime ? parseTime(detail.batchReceiveTime) : '—' }}</el-descriptions-item>
          </el-descriptions>
          <el-alert
            v-if="detail.status === 1 && detail.executeBlockReason"
            type="warning"
            :closable="false"
            show-icon
            class="detail-alert"
            title="暂不可执行退款"
            :description="detail.executeBlockReason"
          />

          <div class="detail-section-title">退款凭证</div>
          <div v-if="proofList.length === 0" class="empty-proof">该申请未上传退款凭证图片</div>
          <div v-else class="proof-list">
            <div class="proof-item" v-for="item in proofList" :key="item.path">
              <el-image
                v-if="item.url"
                :src="item.url"
                :preview-src-list="proofPreviewUrls"
                :initial-index="proofPreviewUrls.indexOf(item.url)"
                preview-teleported
                fit="cover"
                class="proof-img"
              />
              <div v-else-if="item.loading" class="proof-placeholder">加载中...</div>
              <div v-else class="proof-placeholder error">加载失败</div>
            </div>
          </div>

          <div class="detail-section-title">业务时间</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="下单时间">{{ detail.orderCreateTime ? parseTime(detail.orderCreateTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ detail.payTime ? parseTime(detail.payTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="发货时间">{{ detail.deliveryTime ? parseTime(detail.deliveryTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="收货时间">{{ detail.receiveTime ? parseTime(detail.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ detail.finishTime ? parseTime(detail.finishTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="取消时间">{{ detail.cancelTime ? parseTime(detail.cancelTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="退款完成时间">{{ detail.refundTime ? parseTime(detail.refundTime) : '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-tip">本阶段仅支持整单全额模拟退款；已收货、待自提或已完成订单退款不自动增加可售库存；已成功退款不可重复执行。</div>
        </template>
        <div v-else class="detail-empty">暂无退款详情</div>
      </div>
      <template #footer>
        <el-button
          v-if="detail.refundId && detail.status === 0"
          type="primary"
          @click="openAudit(detail)"
          v-hasPermi="['dd:refund:audit']"
        >审 核</el-button>
        <el-button
          v-if="detail.refundId && detail.status === 1 && detail.canExecuteRefund"
          type="primary"
          :loading="executingId === detail.refundId"
          :disabled="executingId !== ''"
          @click="handleExecute(detail)"
          v-hasPermi="['dd:refund:execute']"
        >模拟退款</el-button>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>

    <!-- 审核弹窗 -->
    <el-dialog title="退款申请审核" v-model="auditOpen" width="520px" append-to-body :close-on-click-modal="false" class="dd-refund-dialog">
      <el-form :model="auditForm" label-width="96px">
        <el-form-item label="退款单号">
          <span class="readonly-text">{{ auditForm.refundNo || '—' }}</span>
        </el-form-item>
        <el-form-item label="退款金额">
          <span class="readonly-text amount-text strong">{{ formatCent(auditForm.refundAmountCent) }}</span>
        </el-form-item>
        <el-form-item label="审核结果" required>
          <el-radio-group v-model="auditForm.auditResult" :disabled="auditSubmitting">
            <el-radio :label="1">审核通过</el-radio>
            <el-radio :label="2">审核拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="auditForm.auditResult === 2 ? '拒绝原因' : '审核意见'" :required="auditForm.auditResult === 2">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            :disabled="auditSubmitting"
            :placeholder="auditForm.auditResult === 2 ? '请填写明确的拒绝原因（必填）' : '选填审核意见'"
          />
        </el-form-item>
        <div class="dialog-tip">
          审核通过仅表示同意退款，不直接修改订单/支付状态、不返还库存；需在“模拟退款”中完成退款。审核拒绝后消费者可重新申请。
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="auditSubmitting" @click="submitAudit">提交审核</el-button>
          <el-button :disabled="auditSubmitting" @click="auditOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdRefund">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import { listAdminRefunds, getAdminRefund, auditRefund, executeRefund, getRefundProofBlob } from '@/api/dd/refund'
import { listConsumer } from '@/api/dd/consumer'
import { listPickupPoint } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  AdminRefundListVo,
  AdminRefundQueryParams,
  AdminRefundDetailVo
} from '@/types/api/dd/refund'
import type { AdminOrderItemVo } from '@/types/api/dd/order'
import type { ConsumerListVo, ConsumerQueryParams } from '@/types/api/dd/consumer'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const { dd_refund_status, dd_order_status, dd_pay_status, dd_delivery_batch_status, dd_common_status } = proxy.useDict(
  'dd_refund_status',
  'dd_order_status',
  'dd_pay_status',
  'dd_delivery_batch_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const refundList = ref<AdminRefundListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const consumerOptions = ref<ConsumerListVo[]>([])
const consumerLoading = ref<boolean>(false)
const pickupOptions = ref<PickupPointListVo[]>([])
const pickupLoading = ref<boolean>(false)

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<AdminRefundDetailVo>({})
const executingId = ref<string>('')
// 详情请求序号：快速切换不同退款记录时丢弃旧响应，避免旧详情/旧凭证覆盖当前详情
let detailReqSeq = 0

const proofList = ref<{ path: string; url: string; loading: boolean }[]>([])
const proofPreviewUrls = computed(() => proofList.value.map(item => item.url).filter(url => !!url))
// 凭证图片请求序号：切换详情/关闭抽屉后旧请求响应直接丢弃，避免旧退款记录的凭证覆盖当前详情
let proofLoadSeq = 0

const auditOpen = ref<boolean>(false)
const auditSubmitting = ref<boolean>(false)
const auditForm = reactive<{
  refundId: string | undefined
  refundNo: string
  refundAmountCent: string | number | undefined
  auditResult: number
  auditRemark: string
}>({
  refundId: undefined,
  refundNo: '',
  refundAmountCent: undefined,
  auditResult: 1,
  auditRemark: ''
})

const queryParams = reactive<AdminRefundQueryParams>({
  pageNum: 1,
  pageSize: 10,
  refundNo: undefined,
  orderNo: undefined,
  userId: undefined,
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

function consumerLabel(item: ConsumerListVo) {
  if (!item) return ''
  return (item.nickname || '未命名用户') + (item.phone ? '（' + item.phone + '）' : '')
}

function pickupLabel(item: PickupPointListVo) {
  if (!item) return ''
  return item.pointCode ? (item.pointName || '') + '（' + item.pointCode + '）' : (item.pointName || '')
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
  const params: AdminRefundQueryParams = { ...queryParams }
  if (params.status === '') params.status = undefined
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00'
    params.endTime = dateRange.value[1] + ' 23:59:59'
  }
  listAdminRefunds(params).then(response => {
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
  queryParams.userId = undefined
  queryParams.pickupPointId = undefined
  queryParams.status = undefined
  handleQuery()
}

// ==================== 详情与凭证 ====================

function handleDetailClosed() {
  // 关闭详情抽屉：使进行中的详情请求与凭证请求全部失效并释放 Blob URL
  detailReqSeq++
  clearProofUrls()
}

function clearProofUrls() {
  // 使进行中的凭证请求失效，并释放已创建的 Blob URL
  proofLoadSeq++
  proofList.value.forEach(item => {
    if (item.url) {
      try { URL.revokeObjectURL(item.url) } catch (e) { /* ignore */ }
    }
  })
  proofList.value = []
}

function loadProofImages(refundId: string, paths: string[]) {
  clearProofUrls()
  if (!refundId || !paths || paths.length === 0) return
  const seq = proofLoadSeq
  const list = paths.map(path => ({ path, url: '', loading: true }))
  proofList.value = list
  paths.forEach((path, index) => {
    getRefundProofBlob(refundId, path).then((blob: any) => {
      if (!blob || !(blob instanceof Blob)) {
        throw new Error('凭证加载失败')
      }
      const url = URL.createObjectURL(blob)
      // 详情已切换/关闭：立即释放 Blob URL，不覆盖当前详情凭证
      if (seq !== proofLoadSeq) {
        try { URL.revokeObjectURL(url) } catch (e) { /* ignore */ }
        return
      }
      const target = proofList.value[index]
      if (!target || target.path !== path) {
        try { URL.revokeObjectURL(url) } catch (e) { /* ignore */ }
        return
      }
      target.url = url
      target.loading = false
    }).catch(() => {
      if (seq !== proofLoadSeq) return
      const target = proofList.value[index]
      if (target && target.path === path) {
        target.loading = false
      }
    })
  })
}

function openDetail(row: AdminRefundListVo | AdminRefundDetailVo) {
  const refundId = (row as any).refundId
  if (!refundId) return
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  clearProofUrls()
  const seq = ++detailReqSeq
  getAdminRefund(refundId).then(response => {
    if (seq !== detailReqSeq) return
    const data = response.data || {}
    detail.value = data
    loadProofImages(refundId, data.imageUrls || [])
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    if (seq === detailReqSeq) {
      detailLoading.value = false
    }
  })
}

function refreshDetailIfOpen(refundId: string) {
  if (detailOpen.value && detail.value.refundId === refundId) {
    const seq = ++detailReqSeq
    getAdminRefund(refundId).then(response => {
      // 响应返回时再次确认当前详情仍为该退款记录，避免覆盖已切换的详情
      if (seq !== detailReqSeq || !detailOpen.value || detail.value.refundId !== refundId) return
      const data = response.data || {}
      detail.value = data
      loadProofImages(refundId, data.imageUrls || [])
    }).catch(() => {
      // ignore
    })
  }
}

// ==================== 审核 ====================

function openAudit(row: AdminRefundListVo | AdminRefundDetailVo) {
  if (!row.refundId) return
  auditForm.refundId = row.refundId
  auditForm.refundNo = row.refundNo || ''
  auditForm.refundAmountCent = row.refundAmountCent
  auditForm.auditResult = 1
  auditForm.auditRemark = ''
  auditOpen.value = true
}

function submitAudit() {
  if (auditSubmitting.value) return
  if (!auditForm.refundId) return
  const remark = (auditForm.auditRemark || '').trim()
  if (auditForm.auditResult === 2 && !remark) {
    proxy.$modal.msgWarning('审核拒绝必须填写拒绝原因')
    return
  }
  if (remark.length > 255) {
    proxy.$modal.msgWarning('审核意见长度不能超过255个字符')
    return
  }
  const actionText = auditForm.auditResult === 1 ? '审核通过' : '审核拒绝'
  proxy.$modal.confirm('确认对退款单"' + auditForm.refundNo + '"执行「' + actionText + '」吗？').then(() => {
    if (auditSubmitting.value) return
    auditSubmitting.value = true
    const refundId = auditForm.refundId as string
    auditRefund({
      refundId,
      auditResult: auditForm.auditResult,
      auditRemark: remark || undefined
    }).then(() => {
      proxy.$modal.msgSuccess(actionText + '成功')
      auditOpen.value = false
      getList()
      refreshDetailIfOpen(refundId)
    }).catch(() => {
      // 请求异常已由全局拦截器提示
    }).finally(() => {
      auditSubmitting.value = false
    })
  }).catch(() => {
    // 取消操作
  })
}

// ==================== 模拟退款 ====================

function buildExecuteRuleText(row: AdminRefundListVo | AdminRefundDetailVo) {
  const batchId = (row as any).batchId
  const orderStatus = row.orderStatus
  if (orderStatus === 1 && !batchId) {
    return '库存处理规则：该订单为待配送且尚未分配配送批次，退款成功后将按订单商品明细返还真实库存（类型6退款返还流水）。'
  }
  if (orderStatus === 3 || orderStatus === 4 || batchId) {
    return '库存处理规则：该订单已分配配送批次/已确认收货或已进入待提货，退款成功后不自动增加可售库存（缺货、破损、已领取商品不视为可重新销售库存）。'
  }
  return '库存处理规则：退款成功后不自动增加可售库存。'
}

function handleExecute(row: AdminRefundListVo | AdminRefundDetailVo) {
  const refundId = (row as any).refundId
  if (!refundId || executingId.value) return
  if (row.canExecuteRefund === false) {
    proxy.$modal.msgWarning((row as any).executeBlockReason || '当前暂不可执行退款')
    return
  }
  const message = '确认对退款单"' + (row.refundNo || '') + '"执行模拟退款吗？\n' +
    '退款金额：' + formatCent(row.refundAmountCent) + '\n' +
    '当前订单状态：' + orderStatusText(row.orderStatus) + '\n' +
    buildExecuteRuleText(row) + '\n' +
    '退款成功后订单状态变为已退款、支付状态变为已退款，且不可撤销。'
  proxy.$modal.confirm(message).then(() => {
    if (executingId.value) return
    executingId.value = refundId
    executeRefund(refundId).then((response: any) => {
      const result = response.data || {}
      if (result.alreadyRefunded) {
        proxy.$modal.msgWarning(result.message || '该退款申请已完成退款，请勿重复操作')
      } else {
        proxy.$modal.msgSuccess('模拟退款成功' + (result.stockReturned ? '，已按订单明细返还库存' : '，未增加可售库存'))
      }
      getList()
      refreshDetailIfOpen(refundId)
    }).catch(() => {
      // 请求异常已由全局拦截器提示
      getList()
      refreshDetailIfOpen(refundId)
    }).finally(() => {
      executingId.value = ''
    })
  }).catch(() => {
    // 取消操作
  })
}

function orderStatusText(status: any) {
  const list = dd_order_status.value || []
  const found = list.find((item: any) => String(item.value) === String(status))
  return found ? found.label : (status === null || status === undefined ? '—' : String(status))
}

onBeforeUnmount(() => {
  handleDetailClosed()
})

const route = useRoute()
// 支持工作台通过路由查询参数带入退款状态筛选（0待审核 1审核通过 2已拒绝 3已退款）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新数据
function applyRouteQuery(query: Record<string, any>) {
  const status = queryValue(query, 'status')
  if (!['0', '1', '2', '3'].includes(status)) return false
  queryParams.status = status
  queryParams.pageNum = 1
  return true
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/mall/refund', applyRouteQuery, getList)

searchConsumers('')
searchPickupPoints('')
getList()
</script>

<style lang="scss">
.dd-refund-page,
.dd-refund-drawer,
.dd-refund-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-refund-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-refund-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-refund-page .amount-text,
.dd-refund-drawer .amount-text,
.dd-refund-dialog .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-refund-page .amount-text.strong,
.dd-refund-drawer .amount-text.strong,
.dd-refund-dialog .amount-text.strong {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.dd-refund-page .disabled-action {
  display: inline-block;
}

.dd-refund-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-refund-drawer .detail-section-title,
.dd-refund-dialog .detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-refund-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-refund-drawer .detail-alert {
  margin-top: 10px;
}

.dd-refund-drawer .content-full {
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.6;
}

.dd-refund-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-refund-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-refund-drawer .proof-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.dd-refund-drawer .proof-item {
  width: 110px;
  height: 110px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
}

.dd-refund-drawer .proof-img {
  width: 110px;
  height: 110px;
  display: block;
}

.dd-refund-drawer .proof-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.dd-refund-drawer .proof-placeholder.error {
  color: var(--el-color-danger);
}

.dd-refund-drawer .empty-proof {
  padding: 8px 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.dd-refund-drawer .detail-tip,
.dd-refund-dialog .dialog-tip {
  margin-top: 14px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-refund-dialog .dialog-tip {
  padding-left: 96px;
}

.dd-refund-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}

.dd-refund-dialog .readonly-text {
  color: var(--el-text-color-regular);
}
</style>
