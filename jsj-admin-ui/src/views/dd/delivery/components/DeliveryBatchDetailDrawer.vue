<template>
  <el-drawer
    :model-value="modelValue"
    @update:model-value="onVisibleChange"
    title="配送批次详情"
    size="800px"
    append-to-body
    class="dd-delivery-drawer"
  >
    <div v-loading="detailLoading" class="detail-body">
      <template v-if="detail.batchId">
        <div class="detail-section-title">批次基础信息</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="批次编号">{{ detail.batchNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="配送状态">
            <dict-tag :options="dd_delivery_batch_status" :value="detail.status" />
          </el-descriptions-item>
          <el-descriptions-item label="预计提货日期">{{ detail.pickupDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="订单数量">{{ detail.orderCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="商品总件数">{{ detail.totalQuantity ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="确认收货团长">{{ detail.receiveLeaderName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="配送备注" :span="2">{{ detail.remark || '无' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">自提点及负责人信息</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="自提点名称">{{ detail.pickupPointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点状态">
            <dict-tag :options="dd_common_status" :value="detail.pickupPointStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.pickupPointContactName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detail.pickupPointContactPhone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="营业时间">{{ detail.pickupPointBusinessHours || '—' }}</el-descriptions-item>
          <el-descriptions-item label="团长姓名">{{ detail.leaderName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="团长电话">{{ detail.leaderPhone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="团长登录账号">{{ detail.leaderUserName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提地址" :span="2">{{ detail.pickupPointAddress || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">配送商品汇总清单（按SKU汇总）</div>
        <el-table :data="detail.skuList || []" border size="small">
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

        <div class="detail-section-title">关联订单清单</div>
        <el-table :data="detail.orders || []" border size="small">
          <el-table-column prop="orderNo" label="订单编号" min-width="170" show-overflow-tooltip />
          <el-table-column prop="consumerNickname" label="消费者" min-width="100" show-overflow-tooltip>
            <template #default="scope">{{ scope.row.consumerNickname || '—' }}</template>
          </el-table-column>
          <el-table-column prop="totalQuantity" label="件数" width="65" align="right" />
          <el-table-column label="实付金额" width="105" align="right">
            <template #default="scope">
              <span class="amount-text">{{ formatCent(scope.row.paidAmountCent) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="订单状态" width="90" align="center">
            <template #default="scope">
              <dict-tag :options="dd_order_status" :value="scope.row.orderStatus" />
            </template>
          </el-table-column>
          <el-table-column label="发货时间" width="150" align="center">
            <template #default="scope">
              <span>{{ scope.row.deliveryTime ? parseTime(scope.row.deliveryTime) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="收货时间" width="150" align="center">
            <template #default="scope">
              <span>{{ scope.row.receiveTime ? parseTime(scope.row.receiveTime) : '—' }}</span>
            </template>
          </el-table-column>
        </el-table>

        <div class="detail-section-title">配送进度及业务时间</div>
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
        v-if="allowDispatch && detail.batchId && detail.status === 0"
        type="primary"
        :loading="dispatching"
        :disabled="dispatchDisabled"
        @click="emit('dispatch', detail)"
        v-hasPermi="['dd:delivery:dispatch']"
      >确认发货</el-button>
      <el-button @click="close">关 闭</el-button>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { getDeliveryBatch } from '@/api/dd/delivery'
import { formatCent } from '@/utils/money'
import type { DeliveryBatchDetailVo, DeliverySkuSummaryVo } from '@/types/api/dd/delivery'

const props = withDefaults(defineProps<{
  modelValue: boolean
  batchId?: string
  allowDispatch?: boolean
  dispatching?: boolean
  dispatchDisabled?: boolean
}>(), {
  batchId: '',
  allowDispatch: false,
  dispatching: false,
  dispatchDisabled: false
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'dispatch', detail: DeliveryBatchDetailVo): void
}>()

const { proxy } = getCurrentInstance() as any
const { dd_delivery_batch_status, dd_order_status, dd_common_status } = proxy.useDict(
  'dd_delivery_batch_status',
  'dd_order_status',
  'dd_common_status'
)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const detail = ref<DeliveryBatchDetailVo>({})
const detailLoading = ref<boolean>(false)
// 请求序号：批次切换/关闭抽屉后旧请求响应直接丢弃，只有当前有效请求才能结束加载状态
let detailSeq = 0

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

function loadDetail(batchId?: string) {
  const id = batchId === undefined ? props.batchId : batchId
  const seq = ++detailSeq
  detail.value = {}
  if (!id) {
    detailLoading.value = false
    return
  }
  detailLoading.value = true
  getDeliveryBatch(id).then(response => {
    // 过期请求响应直接丢弃，防止旧批次数据覆盖当前批次
    if (seq !== detailSeq) return
    detail.value = response.data || {}
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    // 只有当前有效请求才能结束加载状态
    if (seq === detailSeq) {
      detailLoading.value = false
    }
  })
}

function onVisibleChange(value: boolean) {
  emit('update:modelValue', value)
}

function close() {
  emit('update:modelValue', false)
}

watch(() => props.modelValue, (visible: boolean) => {
  if (visible) {
    loadDetail()
  } else {
    // 关闭抽屉时使进行中的请求失效并结束加载状态
    detailSeq++
    detailLoading.value = false
  }
})

watch(() => props.batchId, (batchId: string) => {
  if (props.modelValue && batchId) {
    loadDetail(batchId)
  }
})

defineExpose({
  reload: () => loadDetail()
})
</script>

<style lang="scss">
.dd-delivery-drawer {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-delivery-drawer .detail-body {
  padding: 0 4px 12px;
}

.dd-delivery-drawer .detail-section-title {
  margin: 16px 0 10px;
  padding-left: 10px;
  border-left: 4px solid var(--el-color-success);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.dd-delivery-drawer .detail-section-title:first-child {
  margin-top: 0;
}

.dd-delivery-drawer .goods-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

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

.dd-delivery-drawer .sub-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.dd-delivery-drawer .amount-text {
  font-variant-numeric: tabular-nums;
}

.dd-delivery-drawer .detail-empty {
  padding: 60px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}
</style>
