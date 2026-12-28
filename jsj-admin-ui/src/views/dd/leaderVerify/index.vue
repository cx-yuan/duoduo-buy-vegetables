<template>
  <div class="app-container dd-leader-verify-page">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- ==================== 提货核销 ==================== -->
      <el-tab-pane label="提货核销" name="verify">
        <div class="verify-input-card">
          <div class="verify-input-head">
            <span class="verify-title">输入消费者提货码</span>
            <span class="verify-tip">请核对消费者出示的8位提货码，输入后查询订单并确认核销（字母不区分大小写）</span>
          </div>
          <div class="verify-input-row">
            <el-input
              v-model="pickupCode"
              class="code-input"
              size="large"
              maxlength="8"
              clearable
              :disabled="isBusy"
              placeholder="请输入8位提货码"
              @input="handleCodeInput"
              @clear="handleCodeClear"
              @keyup.enter="handleQueryCode"
            />
            <el-button
              type="primary"
              size="large"
              icon="Search"
              :loading="querying"
              :disabled="isBusy"
              @click="handleQueryCode"
              v-hasPermi="['dd:leaderVerify:query']"
            >查询订单</el-button>
            <el-button size="large" :disabled="isBusy" @click="resetVerify">清空</el-button>
          </div>
          <el-alert
            v-if="feedback"
            :type="feedback.type"
            :title="feedback.title"
            :description="feedback.desc"
            :closable="false"
            show-icon
            class="verify-feedback"
          />
        </div>

        <div class="verify-result-card" v-if="queryOrder">
          <div class="result-head">
            <div class="result-title-wrap">
              <span class="result-title">待核销订单</span>
              <dict-tag :options="dd_order_status" :value="queryOrder.orderStatus" />
            </div>
            <el-button
              type="primary"
              icon="CircleCheck"
              :loading="verifying"
              :disabled="isBusy || !queryOrder || !boundOrderId || boundCode !== (pickupCode || '').trim().toUpperCase()"
              @click="handleConfirmVerify"
              v-hasPermi="['dd:leaderVerify:verify']"
            >确认核销</el-button>
          </div>

          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="订单编号">{{ queryOrder.orderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="消费者">{{ queryOrder.consumerNickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号（脱敏）">{{ queryOrder.consumerPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点">{{ queryOrder.pickupPointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="预计提货日期">{{ queryOrder.pickupDate || '—' }}</el-descriptions-item>
            <el-descriptions-item label="到货时间">{{ queryOrder.receiveTime ? parseTime(queryOrder.receiveTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="商品总件数">{{ queryOrder.totalQuantity ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="实付金额">
              <span class="amount-text">{{ formatCent(queryOrder.paidAmountCent) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="当前订单状态">
              <dict-tag :options="dd_order_status" :value="queryOrder.orderStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="自提地址" :span="3">{{ queryOrder.pickupPointAddress || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-section-title">商品清单（请核对商品与数量）</div>
          <el-alert
            v-if="hasFeedbackReminders"
            type="warning"
            :closable="false"
            show-icon
            class="verify-reminder"
            title="配送异常提醒"
            :description="feedbackReminderText"
          />
          <el-table :data="queryOrder.items || []" border size="small">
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
            <el-table-column prop="spuName" label="商品名称" min-width="170" show-overflow-tooltip />
            <el-table-column label="规格 / SKU" min-width="150" show-overflow-tooltip>
              <template #default="scope">
                <span>{{ skuText(scope.row) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="unitName" label="单位" width="70" align="center" />
            <el-table-column prop="quantity" label="数量" width="80" align="right" />
          </el-table>

          <div class="verify-result-tip">
            查询结果仅供核对，不改变订单状态；点击“确认核销”前请确认消费者已实际领取全部商品，核销后订单将变为已完成且不可撤销。
            如消费者未领取完整商品，请勿核销，保持待自提状态并引导后续通过售后退款业务处理。
          </div>
        </div>
      </el-tab-pane>

      <!-- ==================== 核销记录 ==================== -->
      <el-tab-pane label="核销记录" name="log">
        <el-form :model="logQuery" ref="logQueryRef" :inline="true" label-width="80px">
          <el-form-item label="订单编号" prop="orderNo">
            <el-input
              v-model="logQuery.orderNo"
              placeholder="请输入订单编号"
              clearable
              style="width: 180px"
              @keyup.enter="handleLogQuery"
            />
          </el-form-item>
          <el-form-item label="自提点" prop="pickupPointId">
            <el-select v-model="logQuery.pickupPointId" placeholder="本人负责的自提点" clearable style="width: 190px">
              <el-option
                v-for="item in pickupOptions"
                :key="item.id"
                :label="item.pointName || ''"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="核销日期" prop="verifyDate">
            <el-date-picker
              v-model="logQuery.verifyDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择核销日期"
              clearable
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleLogQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetLogQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="logLoading" :data="logList" border>
          <el-table-column prop="orderNo" label="订单编号" min-width="180" show-overflow-tooltip />
          <el-table-column label="消费者" min-width="150" show-overflow-tooltip>
            <template #default="scope">
              <span>{{ scope.row.consumerNickname || '—' }}</span>
              <span class="sub-text" v-if="scope.row.consumerPhone">（{{ scope.row.consumerPhone }}）</span>
            </template>
          </el-table-column>
          <el-table-column prop="pickupPointName" label="自提点" min-width="140" show-overflow-tooltip />
          <el-table-column prop="totalQuantity" label="商品数量" width="90" align="right" />
          <el-table-column label="实付金额" width="110" align="right">
            <template #default="scope">
              <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="pickupCodeMasked" label="提货码（脱敏）" width="120" align="center" />
          <el-table-column label="核销时间" width="165" align="center">
            <template #default="scope">
              <span>{{ scope.row.verifyTime ? parseTime(scope.row.verifyTime) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="leaderName" label="核销团长" width="110" align="center">
            <template #default="scope">{{ scope.row.leaderName || '—' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center" fixed="right" class-name="small-padding fixed-width">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="openLogDetail(scope.row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination
          v-show="logTotal > 0"
          :total="logTotal"
          v-model:page="logQuery.pageNum"
          v-model:limit="logQuery.pageSize"
          @pagination="getLogList"
        />
      </el-tab-pane>
    </el-tabs>

    <!-- 核销记录详情（只读） -->
    <el-drawer title="核销记录详情" v-model="logDetailOpen" size="760px" append-to-body class="dd-leader-verify-drawer">
      <div v-loading="logDetailLoading" class="detail-body">
        <template v-if="logDetail.logId">
          <div class="detail-section-title">核销信息</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="核销时间">{{ logDetail.verifyTime ? parseTime(logDetail.verifyTime) : '—' }}</el-descriptions-item>
            <el-descriptions-item label="核销团长">{{ logDetail.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="提货码（脱敏）" :span="2">{{ logDetail.pickupCodeMasked || '—' }}</el-descriptions-item>
          </el-descriptions>

          <template v-if="logOrder.orderId">
            <div class="detail-section-title">订单信息</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="订单编号" :span="2">{{ logOrder.orderNo || '—' }}</el-descriptions-item>
              <el-descriptions-item label="订单状态">
                <dict-tag :options="dd_order_status" :value="logOrder.orderStatus" />
              </el-descriptions-item>
              <el-descriptions-item label="支付状态">
                <dict-tag :options="dd_pay_status" :value="logOrder.payStatus" />
              </el-descriptions-item>
              <el-descriptions-item label="商品总数量">{{ logOrder.totalQuantity ?? 0 }}</el-descriptions-item>
              <el-descriptions-item label="预计提货日期">{{ logOrder.pickupDate || '—' }}</el-descriptions-item>
              <el-descriptions-item label="实付金额">{{ formatCent(logOrder.paidAmountCent) }}</el-descriptions-item>
              <el-descriptions-item label="订单备注">{{ logOrder.remark || '无' }}</el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">消费者信息</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="昵称">{{ logDetail.orderDetail?.consumerNickname || '—' }}</el-descriptions-item>
              <el-descriptions-item label="手机号（脱敏）">{{ logDetail.orderDetail?.consumerPhone || '—' }}</el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">自提点信息（下单快照）</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="自提点名称">{{ logOrder.pickupPointName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="联系人">{{ logOrder.pickupContactName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="联系电话">{{ logOrder.pickupContactPhone || '—' }}</el-descriptions-item>
              <el-descriptions-item label="提货日期">{{ logOrder.pickupDate || '—' }}</el-descriptions-item>
              <el-descriptions-item label="自提地址" :span="2">{{ logOrder.pickupPointAddress || '—' }}</el-descriptions-item>
            </el-descriptions>

            <div class="detail-section-title">商品快照</div>
            <el-table :data="logItems" border size="small">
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

            <div class="detail-section-title">业务时间</div>
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="下单时间">{{ logOrder.createTime ? parseTime(logOrder.createTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="支付时间">{{ logOrder.payTime ? parseTime(logOrder.payTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="发货时间">{{ logOrder.deliveryTime ? parseTime(logOrder.deliveryTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="收货时间">{{ logOrder.receiveTime ? parseTime(logOrder.receiveTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="完成时间">{{ logOrder.finishTime ? parseTime(logOrder.finishTime) : '—' }}</el-descriptions-item>
              <el-descriptions-item label="核销时间">{{ logDetail.verifyTime ? parseTime(logDetail.verifyTime) : '—' }}</el-descriptions-item>
            </el-descriptions>
          </template>

          <div class="detail-tip">核销记录不可修改、删除或撤销；提货码默认脱敏展示。</div>
        </template>
        <div v-else class="detail-empty">暂无核销记录详情</div>
      </div>
      <template #footer>
        <el-button @click="logDetailOpen = false">关 闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="DdLeaderVerify">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import { queryPickupOrder, verifyPickupOrder, listLeaderVerifyLogs, getLeaderVerifyLog } from '@/api/dd/verify'
import { listLeaderPickupPoints } from '@/api/dd/pickup'
import { formatCent } from '@/utils/money'
import type {
  PickupVerifyOrderVo,
  PickupVerifyFeedbackRemindVo,
  LeaderVerifyLogListVo,
  LeaderVerifyLogQueryParams,
  LeaderVerifyLogDetailVo
} from '@/types/api/dd/verify'
import type { LeaderOrderDetailInner, LeaderOrderItemVo } from '@/types/api/dd/delivery'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance() as any
const route = useRoute()
const { dd_order_status, dd_pay_status } = proxy.useDict('dd_order_status', 'dd_pay_status')
const baseUrl = import.meta.env.VITE_APP_BASE_API

// 严格提货码格式（与后端 PickupCodeSupport 保持一致：不含 0/O/1/I）
const CODE_PATTERN = /^[A-HJ-NP-Z2-9]{8}$/

const activeTab = ref<string>('verify')
const pickupCode = ref<string>('')
const querying = ref<boolean>(false)
const verifying = ref<boolean>(false)
// 确认核销弹窗打开期间锁定输入与操作，避免弹窗打开后输入变化造成订单错配
const confirmOpen = ref<boolean>(false)
const queryOrder = ref<PickupVerifyOrderVo | null>(null)
// 与当前订单预览绑定的提货码与订单ID（确认核销时仅使用绑定值提交）
const boundCode = ref<string>('')
const boundOrderId = ref<string>('')
const feedback = ref<{ type: 'success' | 'warning' | 'error' | 'info'; title: string; desc: string } | null>(null)

// 查询中、确认弹窗打开期间及核销提交期间禁止输入变化与重复操作
const isBusy = computed<boolean>(() => querying.value || verifying.value || confirmOpen.value)

// 查询序号：输入变化或发起新查询时递增，过期异步结果直接丢弃，防止覆盖当前输入对应的订单
let querySeq = 0
// 当前正在执行的查询序号，仅该查询结束后才释放查询中状态
let activeQuerySeq = 0

// 配送异常提醒：仅根据当前订单涉及SKU展示所属批次真实异常反馈，不代表本订单实际缺货，不作为禁止核销依据
const feedbackReminders = computed<PickupVerifyFeedbackRemindVo[]>(() => {
  return (queryOrder.value && queryOrder.value.feedbackReminders) || []
})
const hasFeedbackReminders = computed<boolean>(() => feedbackReminders.value.length > 0)
const feedbackReminderText = computed<string>(() => {
  if (feedbackReminders.value.length === 0) return ''
  const lines = feedbackReminders.value.map(item => {
    const parts: string[] = []
    if (Number(item.shortageQuantity || 0) > 0) parts.push('短缺 ' + item.shortageQuantity)
    if (Number(item.damageQuantity || 0) > 0) parts.push('破损 ' + item.damageQuantity)
    if (Number(item.otherQuantity || 0) > 0) parts.push('其他异常 ' + item.otherQuantity)
    const spec = item.specText && item.specText !== '默认' ? item.specText : ''
    const name = [item.spuName, item.skuName, spec].filter(Boolean).join(' / ') || '商品'
    return name + '：' + (parts.join('、') || '有异常反馈')
  })
  return '该订单涉及商品在所属配送批次存在异常反馈记录（' + lines.join('；') +
    '）。异常反馈不等同于本订单实际缺货，请核对消费者是否已实际领取完整商品；如未领取完整商品，请勿核销，保持待自提状态并引导后续通过售后退款业务处理。'
})

const pickupOptions = ref<PickupPointListVo[]>([])
const logList = ref<LeaderVerifyLogListVo[]>([])
const logTotal = ref<number>(0)
const logLoading = ref<boolean>(false)
const logLoaded = ref<boolean>(false)

const logDetailOpen = ref<boolean>(false)
const logDetailLoading = ref<boolean>(false)
const logDetail = ref<LeaderVerifyLogDetailVo>({})

const logQuery = reactive<LeaderVerifyLogQueryParams>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  pickupPointId: undefined,
  verifyDate: undefined
})

const logOrder = computed<LeaderOrderDetailInner>(() => (logDetail.value.orderDetail && logDetail.value.orderDetail.order) || {})
const logItems = computed<LeaderOrderItemVo[]>(() => logOrder.value.items || [])

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function skuText(item?: any) {
  if (!item) return '—'
  const parts: string[] = []
  if (item.skuName) parts.push(item.skuName)
  if (item.specText && item.specText !== '默认') parts.push(item.specText)
  return parts.join(' / ') || '—'
}

// ==================== 提货核销 ====================

/**
 * 使当前订单预览失效（输入变化/清空/核销完成后调用）：
 * 清除预览与绑定关系，并递增查询序号使进行中的旧查询结果失效
 */
function invalidatePreview() {
  querySeq++
  queryOrder.value = null
  boundCode.value = ''
  boundOrderId.value = ''
}

function handleCodeInput(value: string) {
  if (isBusy.value) return
  // 统一大写并过滤非法字符，最多8位
  pickupCode.value = (value || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8)
  // 输入内容一旦变化，立即使原订单预览及旧反馈失效，避免旧预览与新提货码错配
  invalidatePreview()
  feedback.value = null
}

function handleCodeClear() {
  if (isBusy.value) return
  pickupCode.value = ''
  invalidatePreview()
  feedback.value = null
}

function setFeedback(type: 'success' | 'warning' | 'error' | 'info', title: string, desc: string) {
  feedback.value = { type, title, desc }
}

function resetVerify() {
  if (isBusy.value) return
  pickupCode.value = ''
  invalidatePreview()
  feedback.value = null
}

function normalizeInputCode() {
  return (pickupCode.value || '').trim().toUpperCase()
}

function handleQueryCode() {
  if (isBusy.value) return
  const code = normalizeInputCode()
  pickupCode.value = code
  if (!code) {
    setFeedback('warning', '请输入提货码', '请输入消费者出示的8位提货码后再查询订单')
    return
  }
  if (!CODE_PATTERN.test(code)) {
    setFeedback('warning', '提货码格式不正确', '提货码为8位字母数字（不含 0、O、1、I），请核对后重新输入')
    return
  }
  // 发起新查询：递增序号并使旧预览失效，旧异步结果将被丢弃
  const seq = ++querySeq
  activeQuerySeq = seq
  querying.value = true
  feedback.value = null
  queryOrder.value = null
  boundCode.value = ''
  boundOrderId.value = ''
  queryPickupOrder({ pickupCode: code }).then(response => {
    // 过期查询或输入已变化：丢弃结果，不覆盖当前输入对应的订单
    if (seq !== querySeq || normalizeInputCode() !== code) return
    const order = response.data || null
    if (!order || !order.orderId) {
      setFeedback('error', '查询失败', '未查询到可核销订单，请核对提货码')
      return
    }
    // 查询成功的提货码与返回订单信息绑定
    queryOrder.value = order
    boundCode.value = code
    boundOrderId.value = order.orderId
  }).catch((e: any) => {
    if (seq !== querySeq || normalizeInputCode() !== code) return
    queryOrder.value = null
    boundCode.value = ''
    boundOrderId.value = ''
    setFeedback('error', '查询失败', (e && (e.msg || e.message)) || '提货码无效或查询失败，请核对后重试')
  }).finally(() => {
    if (seq === activeQuerySeq) {
      querying.value = false
    }
  })
}

function handleConfirmVerify() {
  if (isBusy.value) return
  const order = queryOrder.value
  const code = boundCode.value
  const orderId = boundOrderId.value
  // 预览必须与当前输入提货码一致，且已绑定订单ID，否则拒绝核销
  if (!order || !orderId || !code || normalizeInputCode() !== code) {
    invalidatePreview()
    setFeedback('warning', '订单预览已失效', '提货码已变更或订单预览已失效，请重新查询订单后再核销')
    return
  }
  confirmOpen.value = true
  proxy.$modal.confirm(
    '确认核销订单"' + (order.orderNo || '') + '"吗？\n共 ' + (order.totalQuantity ?? 0) + ' 件商品，实付金额 ' +
    formatCent(order.paidAmountCent) + '。\n请先确认消费者已实际领取全部商品，核销后订单将标记为已完成且不可撤销。' +
    (hasFeedbackReminders.value
      ? '\n注意：该订单涉及商品存在配送异常反馈记录，请再次确认消费者已实际领取完整商品；如未领取完整商品，请勿核销，保持待自提状态后续通过售后退款业务处理。'
      : '')
  ).then(() => {
    if (verifying.value) return
    verifying.value = true
    // 使用与预览绑定的提货码及订单ID提交，后端同时校验两者对应关系
    verifyPickupOrder({ pickupCode: code, orderId: orderId }).then((response: any) => {
      const result = response.data || {}
      const fb = result.verifyStatus === 2
        ? {
            type: 'warning' as const,
            title: '该订单已核销',
            desc: result.message || ('该订单已于 ' + (result.verifyTime || '—') + ' 核销，请勿重复操作')
          }
        : {
            type: 'success' as const,
            title: '核销成功',
            desc: '订单 ' + (result.orderNo || order.orderNo || '') + ' 已完成，核销时间：' +
              (result.verifyTime || '—') + '，核销团长：' + (result.leaderName || '—')
          }
      // 核销完成：清空输入并失效已绑定预览，避免重复提交同一订单
      pickupCode.value = ''
      invalidatePreview()
      feedback.value = fb
      if (logLoaded.value) {
        getLogList()
      }
    }).catch((e: any) => {
      setFeedback('error', '核销失败', (e && (e.msg || e.message)) || '核销失败，请刷新订单后重试')
    }).finally(() => {
      verifying.value = false
      confirmOpen.value = false
    })
  }).catch(() => {
    // 取消确认弹窗：保留当前预览与输入，解除操作锁定
    confirmOpen.value = false
  })
}

// ==================== 核销记录 ====================

function loadPickupOptions() {
  listLeaderPickupPoints().then(response => {
    pickupOptions.value = response.data || []
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function getLogList() {
  logLoading.value = true
  const params: LeaderVerifyLogQueryParams = { ...logQuery }
  if (params.verifyDate === '') params.verifyDate = undefined
  listLeaderVerifyLogs(params).then(response => {
    logList.value = response.rows || []
    logTotal.value = response.total || 0
    logLoaded.value = true
    logLoading.value = false
  }).catch(() => {
    logLoading.value = false
  })
}

function handleLogQuery() {
  logQuery.pageNum = 1
  getLogList()
}

function resetLogQuery() {
  proxy.resetForm('logQueryRef')
  logQuery.pickupPointId = undefined
  logQuery.verifyDate = undefined
  handleLogQuery()
}

function openLogDetail(row: LeaderVerifyLogListVo) {
  logDetailOpen.value = true
  logDetailLoading.value = true
  logDetail.value = {}
  if (!row.logId) {
    logDetailLoading.value = false
    return
  }
  getLeaderVerifyLog(row.logId).then(response => {
    logDetail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    logDetailLoading.value = false
  })
}

function handleTabChange(name: string | number) {
  if (name === 'log' && !logLoaded.value) {
    getLogList()
  }
}

// 支持工作台通过路由查询参数直接进入核销记录标签页；
// KeepAlive 缓存页面重复进入时同样切换标签、重置分页并刷新核销记录
function applyRouteQuery(query: Record<string, any>) {
  if (queryValue(query, 'tab') !== 'log') return false
  activeTab.value = 'log'
  logQuery.pageNum = 1
  return true
}

if (applyRouteQuery(route.query as Record<string, any>)) {
  getLogList()
}
useRouteQuerySync('/leader-center/verify', applyRouteQuery, getLogList)

loadPickupOptions()
</script>

<style lang="scss">
.dd-leader-verify-page,
.dd-leader-verify-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-verify-page .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-leader-verify-page .amount-text,
.dd-leader-verify-drawer .amount-text {
  font-variant-numeric: tabular-nums;
}

.verify-input-card {
  background-color: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 20px 24px;
  margin-bottom: 16px;
}

.verify-input-head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 14px;
}

.verify-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.verify-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.verify-input-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.verify-input-row .code-input {
  width: 300px;
  max-width: 100%;
}

.verify-input-row .code-input .el-input__inner {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 4px;
  text-transform: uppercase;
}

.verify-feedback {
  margin-top: 16px;
}

.verify-result-card {
  background-color: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 18px 20px 16px;
}

.result-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.result-title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}

.result-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.detail-section-title {
  margin: 18px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.verify-result-tip {
  margin-top: 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.verify-reminder {
  margin-bottom: 12px;
}

.dd-leader-verify-page .goods-thumb,
.dd-leader-verify-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-leader-verify-page .image-slot,
.dd-leader-verify-drawer .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-leader-verify-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-leader-verify-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-leader-verify-drawer .detail-tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-leader-verify-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
