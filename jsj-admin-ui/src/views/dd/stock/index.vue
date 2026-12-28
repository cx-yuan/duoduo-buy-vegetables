<template>
  <div class="app-container dd-stock-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="商品名称" prop="spuName">
        <el-input
          v-model="queryParams.spuName"
          placeholder="请输入商品名称"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="商品分类" prop="categoryId">
        <el-tree-select
          v-model="queryParams.categoryId"
          :data="categoryOptions"
          :props="{ value: 'id', label: 'categoryName', children: 'children' }"
          value-key="id"
          placeholder="请选择商品分类"
          clearable
          check-strictly
          :render-after-expand="false"
          style="width: 180px"
        />
      </el-form-item>
      <el-form-item label="SKU" prop="skuKeyword">
        <el-input
          v-model="queryParams.skuKeyword"
          placeholder="SKU名称或编码"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="SKU状态" prop="skuStatus">
        <el-select v-model="queryParams.skuStatus" placeholder="SKU状态" clearable style="width: 120px">
          <el-option
            v-for="dict in dd_common_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="库存状态" prop="stockStatus">
        <el-select v-model="queryParams.stockStatus" placeholder="库存状态" clearable style="width: 130px">
          <el-option
            v-for="dict in dd_stock_status"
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
        <el-button
          type="primary"
          plain
          icon="Tickets"
          @click="goStockLog()"
          v-hasPermi="['dd:stockLog:list']"
        >库存流水</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="stockList" border>
      <el-table-column label="商品" min-width="220">
        <template #default="scope">
          <div class="product-cell">
            <el-image
              v-if="scope.row.coverImage"
              class="product-thumb"
              :src="resolveImageUrl(scope.row.coverImage)"
              :preview-src-list="[resolveImageUrl(scope.row.coverImage)]"
              preview-teleported
              fit="cover"
            />
            <span v-else class="thumb-placeholder">—</span>
            <div class="product-name" :title="scope.row.spuName">{{ scope.row.spuName }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="商品分类" width="120" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.categoryName || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="skuCode" label="SKU编码" width="140" show-overflow-tooltip />
      <el-table-column prop="specText" label="规格组合" width="130" show-overflow-tooltip />
      <el-table-column prop="unitName" label="销售单位" width="86" align="center" />
      <el-table-column label="当前库存" width="96" align="center">
        <template #default="scope">
          <span :class="stockQuantityClass(scope.row)">{{ formatQuantity(scope.row.stockQuantity) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="预警值" width="86" align="center">
        <template #default="scope">
          <span>{{ formatQuantity(scope.row.warningQuantity) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="库存状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_stock_status" :value="scope.row.stockStatus" />
        </template>
      </el-table-column>
      <el-table-column label="SKU状态" width="90" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.skuStatus" />
        </template>
      </el-table-column>
      <el-table-column label="最后更新时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.updateTime ? parseTime(scope.row.updateTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="290" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            v-if="isUninitialized(scope.row)"
            link
            type="primary"
            icon="Plus"
            @click="openInit(scope.row)"
            v-hasPermi="['dd:stock:init']"
          >初始化库存</el-button>
          <template v-else>
            <el-button
              link
              type="primary"
              icon="Upload"
              @click="openInbound(scope.row)"
              v-hasPermi="['dd:stock:inbound']"
            >入库</el-button>
            <el-button
              link
              type="primary"
              icon="Edit"
              @click="openAdjust(scope.row)"
              v-hasPermi="['dd:stock:adjust']"
            >盘点调整</el-button>
            <el-button
              link
              type="primary"
              icon="Bell"
              @click="openWarning(scope.row)"
              v-hasPermi="['dd:stock:warning']"
            >预警设置</el-button>
          </template>
          <el-button
            link
            type="primary"
            icon="View"
            @click="goStockLog(scope.row)"
            v-hasPermi="['dd:stockLog:list']"
          >查看流水</el-button>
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

    <!-- 库存操作弹窗：初始化 / 入库 / 盘点调整 / 预警设置 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="520px" append-to-body class="dd-stock-dialog">
      <div class="dialog-sku-info">
        <div class="sku-info-line"><span class="label">商品：</span>{{ currentRow.spuName || '—' }}</div>
        <div class="sku-info-line"><span class="label">SKU：</span>{{ currentRow.skuName || '—' }}（{{ currentRow.skuCode || '—' }}）</div>
        <div class="sku-info-line"><span class="label">规格组合：</span>{{ currentRow.specText || '默认' }} / {{ currentRow.unitName || '—' }}</div>
      </div>

      <!-- 初始化 -->
      <el-form v-if="dialogType === 'init'" label-width="110px" class="dialog-form">
        <el-form-item label="初始库存数量" required>
          <el-input-number v-model="actionForm.stockQuantity" :min="0" :max="99999999" :precision="0" controls-position="right" style="width: 100%" />
          <div class="tip">允许为0；同一SKU只能初始化一次，初始化成功会生成初始化流水</div>
        </el-form-item>
        <el-form-item label="库存预警数量">
          <el-input-number v-model="actionForm.warningQuantity" :min="0" :max="99999999" :precision="0" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="actionForm.remark" placeholder="选填，如期初建账" maxlength="255" />
        </el-form-item>
      </el-form>

      <!-- 入库 -->
      <el-form v-else-if="dialogType === 'inbound'" label-width="110px" class="dialog-form">
        <el-form-item label="当前库存">
          <span class="current-value">{{ formatQuantity(currentRow.stockQuantity) }}</span>
        </el-form-item>
        <el-form-item label="入库数量" required>
          <el-input-number v-model="actionForm.quantity" :min="1" :max="99999999" :precision="0" :step="1" controls-position="right" style="width: 100%" />
          <div class="tip">入库数量必须为正整数，入库后库存：{{ inboundPreview }}</div>
        </el-form-item>
        <el-form-item label="入库原因" required>
          <el-input v-model="actionForm.remark" placeholder="请输入入库原因，如采购入库" maxlength="255" />
        </el-form-item>
      </el-form>

      <!-- 盘点调整 -->
      <el-form v-else-if="dialogType === 'adjust'" label-width="110px" class="dialog-form">
        <el-form-item label="当前库存">
          <span class="current-value">{{ formatQuantity(currentRow.stockQuantity) }}</span>
        </el-form-item>
        <el-form-item label="实际盘点数量" required>
          <el-input-number v-model="actionForm.actualQuantity" :min="0" :max="99999999" :precision="0" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="盘点结果">
          <el-tag v-if="adjustDelta > 0" type="success">盘盈 +{{ adjustDelta }}</el-tag>
          <el-tag v-else-if="adjustDelta < 0" type="danger">盘亏 {{ adjustDelta }}</el-tag>
          <el-tag v-else type="info">库存无变化（不生成流水）</el-tag>
        </el-form-item>
        <el-form-item label="调整原因" required>
          <el-input v-model="actionForm.remark" placeholder="请输入调整原因，如盘点差异" maxlength="255" />
        </el-form-item>
      </el-form>

      <!-- 预警设置 -->
      <el-form v-else label-width="110px" class="dialog-form">
        <el-form-item label="当前库存">
          <span class="current-value">{{ formatQuantity(currentRow.stockQuantity) }}</span>
        </el-form-item>
        <el-form-item label="当前预警值">
          <span class="current-value">{{ formatQuantity(currentRow.warningQuantity) }}</span>
        </el-form-item>
        <el-form-item label="库存预警数量" required>
          <el-input-number v-model="actionForm.warningQuantity" :min="0" :max="99999999" :precision="0" controls-position="right" style="width: 100%" />
          <div class="tip">仅修改预警阈值，不生成库存数量变动流水</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitAction">确 定</el-button>
          <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdStock">
import { useRouter, useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import {
  listStock,
  listStockCategoryOptions,
  initStock,
  inboundStock,
  adjustStock,
  updateStockWarning
} from '@/api/dd/stock'
import type { StockListVo, StockQueryParams, StockChangeResultVo } from '@/types/api/dd/stock'

const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()
const { dd_stock_status, dd_common_status } = proxy.useDict('dd_stock_status', 'dd_common_status')

const stockList = ref<StockListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const categoryOptions = ref<any[]>([])
const submitting = ref<boolean>(false)
const dialogVisible = ref<boolean>(false)
const dialogType = ref<'init' | 'inbound' | 'adjust' | 'warning'>('init')
const currentRow = ref<StockListVo>({})
const baseUrl = import.meta.env.VITE_APP_BASE_API

const actionForm = reactive({
  stockQuantity: 0,
  warningQuantity: 0,
  quantity: 1,
  actualQuantity: 0,
  remark: ''
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    spuName: undefined,
    categoryId: undefined,
    skuKeyword: undefined,
    skuStatus: undefined,
    stockStatus: undefined
  } as StockQueryParams
})
const { queryParams } = toRefs(data)

const dialogTitle = computed(() => {
  if (dialogType.value === 'init') return '初始化库存'
  if (dialogType.value === 'inbound') return '商品入库'
  if (dialogType.value === 'adjust') return '盘点调整'
  return '库存预警设置'
})

const adjustDelta = computed(() => {
  return Number(actionForm.actualQuantity || 0) - Number(currentRow.value.stockQuantity ?? 0)
})

const inboundPreview = computed(() => {
  return Number(currentRow.value.stockQuantity ?? 0) + Number(actionForm.quantity || 0)
})

/** 图片相对路径拼接接口前缀 */
function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function isUninitialized(row: StockListVo) {
  return row.stockStatus === 0 || !row.id
}

function formatQuantity(value?: number | null) {
  if (value === null || value === undefined) return '—'
  return String(value)
}

function stockQuantityClass(row: StockListVo) {
  if (row.stockStatus === 1) return 'qty-out'
  if (row.stockStatus === 2) return 'qty-warning'
  return ''
}

/** 查询分类下拉选项 */
function getCategoryOptions() {
  listStockCategoryOptions().then(response => {
    categoryOptions.value = proxy.handleTree(response.data || [], 'id')
  })
}

/** 查询库存列表 */
function getList() {
  loading.value = true
  listStock(queryParams.value).then(response => {
    stockList.value = response.rows || []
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
  handleQuery()
}

/** 跳转库存流水（可按SKU自动筛选） */
function goStockLog(row?: StockListVo) {
  if (row && row.skuId) {
    router.push({ path: '/dd/stock-log', query: { skuId: row.skuId, skuCode: row.skuCode || '' } })
    return
  }
  router.push('/dd/stock-log')
}

function openInit(row: StockListVo) {
  currentRow.value = row
  actionForm.stockQuantity = 0
  actionForm.warningQuantity = 0
  actionForm.remark = ''
  dialogType.value = 'init'
  dialogVisible.value = true
}

function openInbound(row: StockListVo) {
  currentRow.value = row
  actionForm.quantity = 1
  actionForm.remark = ''
  dialogType.value = 'inbound'
  dialogVisible.value = true
}

function openAdjust(row: StockListVo) {
  currentRow.value = row
  actionForm.actualQuantity = Number(row.stockQuantity ?? 0)
  actionForm.remark = ''
  dialogType.value = 'adjust'
  dialogVisible.value = true
}

function openWarning(row: StockListVo) {
  currentRow.value = row
  actionForm.warningQuantity = Number(row.warningQuantity ?? 0)
  dialogType.value = 'warning'
  dialogVisible.value = true
}

function finishAction() {
  dialogVisible.value = false
  getList()
}

function submitAction() {
  if (submitting.value) return
  const row = currentRow.value
  if (!row.skuId) return
  const type = dialogType.value
  let request: Promise<any>
  if (type === 'init') {
    const stockQuantity = Number(actionForm.stockQuantity)
    const warningQuantity = Number(actionForm.warningQuantity)
    if (!Number.isInteger(stockQuantity) || stockQuantity < 0) {
      proxy.$modal.msgWarning('初始库存数量必须为不小于0的整数')
      return
    }
    if (!Number.isInteger(warningQuantity) || warningQuantity < 0) {
      proxy.$modal.msgWarning('库存预警数量必须为不小于0的整数')
      return
    }
    request = initStock({
      skuId: row.skuId,
      stockQuantity,
      warningQuantity,
      remark: actionForm.remark.trim() || undefined
    })
  } else if (type === 'inbound') {
    const quantity = Number(actionForm.quantity)
    if (!Number.isInteger(quantity) || quantity <= 0) {
      proxy.$modal.msgWarning('入库数量必须为正整数')
      return
    }
    if (!actionForm.remark.trim()) {
      proxy.$modal.msgWarning('请输入入库原因')
      return
    }
    request = inboundStock({ skuId: row.skuId, quantity, remark: actionForm.remark.trim() })
  } else if (type === 'adjust') {
    const actualQuantity = Number(actionForm.actualQuantity)
    if (!Number.isInteger(actualQuantity) || actualQuantity < 0) {
      proxy.$modal.msgWarning('实际盘点数量必须为不小于0的整数')
      return
    }
    if (!actionForm.remark.trim()) {
      proxy.$modal.msgWarning('请输入调整原因')
      return
    }
    request = adjustStock({ skuId: row.skuId, actualQuantity, remark: actionForm.remark.trim() })
  } else {
    const warningQuantity = Number(actionForm.warningQuantity)
    if (!Number.isInteger(warningQuantity) || warningQuantity < 0) {
      proxy.$modal.msgWarning('库存预警数量必须为不小于0的整数')
      return
    }
    request = updateStockWarning({ skuId: row.skuId, warningQuantity })
  }

  submitting.value = true
  request.then((response: any) => {
    const result: StockChangeResultVo = response.data || {}
    if (type === 'init') {
      proxy.$modal.msgSuccess('初始化成功，当前库存：' + result.afterQuantity)
    } else if (type === 'inbound') {
      proxy.$modal.msgSuccess('入库成功，当前库存：' + result.afterQuantity)
    } else if (type === 'adjust') {
      if (result.changed === false) {
        proxy.$modal.msgSuccess('盘点数量与当前库存一致，库存无变化')
      } else {
        const actionText = Number(result.changeQuantity) > 0 ? '盘盈 ' : '盘亏 '
        proxy.$modal.msgSuccess('盘点调整成功，' + actionText + Math.abs(Number(result.changeQuantity)) + '，当前库存：' + result.afterQuantity)
      }
    } else {
      proxy.$modal.msgSuccess('预警设置成功')
    }
    finishAction()
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    submitting.value = false
  })
}

// 支持工作台通过路由查询参数带入库存状态筛选（0未初始化 1缺货 2库存预警 3库存正常）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新数据
function applyRouteQuery(query: Record<string, any>) {
  const stockStatus = queryValue(query, 'stockStatus')
  if (!['0', '1', '2', '3'].includes(stockStatus)) return false
  queryParams.value.stockStatus = stockStatus
  queryParams.value.pageNum = 1
  return true
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/dd/stock', applyRouteQuery, getList)

getCategoryOptions()
getList()
</script>

<style lang="scss">
.dd-stock-page,
.dd-stock-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-stock-page .product-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dd-stock-page .product-thumb {
  width: 40px;
  height: 40px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
  flex-shrink: 0;
}

.dd-stock-page .thumb-placeholder {
  width: 40px;
  height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
  color: var(--el-text-color-placeholder);
  flex-shrink: 0;
}

.dd-stock-page .product-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dd-stock-page .qty-out {
  color: var(--el-color-danger);
  font-weight: 500;
}

.dd-stock-page .qty-warning {
  color: var(--el-color-warning);
  font-weight: 500;
}

.dd-stock-dialog .dialog-sku-info {
  background: var(--el-fill-color-light);
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 16px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--el-text-color-regular);
}

.dd-stock-dialog .sku-info-line .label {
  color: var(--el-text-color-secondary);
}

.dd-stock-dialog .dialog-form .tip {
  width: 100%;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  margin-top: 4px;
}

.dd-stock-dialog .current-value {
  font-weight: 500;
  color: var(--el-text-color-primary);
}
</style>
