<template>
  <div class="app-container dd-product-edit-page" v-loading="pageLoading">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
      <!-- 基础信息 -->
      <div class="edit-section">
        <div class="section-title">基础信息</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="商品名称" prop="spuName">
              <el-input v-model="form.spuName" placeholder="请输入商品名称" maxlength="128" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商品编码" prop="spuCode">
              <el-input v-model="form.spuCode" placeholder="字母、数字、下划线、中划线" maxlength="64" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商品分类" prop="categoryId">
              <el-tree-select
                v-model="form.categoryId"
                :data="categoryOptions"
                :props="{ value: 'id', label: 'categoryName', children: 'children' }"
                value-key="id"
                placeholder="请选择商品分类"
                check-strictly
                :render-after-expand="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="副标题" prop="subtitle">
              <el-input v-model="form.subtitle" placeholder="请输入副标题" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌" prop="brandName">
              <el-input v-model="form.brandName" placeholder="请输入品牌名称" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="产地" prop="originPlace">
              <el-input v-model="form.originPlace" placeholder="请输入商品产地" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="储存类型" prop="storageType">
              <el-select v-model="form.storageType" placeholder="请选择储存类型" style="width: 100%">
                <el-option
                  v-for="dict in dd_storage_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="Number(dict.value)"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="储存说明" prop="storageDesc">
              <el-input v-model="form.storageDesc" placeholder="请输入储存说明" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上下架状态">
              <dict-tag :options="dd_product_publish_status" :value="form.publishStatus" />
              <span class="tip inline-tip">
                {{ form.id ? '上下架状态请在商品列表通过上架/下架操作变更' : '新增商品保存后为草稿状态，可在商品列表上架' }}
              </span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="推荐" prop="isRecommend">
              <el-switch v-model="form.isRecommend" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 销售规格与SKU -->
      <div class="edit-section">
        <div class="section-title">销售规格与SKU</div>
        <div class="spec-toolbar">
          <el-button
            type="primary"
            plain
            size="small"
            icon="Plus"
            :disabled="specs.length >= 5"
            @click="addSpec"
          >添加规格</el-button>
          <span class="tip">不添加规格时商品为单规格，系统生成唯一默认SKU（spec_key = DEFAULT）；规格组合上限 {{ MAX_COMBO_COUNT }} 个</span>
        </div>
        <div v-if="specs.length" class="spec-list">
          <div v-for="(spec, si) in specs" :key="spec.key" class="spec-item">
            <div class="spec-item-head">
              <el-input
                v-model="spec.specName"
                placeholder="规格名称，如：重量"
                maxlength="64"
                style="width: 220px"
              />
              <el-button link type="danger" icon="Delete" @click="removeSpec(si)">删除规格</el-button>
            </div>
            <div class="spec-values">
              <el-tag
                v-for="(value, vi) in spec.values"
                :key="value.key"
                closable
                @close="removeValue(si, vi)"
              >{{ value.valueName || '未命名' }}</el-tag>
              <el-input
                v-if="addingSpecKey === spec.key"
                v-model="newValueName"
                size="small"
                placeholder="规格值，回车确认"
                maxlength="64"
                style="width: 160px"
                @keyup.enter="confirmValue(si)"
                @blur="confirmValue(si)"
              />
              <el-button v-else size="small" icon="Plus" @click="startAddValue(spec)">添加规格值</el-button>
            </div>
          </div>
        </div>

        <el-table :data="skuRows" border size="small" class="sku-table">
          <el-table-column label="规格组合" width="170" fixed="left" show-overflow-tooltip>
            <template #default="scope">
              <span>{{ scope.row.specText }}</span>
              <el-tooltip
                v-if="scope.row.referenced"
                content="已被订单/库存/购物车/评价引用，仅允许停用，不可删除或修改规格组合"
                placement="top"
              >
                <el-tag size="small" type="warning" class="referenced-tag">已引用</el-tag>
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column label="SKU编码" width="150">
            <template #default="scope">
              <el-input v-model="scope.row.skuCode" size="small" maxlength="64" placeholder="必填，唯一" />
            </template>
          </el-table-column>
          <el-table-column label="SKU名称" min-width="180">
            <template #default="scope">
              <el-input v-model="scope.row.skuName" size="small" maxlength="128" placeholder="必填" />
            </template>
          </el-table-column>
          <el-table-column label="条码" width="140">
            <template #default="scope">
              <el-input v-model="scope.row.barcode" size="small" maxlength="64" placeholder="选填，唯一" />
            </template>
          </el-table-column>
          <el-table-column label="销售单位" width="100">
            <template #default="scope">
              <el-input
                v-model="scope.row.unitName"
                size="small"
                maxlength="16"
                placeholder="如 份/盒"
                :disabled="scope.row.referenced === true"
              />
            </template>
          </el-table-column>
          <el-table-column label="售价(元)" width="130">
            <template #default="scope">
              <el-input-number
                v-model="scope.row.salePrice"
                size="small"
                :min="0"
                :max="MAX_PRICE_YUAN"
                :precision="2"
                :step="1"
                controls-position="right"
                style="width: 100%"
              />
            </template>
          </el-table-column>
          <el-table-column label="参考价(元)" width="130">
            <template #default="scope">
              <el-input-number
                v-model="scope.row.marketPrice"
                size="small"
                :min="0"
                :max="MAX_PRICE_YUAN"
                :precision="2"
                :step="1"
                controls-position="right"
                style="width: 100%"
              />
            </template>
          </el-table-column>
          <el-table-column label="净重(g)" width="115">
            <template #default="scope">
              <el-input-number
                v-model="scope.row.netWeightG"
                size="small"
                :min="0"
                :precision="0"
                controls-position="right"
                style="width: 100%"
                :disabled="scope.row.referenced === true"
              />
            </template>
          </el-table-column>
          <el-table-column label="保质期(天)" width="115">
            <template #default="scope">
              <el-input-number
                v-model="scope.row.shelfLifeDays"
                size="small"
                :min="0"
                :precision="0"
                controls-position="right"
                style="width: 100%"
              />
            </template>
          </el-table-column>
          <el-table-column label="状态" width="76" align="center">
            <template #default="scope">
              <el-switch v-model="scope.row.status" :active-value="1" :inactive-value="0" />
            </template>
          </el-table-column>
          <el-table-column label="SKU图片" width="108" align="center">
            <template #default="scope">
              <div class="sku-image-cell">
                <image-upload v-model="scope.row.imageUrl" :limit="1" :is-show-tip="false" :file-size="2" />
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div class="tip">
          修改规格或规格值时会按规格组合重建SKU行：规格组合未变化的SKU保留原ID与配置，新增组合生成新SKU；
          已被业务引用的SKU仅允许停用与修改价格等普通信息，不能删除、变更规格组合或修改销售单位与净重
        </div>

        <!-- 历史SKU（规格组合已不在当前规格中，只读展示） -->
        <div v-if="legacySkuRows.length" class="legacy-skus">
          <div class="tip legacy-tip">
            以下历史SKU的规格组合已不在当前规格中，仅展示不可编辑；保存后将停用（若已被业务引用）或删除（未被引用）。
            如需继续销售，请保留对应规格值或新增规格组合。
          </div>
          <el-table :data="legacySkuRows" border size="small">
            <el-table-column prop="specText" label="规格组合" width="150" show-overflow-tooltip />
            <el-table-column prop="skuCode" label="SKU编码" width="150" show-overflow-tooltip />
            <el-table-column prop="skuName" label="SKU名称" min-width="160" show-overflow-tooltip />
            <el-table-column label="售价(元)" width="110" align="right">
              <template #default="scope">
                <span>{{ scope.row.salePrice !== undefined && scope.row.salePrice !== null ? Number(scope.row.salePrice).toFixed(2) : '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="scope">
                <dict-tag :options="dd_common_status" :value="scope.row.status" />
              </template>
            </el-table-column>
            <el-table-column label="业务引用" width="100" align="center">
              <template #default="scope">
                <el-tag v-if="scope.row.referenced" size="small" type="warning">已引用</el-tag>
                <span v-else class="tip">未引用</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 商品图片 -->
      <div class="edit-section">
        <div class="section-title">商品图片</div>
        <el-form-item label="展示图" prop="displayImages">
          <image-upload v-model="form.displayImages" :limit="5" :is-show-tip="false" :file-size="2" />
        </el-form-item>
        <el-form-item label="详情图" prop="detailImages">
          <image-upload v-model="form.detailImages" :limit="10" :is-show-tip="false" :file-size="2" />
        </el-form-item>
        <div class="tip">支持拖拽排序与预览，保存相对访问路径；展示图第一张作为列表封面，上架至少需要一张展示图</div>
      </div>

      <!-- 商品详情 -->
      <div class="edit-section">
        <div class="section-title">商品详情</div>
        <el-form-item label="详情内容" prop="detailContent">
          <editor v-model="form.detailContent" :height="320" />
        </el-form-item>
      </div>
    </el-form>

    <div class="edit-footer">
      <el-button type="primary" :loading="submitting" @click="submitForm">保 存</el-button>
      <el-button @click="handleBack">返 回</el-button>
    </div>
  </div>
</template>

<script setup lang="ts" name="DdProductEdit">
import { useRoute, useRouter } from 'vue-router'
import { listProductCategoryOptions, getProduct, addProduct, updateProduct } from '@/api/dd/product'
import { prepareRichTextForAdmin, prepareRichTextForSave } from '@/utils/richText'
import { MAX_PRICE_YUAN, yuanToCent } from '@/utils/money'
import type { ProductDetailVo, ProductSaveCommand } from '@/types/api/dd/product'

interface ValueRow {
  key: string
  id?: string
  valueName: string
}

interface SpecRow {
  key: string
  id?: string
  specName: string
  values: ValueRow[]
}

interface SkuRow {
  key: string
  id?: string
  specValueKeys: string[]
  specText: string
  skuCode: string
  skuName: string
  barcode: string
  unitName: string
  salePrice: number | undefined
  marketPrice: number | undefined
  netWeightG: number | undefined
  shelfLifeDays: number | undefined
  status: number
  imageUrl: string
  referenced?: boolean
}

/** 前端规格组合数量上限（避免生成大量无效SKU） */
const MAX_COMBO_COUNT = 100

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()
const { dd_product_publish_status, dd_storage_type, dd_common_status } = proxy.useDict(
  'dd_product_publish_status',
  'dd_storage_type',
  'dd_common_status'
)

const formRef = ref()
const pageLoading = ref<boolean>(false)
const submitting = ref<boolean>(false)
const categoryOptions = ref<any[]>([])
const specs = ref<SpecRow[]>([])
const skuRows = ref<SkuRow[]>([])
/** 历史SKU：规格组合已不在当前规格中，仅展示不参与提交 */
const legacySkuRows = ref<SkuRow[]>([])
const addingSpecKey = ref<string | null>(null)
const newValueName = ref<string>('')
let keySeq = 0

function nextKey(prefix: string) {
  keySeq += 1
  return prefix + Date.now().toString(36) + '_' + keySeq
}

const form = reactive({
  id: undefined as string | undefined,
  categoryId: undefined as string | undefined,
  spuCode: '',
  spuName: '',
  subtitle: '',
  brandName: '',
  originPlace: '',
  storageType: 0,
  storageDesc: '',
  detailContent: '',
  publishStatus: 0,
  isRecommend: 0,
  displayImages: '',
  detailImages: '',
  version: undefined as number | undefined
})

const rules = {
  spuName: [{ required: true, message: '商品名称不能为空', trigger: 'blur' }],
  spuCode: [
    { required: true, message: '商品编码不能为空', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: '商品编码只能包含字母、数字、下划线和中划线', trigger: 'blur' }
  ],
  categoryId: [{ required: true, message: '商品分类不能为空', trigger: 'change' }],
  storageType: [{ required: true, message: '储存类型不能为空', trigger: 'change' }]
}

/** 图片相对路径 -> 逗号拼接字符串拆分 */
function splitUrls(value: string) {
  return (value || '').split(',').map(item => item.trim()).filter(Boolean)
}

/** 元 -> 分（字符串转换避免浮点误差，与后端一致） */
function toCent(value: number | undefined | null) {
  return yuanToCent(value)
}

/** 生成新SKU默认名称 */
function buildDefaultSkuName(combo: ValueRow[]) {
  const base = form.spuName.trim()
  const suffix = combo.map(item => item.valueName.trim()).filter(Boolean).join(' ')
  return ([base, suffix].filter(Boolean).join(' ') || '默认规格').slice(0, 128)
}

/** 按当前规格结构计算组合（参与组合的规格：已有规格值） */
function buildCombos(): ValueRow[][] {
  const activeSpecs = specs.value.filter(spec => spec.values.length > 0)
  let combos: ValueRow[][] = [[]]
  for (const spec of activeSpecs) {
    const next: ValueRow[][] = []
    for (const prefix of combos) {
      for (const value of spec.values) {
        next.push([...prefix, value])
      }
    }
    combos = next
  }
  return combos
}

/** 计算当前规格组合数量（可传入即将新增规格值的规格key） */
function calcComboCount(extraSpecKey?: string) {
  let count = 1
  for (const spec of specs.value) {
    const n = spec.values.length + (extraSpecKey === spec.key ? 1 : 0)
    if (n > 0) {
      count *= n
    }
    if (count > MAX_COMBO_COUNT) {
      return count
    }
  }
  return count
}

/** 当前规格结构对应的组合键集合 */
function calcComboKeys() {
  return new Set(buildCombos().map(combo => combo.map(value => value.key).join('|')))
}

/**
 * 按当前规格结构重建SKU行：
 * - 规格组合完全一致的SKU保留原ID与配置；
 * - 新组合生成新SKU（继承非唯一字段，但不继承ID/编码/条码，避免旧ID被复用到不同规格组合）。
 */
function recomputeSkus() {
  const combos = buildCombos()
  const oldRows = skuRows.value
  const oldByKey = new Map<string, SkuRow>()
  oldRows.forEach(row => {
    if (!oldByKey.has(row.key)) oldByKey.set(row.key, row)
  })
  const nextRows: SkuRow[] = combos.map(combo => {
    const keys = combo.map(value => value.key)
    const comboKey = keys.join('|')
    const text = combo.length ? combo.map(value => value.valueName || '未命名').join(' / ') : '默认'
    const exact = oldByKey.get(comboKey)
    if (exact) {
      return { ...exact, key: comboKey, specValueKeys: keys, specText: text }
    }
    let base: SkuRow | undefined
    let bestScore = -1
    for (const row of oldRows) {
      if (row.specValueKeys.length >= keys.length) continue
      const isSubset = row.specValueKeys.every(key => keys.includes(key))
      if (isSubset && row.specValueKeys.length > bestScore) {
        base = row
        bestScore = row.specValueKeys.length
      }
    }
    if (!base && oldRows.length === 1) {
      base = oldRows[0]
    }
    return {
      key: comboKey,
      id: undefined,
      specValueKeys: keys,
      specText: text,
      skuCode: '',
      skuName: buildDefaultSkuName(combo),
      barcode: '',
      unitName: (base && base.unitName) || '份',
      salePrice: base ? base.salePrice : undefined,
      marketPrice: base ? base.marketPrice : undefined,
      netWeightG: base ? base.netWeightG : undefined,
      shelfLifeDays: base ? base.shelfLifeDays : undefined,
      status: base ? base.status : 1,
      imageUrl: (base && base.imageUrl) || '',
      referenced: false
    }
  })
  skuRows.value = nextRows
}

/** 规格值是否被存在业务引用的SKU使用（被引用时禁止删除该规格值） */
function isValueReferenced(valueKey: string) {
  return skuRows.value.some(row => row.referenced && row.specValueKeys.includes(valueKey))
}

function addSpec() {
  if (specs.value.length >= 5) {
    proxy.$modal.msgWarning('销售规格数量不能超过5个')
    return
  }
  specs.value.push({ key: nextKey('spec_'), specName: '', values: [] })
}

function removeSpec(index: number) {
  const spec = specs.value[index]
  if (!spec) return
  if (spec.values.some(value => isValueReferenced(value.key))) {
    proxy.$modal.msgWarning('规格「' + (spec.specName || '未命名') + '」已被存在业务引用的SKU使用，不能删除')
    return
  }
  specs.value.splice(index, 1)
  recomputeSkus()
}

function startAddValue(spec: SpecRow) {
  addingSpecKey.value = spec.key
  newValueName.value = ''
}

function confirmValue(index: number) {
  const spec = specs.value[index]
  if (!spec || addingSpecKey.value !== spec.key) return
  const name = newValueName.value.trim()
  addingSpecKey.value = null
  newValueName.value = ''
  if (!name) return
  if (spec.values.some(value => value.valueName.trim().toLowerCase() === name.toLowerCase())) {
    proxy.$modal.msgWarning('规格值已存在：' + name)
    return
  }
  if (calcComboCount(spec.key) > MAX_COMBO_COUNT) {
    proxy.$modal.msgWarning('规格组合数量不能超过' + MAX_COMBO_COUNT + '个，请减少规格或规格值')
    return
  }
  spec.values.push({ key: nextKey('val_'), valueName: name })
  recomputeSkus()
}

function removeValue(specIndex: number, valueIndex: number) {
  const spec = specs.value[specIndex]
  if (!spec) return
  const value = spec.values[valueIndex]
  if (value && isValueReferenced(value.key)) {
    proxy.$modal.msgWarning('规格值「' + (value.valueName || '未命名') + '」已被存在业务引用的SKU使用，不能删除')
    return
  }
  spec.values.splice(valueIndex, 1)
  recomputeSkus()
}

function loadCategoryOptions() {
  listProductCategoryOptions().then(response => {
    categoryOptions.value = proxy.handleTree(response.data || [], 'id')
  })
}

/** 加载商品详情（编辑）或初始化默认SKU（新增） */
function loadProduct() {
  const id = route.params.id as string | undefined
  if (!id) {
    recomputeSkus()
    return
  }
  pageLoading.value = true
  getProduct(id).then(response => {
    const detail: ProductDetailVo = response.data || {}
    form.id = detail.id
    form.categoryId = detail.categoryId
    form.spuCode = detail.spuCode || ''
    form.spuName = detail.spuName || ''
    form.subtitle = detail.subtitle || ''
    form.brandName = detail.brandName || ''
    form.originPlace = detail.originPlace || ''
    form.storageType = detail.storageType ?? 0
    form.storageDesc = detail.storageDesc || ''
    form.detailContent = prepareRichTextForAdmin(detail.detailContent || '')
    form.publishStatus = detail.publishStatus ?? 0
    form.isRecommend = detail.isRecommend ?? 0
    form.version = detail.version
    form.displayImages = (detail.displayImages || []).map(item => item.imageUrl).filter(Boolean).join(',')
    form.detailImages = (detail.detailImages || []).map(item => item.imageUrl).filter(Boolean).join(',')
    specs.value = (detail.specs || []).map(spec => ({
      key: 'spec_' + spec.id,
      id: spec.id,
      specName: spec.specName || '',
      values: (spec.values || []).map(value => ({
        key: String(value.id),
        id: value.id,
        valueName: value.valueName || ''
      }))
    }))
    const loadedRows: SkuRow[] = (detail.skus || []).map(sku => ({
      key: (sku.specValueIds || []).map(String).join('|'),
      id: sku.id,
      specValueKeys: (sku.specValueIds || []).map(String),
      specText: sku.specText || '默认',
      skuCode: sku.skuCode || '',
      skuName: sku.skuName || '',
      barcode: sku.barcode || '',
      unitName: sku.unitName || '份',
      salePrice: sku.salePriceCent !== undefined && sku.salePriceCent !== null ? Number(sku.salePriceCent) / 100 : undefined,
      marketPrice: sku.marketPriceCent !== undefined && sku.marketPriceCent !== null ? Number(sku.marketPriceCent) / 100 : undefined,
      netWeightG: sku.netWeightG,
      shelfLifeDays: sku.shelfLifeDays,
      status: sku.status ?? 1,
      imageUrl: sku.imageUrl || '',
      referenced: sku.referenced === true
    }))
    // 区分当前规格组合内可编辑SKU与历史SKU（历史SKU只读展示，不参与提交）
    const comboKeys = calcComboKeys()
    skuRows.value = loadedRows.filter(row => comboKeys.has(row.key))
    legacySkuRows.value = loadedRows.filter(row => !comboKeys.has(row.key))
    recomputeSkus()
    pageLoading.value = false
  }).catch(() => {
    pageLoading.value = false
  })
}

/** 组装提交数据（含前端基础校验） */
function buildPayload(): ProductSaveCommand | undefined {
  const validSpecs = specs.value.filter(spec => spec.specName.trim() || spec.values.length > 0)
  for (const spec of validSpecs) {
    if (!spec.specName.trim()) {
      proxy.$modal.msgWarning('规格名称不能为空')
      return undefined
    }
    if (!spec.values.length) {
      proxy.$modal.msgWarning('规格「' + spec.specName.trim() + '」至少需要一个规格值')
      return undefined
    }
  }
  if (calcComboCount() > MAX_COMBO_COUNT) {
    proxy.$modal.msgWarning('规格组合数量不能超过' + MAX_COMBO_COUNT + '个，请减少规格或规格值')
    return undefined
  }
  if (!skuRows.value.length) {
    proxy.$modal.msgWarning('至少需要维护一个SKU')
    return undefined
  }
  for (const row of skuRows.value) {
    const code = row.skuCode.trim()
    if (!code) {
      proxy.$modal.msgWarning('请填写SKU编码：' + row.specText)
      return undefined
    }
    if (!/^[A-Za-z0-9_-]+$/.test(code)) {
      proxy.$modal.msgWarning('SKU编码只能包含字母、数字、下划线和中划线：' + code)
      return undefined
    }
    if (!row.skuName.trim()) {
      proxy.$modal.msgWarning('请填写SKU名称：' + row.specText)
      return undefined
    }
    if (!row.unitName.trim()) {
      proxy.$modal.msgWarning('请填写SKU销售单位：' + row.specText)
      return undefined
    }
    if (row.salePrice === undefined || row.salePrice === null || Number.isNaN(Number(row.salePrice))) {
      proxy.$modal.msgWarning('请填写SKU售价：' + row.specText)
      return undefined
    }
    if (Number(row.salePrice) > MAX_PRICE_YUAN) {
      proxy.$modal.msgWarning('SKU售价不能超过' + MAX_PRICE_YUAN + '元：' + row.specText)
      return undefined
    }
    if (row.marketPrice !== undefined && row.marketPrice !== null && Number(row.marketPrice) > MAX_PRICE_YUAN) {
      proxy.$modal.msgWarning('SKU参考价不能超过' + MAX_PRICE_YUAN + '元：' + row.specText)
      return undefined
    }
  }
  const displayImages = splitUrls(form.displayImages)
  // 已上架商品编辑后仍需满足上架条件（与后端校验一致）
  if (form.publishStatus === 1) {
    if (!displayImages.length) {
      proxy.$modal.msgWarning('该商品已上架，至少需要保留一张商品展示图')
      return undefined
    }
    const enabledRows = skuRows.value.filter(row => row.status === 1)
    if (!enabledRows.length) {
      proxy.$modal.msgWarning('该商品已上架，至少需要保留一个启用中的SKU')
      return undefined
    }
    if (enabledRows.some(row => !row.salePrice || Number(row.salePrice) <= 0)) {
      proxy.$modal.msgWarning('该商品已上架，启用中的SKU售价必须大于0')
      return undefined
    }
  }
  return {
    id: form.id,
    version: form.version,
    categoryId: form.categoryId,
    spuCode: form.spuCode.trim(),
    spuName: form.spuName.trim(),
    subtitle: form.subtitle.trim(),
    brandName: form.brandName.trim(),
    originPlace: form.originPlace.trim(),
    storageType: form.storageType,
    storageDesc: form.storageDesc.trim(),
    detailContent: prepareRichTextForSave(form.detailContent),
    isRecommend: form.isRecommend,
    specs: validSpecs.map((spec, specIndex) => ({
      id: spec.id,
      specName: spec.specName.trim(),
      sortOrder: specIndex,
      values: spec.values.map((value, valueIndex) => ({
        id: value.id,
        clientKey: value.key,
        valueName: value.valueName.trim(),
        sortOrder: valueIndex
      }))
    })),
    skus: skuRows.value.map((row, index) => ({
      id: row.id,
      skuCode: row.skuCode.trim(),
      skuName: row.skuName.trim(),
      barcode: row.barcode.trim() || undefined,
      unitName: row.unitName.trim(),
      netWeightG: row.netWeightG ?? undefined,
      shelfLifeDays: row.shelfLifeDays ?? undefined,
      salePriceCent: toCent(row.salePrice),
      marketPriceCent: row.marketPrice === undefined || row.marketPrice === null ? undefined : toCent(row.marketPrice),
      status: row.status,
      sortOrder: index,
      specValueKeys: row.specValueKeys,
      imageUrl: row.imageUrl || undefined
    })),
    displayImages,
    detailImages: splitUrls(form.detailImages)
  }
}

function submitForm() {
  formRef.value.validate((valid: boolean) => {
    if (!valid) return
    const payload = buildPayload()
    if (!payload) return
    submitting.value = true
    const request = payload.id ? updateProduct(payload) : addProduct(payload)
    request.then(() => {
      submitting.value = false
      proxy.$modal.msgSuccess(payload.id ? '修改成功' : '新增成功')
      router.push('/dd/product')
    }).catch(() => {
      submitting.value = false
    })
  })
}

function handleBack() {
  router.push('/dd/product')
}

loadCategoryOptions()
loadProduct()
</script>

<style lang="scss">
.dd-product-edit-page {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
  padding-bottom: 64px;
}

.dd-product-edit-page .edit-section {
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 16px 20px 8px;
  margin-bottom: 12px;
}

.dd-product-edit-page .section-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
  margin-bottom: 16px;
}

.dd-product-edit-page .spec-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.dd-product-edit-page .tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-product-edit-page .inline-tip {
  margin-left: 12px;
}

.dd-product-edit-page .referenced-tag {
  margin-left: 4px;
}

.dd-product-edit-page .spec-list {
  margin-bottom: 12px;
}

.dd-product-edit-page .spec-item {
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 10px;
  background: var(--el-fill-color-lighter);
}

.dd-product-edit-page .spec-item-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.dd-product-edit-page .spec-values {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.dd-product-edit-page .sku-table {
  margin-bottom: 8px;
}

.dd-product-edit-page .sku-image-cell {
  display: flex;
  justify-content: center;
}

.dd-product-edit-page .sku-image-cell :deep(.el-upload--picture-card),
.dd-product-edit-page .sku-image-cell :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 64px;
  height: 64px;
}

.dd-product-edit-page .sku-image-cell :deep(.el-upload-list--picture-card .el-upload-list__item-actions) {
  font-size: 12px;
}

.dd-product-edit-page .legacy-skus {
  margin-top: 12px;
}

.dd-product-edit-page .legacy-tip {
  margin-bottom: 8px;
}

.dd-product-edit-page .edit-footer {
  position: sticky;
  bottom: 0;
  z-index: 10;
  display: flex;
  justify-content: center;
  gap: 12px;
  padding: 12px 0;
  background: var(--el-bg-color);
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>
