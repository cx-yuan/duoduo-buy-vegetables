<template>
  <div class="app-container dd-product-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="商品名称" prop="spuName">
        <el-input
          v-model="queryParams.spuName"
          placeholder="请输入商品名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="商品编码" prop="spuCode">
        <el-input
          v-model="queryParams.spuCode"
          placeholder="请输入商品编码"
          clearable
          style="width: 200px"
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
          style="width: 200px"
        />
      </el-form-item>
      <el-form-item label="上下架状态" prop="publishStatus">
        <el-select v-model="queryParams.publishStatus" placeholder="上下架状态" clearable style="width: 160px">
          <el-option
            v-for="dict in dd_product_publish_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="推荐状态" prop="isRecommend">
        <el-select v-model="queryParams.isRecommend" placeholder="推荐状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_recommend"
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
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['dd:product:add']"
        >新增商品</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="productList" border>
      <el-table-column label="封面" width="88" align="center">
        <template #default="scope">
          <el-image
            v-if="scope.row.coverImage"
            class="product-cover"
            :src="resolveImageUrl(scope.row.coverImage)"
            :preview-src-list="[resolveImageUrl(scope.row.coverImage)]"
            preview-teleported
            fit="cover"
          />
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="spuName" label="商品名称" min-width="200" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="商品分类" width="140" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.categoryName || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="spuCode" label="商品编码" width="150" show-overflow-tooltip />
      <el-table-column label="SKU价格" width="170" align="center">
        <template #default="scope">
          <span>{{ formatPrice(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="publishStatus" label="上下架状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_product_publish_status" :value="scope.row.publishStatus" />
        </template>
      </el-table-column>
      <el-table-column prop="isRecommend" label="推荐" width="80" align="center">
        <template #default="scope">
          <dict-tag :options="dd_recommend" :value="scope.row.isRecommend" />
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="165" align="center">
        <template #default="scope">
          <span>{{ parseTime(scope.row.updateTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="300" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="handleDetail(scope.row)"
            v-hasPermi="['dd:product:query']"
          >详情</el-button>
          <el-button
            link
            type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['dd:product:edit']"
          >编辑</el-button>
          <el-button
            v-if="scope.row.publishStatus === 1"
            link
            type="primary"
            icon="Bottom"
            @click="handlePublishStatus(scope.row, 2)"
            v-hasPermi="['dd:product:publish']"
          >下架</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="Top"
            @click="handlePublishStatus(scope.row, 1)"
            v-hasPermi="['dd:product:publish']"
          >上架</el-button>
          <el-button
            link
            type="primary"
            :icon="scope.row.isRecommend === 1 ? 'Close' : 'Star'"
            @click="handleRecommend(scope.row)"
            v-hasPermi="['dd:product:edit']"
          >{{ scope.row.isRecommend === 1 ? '取消推荐' : '推荐' }}</el-button>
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

    <!-- 商品详情（只读） -->
    <el-dialog title="商品详情" v-model="detailOpen" width="1000px" append-to-body class="dd-product-dialog">
      <div v-loading="detailLoading" class="detail-body">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="商品名称">{{ detail.spuName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="商品编码">{{ detail.spuCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="商品分类">{{ detail.categoryName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="副标题">{{ detail.subtitle || '—' }}</el-descriptions-item>
          <el-descriptions-item label="品牌">{{ detail.brandName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="产地">{{ detail.originPlace || '—' }}</el-descriptions-item>
          <el-descriptions-item label="储存类型">{{ dictLabel(dd_storage_type, detail.storageType) }}</el-descriptions-item>
          <el-descriptions-item label="储存说明">{{ detail.storageDesc || '—' }}</el-descriptions-item>
          <el-descriptions-item label="上下架状态">
            <dict-tag :options="dd_product_publish_status" :value="detail.publishStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="推荐状态">
            <dict-tag :options="dd_recommend" :value="detail.isRecommend" />
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ parseTime(detail.createTime) || '—' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ parseTime(detail.updateTime) || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">销售规格</div>
        <div v-if="detail.specs && detail.specs.length" class="spec-list">
          <div v-for="spec in detail.specs" :key="spec.id" class="spec-line">
            <span class="spec-name">{{ spec.specName }}：</span>
            <el-tag v-for="value in spec.values" :key="value.id" size="small" type="info">{{ value.valueName }}</el-tag>
          </div>
        </div>
        <div v-else class="detail-empty">无销售规格（默认单规格商品）</div>

        <div class="detail-section-title">SKU信息</div>
        <el-table :data="detail.skus || []" border size="small">
          <el-table-column prop="specText" label="规格组合" width="140" />
          <el-table-column prop="skuCode" label="SKU编码" width="130" show-overflow-tooltip />
          <el-table-column prop="skuName" label="SKU名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="unitName" label="单位" width="60" align="center" />
          <el-table-column label="售价" width="90" align="right">
            <template #default="scope">
              <span>{{ formatYuan(scope.row.salePriceCent) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="参考价" width="90" align="right">
            <template #default="scope">
              <span>{{ scope.row.marketPriceCent != null ? formatYuan(scope.row.marketPriceCent) : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="净重(g)" width="80" align="center">
            <template #default="scope">
              <span>{{ scope.row.netWeightG != null ? scope.row.netWeightG : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="保质期(天)" width="90" align="center">
            <template #default="scope">
              <span>{{ scope.row.shelfLifeDays != null ? scope.row.shelfLifeDays : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="SKU图片" width="76" align="center">
            <template #default="scope">
              <el-image
                v-if="scope.row.imageUrl"
                class="sku-detail-image"
                :src="resolveImageUrl(scope.row.imageUrl)"
                :preview-src-list="[resolveImageUrl(scope.row.imageUrl)]"
                preview-teleported
                fit="cover"
              />
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120" align="center">
            <template #default="scope">
              <dict-tag :options="dd_common_status" :value="scope.row.status" />
              <el-tooltip
                v-if="scope.row.referenced"
                content="已被订单/库存/购物车/评价引用，仅允许停用，不可删除或修改规格组合"
                placement="top"
              >
                <el-tag size="small" type="warning" class="referenced-tag">已引用</el-tag>
              </el-tooltip>
            </template>
          </el-table-column>
        </el-table>

        <div class="detail-section-title">商品图片</div>
        <div class="image-group">
          <div class="image-group-label">展示图</div>
          <div v-if="detail.displayImages && detail.displayImages.length" class="image-list">
            <el-image
              v-for="image in detail.displayImages"
              :key="image.id"
              class="detail-image"
              :src="resolveImageUrl(image.imageUrl)"
              :preview-src-list="displayPreviewList"
              preview-teleported
              fit="cover"
            />
          </div>
          <div v-else class="detail-empty">暂无展示图</div>
        </div>
        <div class="image-group">
          <div class="image-group-label">详情图</div>
          <div v-if="detail.detailImages && detail.detailImages.length" class="image-list">
            <el-image
              v-for="image in detail.detailImages"
              :key="image.id"
              class="detail-image"
              :src="resolveImageUrl(image.imageUrl)"
              :preview-src-list="detailPreviewList"
              preview-teleported
              fit="cover"
            />
          </div>
          <div v-else class="detail-empty">暂无详情图</div>
        </div>

        <div class="detail-section-title">商品详情</div>
        <div v-if="sanitizedDetailContent" class="detail-content" v-html="sanitizedDetailContent"></div>
        <div v-else class="detail-empty">暂无商品详情</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdProduct">
import { useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import {
  listProduct,
  listProductCategoryOptions,
  getProduct,
  changeProductPublishStatus,
  changeProductRecommend
} from '@/api/dd/product'
import type { ProductListVo, ProductDetailVo, ProductQueryParams } from '@/types/api/dd/product'

const { proxy } = getCurrentInstance()
const router = useRouter()
const { dd_product_publish_status, dd_recommend, dd_storage_type, dd_common_status } = proxy.useDict(
  'dd_product_publish_status',
  'dd_recommend',
  'dd_storage_type',
  'dd_common_status'
)

const productList = ref<ProductListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const categoryOptions = ref<any[]>([])
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<ProductDetailVo>({})
const baseUrl = import.meta.env.VITE_APP_BASE_API

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    spuName: undefined,
    spuCode: undefined,
    categoryId: undefined,
    publishStatus: undefined,
    isRecommend: undefined
  } as ProductQueryParams
})
const { queryParams } = toRefs(data)

const displayPreviewList = computed(() =>
  (detail.value.displayImages || []).map(item => resolveImageUrl(item.imageUrl))
)
const detailPreviewList = computed(() =>
  (detail.value.detailImages || []).map(item => resolveImageUrl(item.imageUrl))
)
/** 富文本详情展示前使用 DOMPurify 净化，防止存储型 XSS */
const sanitizedDetailContent = computed(() => {
  const raw = detail.value.detailContent || ''
  if (!raw) return ''
  return DOMPurify.sanitize(raw, {
    FORBID_TAGS: ['script', 'style', 'iframe', 'object', 'embed', 'form'],
    FORBID_ATTR: ['onerror', 'onload', 'onclick', 'onmouseover', 'onfocus', 'onblur']
  })
})

/** 图片相对路径拼接接口前缀 */
function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

/** 分转元展示 */
function formatYuan(cent?: number | null) {
  if (cent === null || cent === undefined) return '—'
  return '¥' + (Number(cent) / 100).toFixed(2)
}

/** 价格展示：单价格或价格区间 */
function formatPrice(row: ProductListVo) {
  if (row.priceMinCent === null || row.priceMinCent === undefined) return '—'
  if (row.priceMaxCent === null || row.priceMaxCent === undefined || row.priceMinCent === row.priceMaxCent) {
    return formatYuan(row.priceMinCent)
  }
  return formatYuan(row.priceMinCent) + ' ~ ' + formatYuan(row.priceMaxCent)
}

/** 字典标签文本 */
function dictLabel(dict: any[], value?: number | string) {
  if (value === null || value === undefined) return '—'
  const item = (dict || []).find(d => String(d.value) === String(value))
  return item ? item.label : '—'
}

/** 查询分类下拉选项 */
function getCategoryOptions() {
  listProductCategoryOptions().then(response => {
    categoryOptions.value = proxy.handleTree(response.data || [], 'id')
  })
}

/** 查询商品列表 */
function getList() {
  loading.value = true
  listProduct(queryParams.value).then(response => {
    productList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 新增商品 */
function handleAdd() {
  router.push('/dd/product-edit/index')
}

/** 编辑商品 */
function handleUpdate(row: ProductListVo) {
  router.push('/dd/product-edit/index/' + row.id)
}

/** 查看详情 */
function handleDetail(row: ProductListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getProduct(row.id as string).then(response => {
    detail.value = response.data || {}
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 上架/下架 */
function handlePublishStatus(row: ProductListVo, publishStatus: number) {
  const actionText = publishStatus === 1 ? '上架' : '下架'
  proxy.$modal.confirm('是否确认' + actionText + '商品"' + row.spuName + '"?').then(() => {
    return changeProductPublishStatus(row.id as string, publishStatus)
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {})
}

/** 推荐/取消推荐 */
function handleRecommend(row: ProductListVo) {
  const nextValue = row.isRecommend === 1 ? 0 : 1
  const actionText = nextValue === 1 ? '推荐' : '取消推荐'
  proxy.$modal.confirm('是否确认' + actionText + '商品"' + row.spuName + '"?').then(() => {
    return changeProductRecommend(row.id as string, nextValue)
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {})
}

getCategoryOptions()
getList()
</script>

<style lang="scss">
.dd-product-page,
.dd-product-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-product-page .product-cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
  vertical-align: middle;
}

.dd-product-page .empty-text {
  color: var(--el-text-color-placeholder);
}

.dd-product-dialog .detail-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dd-product-dialog .detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
}

.dd-product-dialog .spec-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.dd-product-dialog .spec-name {
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.dd-product-dialog .detail-empty {
  color: var(--el-text-color-placeholder);
  font-size: 13px;
}

.dd-product-dialog .image-group {
  margin-bottom: 8px;
}

.dd-product-dialog .image-group-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 6px;
}

.dd-product-dialog .image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.dd-product-dialog .detail-image {
  width: 84px;
  height: 84px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
}

.dd-product-dialog .sku-detail-image {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
  vertical-align: middle;
}

.dd-product-dialog .referenced-tag {
  margin-left: 4px;
}

.dd-product-dialog .detail-content {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 12px;
  max-height: 300px;
  overflow-y: auto;
  font-size: 13px;
  line-height: 1.6;
}

.dd-product-dialog .detail-content :deep(img) {
  max-width: 100%;
}
</style>
