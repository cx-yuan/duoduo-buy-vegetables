<template>
  <div class="app-container dd-stock-log-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="商品名称" prop="spuName">
        <el-input
          v-model="queryParams.spuName"
          placeholder="请输入商品名称"
          clearable
          style="width: 170px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="SKU" prop="skuKeyword">
        <el-input
          v-model="queryParams.skuKeyword"
          placeholder="SKU编码或名称"
          clearable
          style="width: 170px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="变动类型" prop="changeType">
        <el-select v-model="queryParams.changeType" placeholder="变动类型" clearable style="width: 130px">
          <el-option
            v-for="dict in dd_stock_change_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="关联订单" prop="orderKeyword">
        <el-input
          v-model="queryParams.orderKeyword"
          placeholder="订单号或订单ID"
          clearable
          style="width: 160px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="操作时间" prop="dateRange">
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
      <el-col :span="1.5" v-if="activeSkuId">
        <el-tag closable type="info" class="sku-filter-tag" @close="clearSkuFilter">
          仅显示SKU：{{ activeSkuCode || activeSkuId }}
        </el-tag>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="logList" border>
      <el-table-column prop="spuName" label="商品名称" min-width="160" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.spuName || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="skuCode" label="SKU编码" width="140" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.skuCode || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="specText" label="规格组合" width="120" show-overflow-tooltip />
      <el-table-column label="变动类型" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_stock_change_type" :value="scope.row.changeType" />
        </template>
      </el-table-column>
      <el-table-column label="变动前库存" width="95" align="center">
        <template #default="scope">
          <span>{{ scope.row.beforeQuantity }}</span>
        </template>
      </el-table-column>
      <el-table-column label="变动数量" width="105" align="center">
        <template #default="scope">
          <span :class="changeClass(scope.row.changeQuantity)">{{ formatChange(scope.row.changeQuantity) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="变动后库存" width="95" align="center">
        <template #default="scope">
          <span>{{ scope.row.afterQuantity }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="变动原因" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.remark || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作人" width="160" show-overflow-tooltip>
        <template #default="scope">
          <el-tag
            size="small"
            :type="scope.row.operatorType === 2 ? 'success' : 'info'"
            class="operator-type-tag"
          >{{ scope.row.operatorType === 2 ? '消费者' : '后台' }}</el-tag>
          <span>{{ scope.row.operatorName || scope.row.createBy || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="关联订单" width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.orderNo || scope.row.orderId || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作时间" width="165" align="center">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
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
  </div>
</template>

<script setup lang="ts" name="DdStockLog">
import { useRoute, useRouter } from 'vue-router'
import { listStockLog } from '@/api/dd/stock'
import type { StockLogListVo, StockLogQueryParams } from '@/types/api/dd/stock'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()
const { dd_stock_change_type } = proxy.useDict('dd_stock_change_type')

const logList = ref<StockLogListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])
const activeSkuId = ref<string>('')
const activeSkuCode = ref<string>('')

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    spuName: undefined,
    skuKeyword: undefined,
    changeType: undefined,
    orderKeyword: undefined,
    skuId: undefined,
    beginTime: undefined,
    endTime: undefined
  } as StockLogQueryParams
})
const { queryParams } = toRefs(data)

/** 变动数量展示：增加显示正数，减少显示负数 */
function formatChange(quantity?: number) {
  const value = Number(quantity ?? 0)
  if (value > 0) return '+' + value
  return String(value)
}

function changeClass(quantity?: number) {
  const value = Number(quantity ?? 0)
  if (value > 0) return 'qty-plus'
  if (value < 0) return 'qty-minus'
  return 'qty-zero'
}

/** 组装时间范围条件 */
function applyDateRange() {
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.value.beginTime = dateRange.value[0] + ' 00:00:00'
    queryParams.value.endTime = dateRange.value[1] + ' 23:59:59'
  } else {
    queryParams.value.beginTime = undefined
    queryParams.value.endTime = undefined
  }
}

function getList() {
  applyDateRange()
  loading.value = true
  listStockLog(queryParams.value).then(response => {
    logList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  dateRange.value = []
  // 从库存管理跳转带入的SKU筛选条件保留，可通过标签关闭
  queryParams.value.skuId = activeSkuId.value || undefined
  handleQuery()
}

/** 清除从库存管理带入的SKU筛选 */
function clearSkuFilter() {
  activeSkuId.value = ''
  activeSkuCode.value = ''
  queryParams.value.skuId = undefined
  queryParams.value.pageNum = 1
  router.replace({ path: '/dd/stock-log' })
  getList()
}

/** 应用路由中的SKU筛选（从库存管理“查看流水”进入） */
function applyRouteSku() {
  const skuId = route.query.skuId ? String(route.query.skuId) : ''
  if (skuId) {
    activeSkuId.value = skuId
    activeSkuCode.value = route.query.skuCode ? String(route.query.skuCode) : ''
    queryParams.value.skuId = skuId
  }
}

watch(
  () => route.query,
  () => {
    const skuId = route.query.skuId ? String(route.query.skuId) : ''
    if (skuId && skuId !== activeSkuId.value) {
      applyRouteSku()
      queryParams.value.pageNum = 1
      getList()
    }
  }
)

applyRouteSku()
getList()
</script>

<style lang="scss">
.dd-stock-log-page {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-stock-log-page .sku-filter-tag {
  margin-bottom: 4px;
}

.dd-stock-log-page .operator-type-tag {
  margin-right: 4px;
}

.dd-stock-log-page .qty-plus {
  color: var(--el-color-success);
  font-weight: 500;
}

.dd-stock-log-page .qty-minus {
  color: var(--el-color-danger);
  font-weight: 500;
}

.dd-stock-log-page .qty-zero {
  color: var(--el-text-color-secondary);
}
</style>
