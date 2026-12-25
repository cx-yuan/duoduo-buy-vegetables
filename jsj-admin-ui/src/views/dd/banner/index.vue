<template>
  <div class="app-container dd-banner-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="标题" prop="title">
        <el-input
          v-model="queryParams.title"
          placeholder="请输入轮播图标题"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="跳转类型" prop="jumpType">
        <el-select v-model="queryParams.jumpType" placeholder="跳转类型" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_banner_jump_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 120px">
          <el-option
            v-for="dict in dd_common_status"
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
          @click="openAdd"
          v-hasPermi="['dd:banner:add']"
        >新增轮播图</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="bannerList" border>
      <el-table-column label="缩略图" width="120" align="center">
        <template #default="scope">
          <el-image
            v-if="scope.row.imageUrl"
            :src="resolveImageUrl(scope.row.imageUrl)"
            :preview-src-list="[resolveImageUrl(scope.row.imageUrl)]"
            preview-teleported
            fit="cover"
            class="banner-thumb"
          >
            <template #error>
              <div class="image-slot">加载失败</div>
            </template>
          </el-image>
          <span v-else class="image-slot-text">暂无图片</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
      <el-table-column label="跳转类型" width="110" align="center">
        <template #default="scope">
          <dict-tag :options="dd_banner_jump_type" :value="scope.row.jumpType" />
        </template>
      </el-table-column>
      <el-table-column label="跳转目标" min-width="180" show-overflow-tooltip>
        <template #default="scope">
          <template v-if="scope.row.jumpType === 0">
            <span class="sub-text">不跳转</span>
          </template>
          <template v-else>
            <span>{{ scope.row.targetName || '—' }}</span>
            <el-tag v-if="scope.row.targetValid === false" type="danger" size="small" class="invalid-tag">目标失效</el-tag>
          </template>
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.updateTime ? parseTime(scope.row.updateTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="openEdit(scope.row)" v-hasPermi="['dd:banner:edit']">编辑</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="danger"
            icon="CircleClose"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 0)"
            v-hasPermi="['dd:banner:status']"
          >停用</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="CircleCheck"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 1)"
            v-hasPermi="['dd:banner:status']"
          >启用</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['dd:banner:remove']">删除</el-button>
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

    <!-- 新增/编辑轮播图 -->
    <el-dialog
      :title="dialogMode === 'add' ? '新增轮播图' : '编辑轮播图'"
      v-model="dialogVisible"
      width="620px"
      append-to-body
      class="dd-banner-dialog"
    >
      <el-form ref="bannerFormRef" :model="form" label-width="90px" class="dialog-form">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" placeholder="请输入轮播图标题" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="图片" required>
          <div class="image-field">
            <image-upload v-model="form.imageUrl" :limit="1" :file-size="2" />
            <div class="tip">建议尺寸 750×360，支持 jpg/png，大小不超过 2MB；保存为相对访问路径。</div>
          </div>
        </el-form-item>
        <el-form-item label="跳转类型" required>
          <el-radio-group v-model="form.jumpType" @change="onJumpTypeChange">
            <el-radio
              v-for="dict in dd_banner_jump_type"
              :key="dict.value"
              :value="Number(dict.value)"
            >{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.jumpType === 1" label="跳转商品" required>
          <el-select
            v-model="form.targetId"
            placeholder="搜索并选择商品（仅已上架商品）"
            filterable
            remote
            reserve-keyword
            clearable
            :remote-method="searchProductOptions"
            :loading="productLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in productOptions"
              :key="item.id"
              :label="optionLabel(item)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.jumpType === 2" label="跳转分类" required>
          <el-select
            v-model="form.targetId"
            placeholder="请选择分类（仅启用分类）"
            filterable
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="item in categoryOptions"
              :key="item.id"
              :label="optionLabel(item)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序" required>
          <el-input-number v-model="form.sortOrder" :min="0" :max="999999" controls-position="right" style="width: 180px" />
          <span class="inline-tip">数值越小越靠前</span>
        </el-form-item>
        <el-form-item label="状态" required>
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in dd_common_status"
              :key="dict.value"
              :value="Number(dict.value)"
            >{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <div class="tip form-tip">
          启用轮播图时系统会校验跳转目标有效性：商品需已上架，分类需已启用且上级分类均启用；消费者端仅展示启用、未删除且跳转目标有效的轮播图。
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitForm">确 定</el-button>
          <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdBanner">
import {
  listBanner,
  getBanner,
  addBanner,
  updateBanner,
  changeBannerStatus,
  delBanner,
  listBannerProductOptions,
  listBannerCategoryOptions
} from '@/api/dd/banner'
import type {
  BannerListVo,
  BannerQueryParams,
  BannerTargetOptionVo
} from '@/types/api/dd/banner'

const { proxy } = getCurrentInstance()
const { dd_banner_jump_type, dd_common_status } = proxy.useDict('dd_banner_jump_type', 'dd_common_status')

const baseUrl = import.meta.env.VITE_APP_BASE_API

const bannerList = ref<BannerListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dialogVisible = ref<boolean>(false)
const dialogMode = ref<'add' | 'edit'>('add')
const submitting = ref<boolean>(false)
const changingId = ref<string>('')

const productOptions = ref<BannerTargetOptionVo[]>([])
const categoryOptions = ref<BannerTargetOptionVo[]>([])
const productLoading = ref<boolean>(false)
let categoryLoaded = false

const form = reactive({
  id: undefined as string | undefined,
  title: '',
  imageUrl: '',
  jumpType: 0,
  targetId: undefined as string | undefined,
  sortOrder: 0,
  status: 1
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    title: undefined,
    jumpType: undefined,
    status: undefined
  } as BannerQueryParams
})
const { queryParams } = toRefs(data)

function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

function optionLabel(item: BannerTargetOptionVo) {
  if (!item) return ''
  return item.code ? item.name + '（' + item.code + '）' : (item.name || '')
}

function getList() {
  loading.value = true
  listBanner(queryParams.value).then(response => {
    bannerList.value = response.rows || []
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

function searchProductOptions(keyword?: string, keep?: BannerTargetOptionVo) {
  productLoading.value = true
  listBannerProductOptions((keyword || '').trim()).then(response => {
    const options = response.data || []
    if (keep && keep.id && keep.name) {
      ensureCurrentOption(options, keep.id, keep.name)
    }
    productOptions.value = options
    productLoading.value = false
  }).catch(() => {
    productLoading.value = false
  })
}

function onJumpTypeChange() {
  form.targetId = undefined
  if (form.jumpType === 1) {
    searchProductOptions('')
  } else if (form.jumpType === 2) {
    loadCategoryOptions()
  }
}

function loadCategoryOptions() {
  if (categoryLoaded) return
  listBannerCategoryOptions().then(response => {
    categoryOptions.value = response.data || []
    categoryLoaded = true
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  })
}

function ensureCurrentOption(options: BannerTargetOptionVo[], id?: string, name?: string) {
  if (!id || !name) return
  if (!options.some(item => item.id === id)) {
    options.unshift({ id, name, code: '' })
  }
}

function resetForm() {
  form.id = undefined
  form.title = ''
  form.imageUrl = ''
  form.jumpType = 0
  form.targetId = undefined
  form.sortOrder = 0
  form.status = 1
}

function openAdd() {
  resetForm()
  dialogMode.value = 'add'
  dialogVisible.value = true
}

function openEdit(row: BannerListVo) {
  resetForm()
  dialogMode.value = 'edit'
  dialogVisible.value = true
  getBanner(row.id as string).then(response => {
    const detail = response.data || {}
    form.id = detail.id
    form.title = detail.title || ''
    form.imageUrl = detail.imageUrl || ''
    form.jumpType = detail.jumpType === undefined || detail.jumpType === null ? 0 : detail.jumpType
    form.targetId = detail.targetId || undefined
    form.sortOrder = detail.sortOrder ?? 0
    form.status = detail.status ?? 1
    if (form.jumpType === 1) {
      searchProductOptions('', { id: detail.targetId, name: detail.targetName })
    } else if (form.jumpType === 2) {
      listBannerCategoryOptions().then(res => {
        const options = res.data || []
        ensureCurrentOption(options, detail.targetId, detail.targetName)
        categoryOptions.value = options
        categoryLoaded = true
      }).catch(() => {
        // 请求异常已由全局拦截器提示
      })
    }
  }).catch(() => {
    dialogVisible.value = false
  })
}

function submitForm() {
  if (submitting.value) return
  const title = form.title.trim()
  if (!title) {
    proxy.$modal.msgWarning('请输入轮播图标题')
    return
  }
  if (!form.imageUrl) {
    proxy.$modal.msgWarning('请上传轮播图图片')
    return
  }
  if (form.jumpType === 1 || form.jumpType === 2) {
    if (!form.targetId) {
      proxy.$modal.msgWarning(form.jumpType === 1 ? '请选择跳转商品' : '请选择跳转分类')
      return
    }
  }
  if (form.sortOrder === undefined || form.sortOrder === null || form.sortOrder < 0 || form.sortOrder > 999999) {
    proxy.$modal.msgWarning('排序值需在0-999999之间')
    return
  }
  submitting.value = true
  const payload = {
    id: form.id,
    title,
    imageUrl: form.imageUrl,
    jumpType: form.jumpType,
    targetId: form.jumpType === 0 ? undefined : form.targetId,
    sortOrder: form.sortOrder,
    status: form.status
  }
  const request = dialogMode.value === 'add' ? addBanner(payload) : updateBanner(payload)
  request.then(() => {
    proxy.$modal.msgSuccess(dialogMode.value === 'add' ? '新增成功' : '修改成功')
    dialogVisible.value = false
    getList()
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    submitting.value = false
  })
}

function handleChangeStatus(row: BannerListVo, status: number) {
  if (changingId.value) return
  const actionText = status === 1 ? '启用' : '停用'
  const message = status === 1
    ? '是否确认启用轮播图"' + row.title + '"？启用时系统会校验跳转目标有效性（商品需已上架、分类需已启用）。'
    : '是否确认停用轮播图"' + row.title + '"？停用后消费者端将不再展示该轮播图。'
  proxy.$modal.confirm(message).then(() => {
    changingId.value = row.id as string
    return changeBannerStatus({ id: row.id, status })
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    changingId.value = ''
  })
}

function handleDelete(row: BannerListVo) {
  proxy.$modal.confirm('是否确认删除轮播图"' + row.title + '"？删除后消费者端将不再展示。').then(() => {
    return delBanner(row.id as string)
  }).then(() => {
    proxy.$modal.msgSuccess('删除成功')
    getList()
  }).catch(() => {
    // 取消或请求异常
  })
}

getList()
</script>

<style lang="scss">
.dd-banner-page,
.dd-banner-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-banner-page .banner-thumb {
  width: 88px;
  height: 52px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.dd-banner-page .image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  background-color: var(--el-fill-color-light);
}

.dd-banner-page .image-slot-text {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.dd-banner-page .sub-text {
  color: var(--el-text-color-secondary);
}

.dd-banner-page .invalid-tag {
  margin-left: 6px;
}

.dd-banner-dialog .dialog-form .image-field {
  display: flex;
  flex-direction: column;
}

.dd-banner-dialog .dialog-form .tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.dd-banner-dialog .dialog-form .form-tip {
  padding-left: 90px;
}

.dd-banner-dialog .dialog-form .inline-tip {
  margin-left: 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
