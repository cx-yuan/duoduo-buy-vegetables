<template>
  <div class="app-container dd-category-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="分类名称" prop="categoryName">
        <el-input
          v-model="queryParams.categoryName"
          placeholder="请输入分类名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="分类状态" clearable style="width: 200px">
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
          @click="handleAdd()"
          v-hasPermi="['dd:category:add']"
        >新增分类</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="Sort"
          @click="toggleExpandAll"
        >展开/折叠</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="categoryList"
      row-key="id"
      :default-expand-all="isExpandAll"
      :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
    >
      <el-table-column prop="categoryName" label="分类名称" min-width="220" show-overflow-tooltip />
      <el-table-column prop="iconUrl" label="分类图标" width="96" align="center">
        <template #default="scope">
          <el-image
            v-if="scope.row.iconUrl"
            class="category-icon"
            :src="resolveIconUrl(scope.row.iconUrl)"
            :preview-src-list="[resolveIconUrl(scope.row.iconUrl)]"
            preview-teleported
            fit="cover"
          />
          <span v-else class="empty-icon">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="categoryCode" label="分类编码" width="160" show-overflow-tooltip />
      <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['dd:category:edit']"
          >修改</el-button>
          <el-button
            link
            type="primary"
            icon="Plus"
            @click="handleAdd(scope.row)"
            v-hasPermi="['dd:category:add']"
          >新增</el-button>
          <el-button
            link
            type="primary"
            :icon="scope.row.status === 1 ? 'CircleClose' : 'CircleCheck'"
            @click="handleChangeStatus(scope.row)"
            v-hasPermi="['dd:category:edit']"
          >{{ scope.row.status === 1 ? '停用' : '启用' }}</el-button>
          <el-button
            link
            type="danger"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['dd:category:remove']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/修改分类弹窗 -->
    <el-dialog :title="title" v-model="open" width="560px" append-to-body class="dd-category-dialog">
      <el-form ref="categoryRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="父分类" prop="parentId">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ value: 'id', label: 'categoryName', children: 'children' }"
            value-key="id"
            placeholder="请选择父分类"
            check-strictly
            :render-after-expand="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分类编码" prop="categoryCode">
          <el-input
            v-model="form.categoryCode"
            placeholder="请输入分类编码，如 FRESH"
            maxlength="64"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="分类名称" prop="categoryName">
          <el-input
            v-model="form.categoryName"
            placeholder="请输入分类名称"
            maxlength="64"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="分类图标" prop="iconUrl">
          <image-upload v-model="form.iconUrl" :limit="1" :is-show-tip="false" :file-size="2" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" controls-position="right" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in dd_common_status"
              :key="dict.value"
              :value="Number(dict.value)"
            >{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdCategory">
import {
  listCategory,
  listCategoryExcludeChild,
  getCategory,
  addCategory,
  updateCategory,
  changeCategoryStatus,
  delCategory
} from "@/api/dd/category"
import type { DdProductCategory, CategoryQueryParams } from '@/types/api/dd/category'

const { proxy } = getCurrentInstance()
const { dd_common_status } = proxy.useDict("dd_common_status")

const categoryList = ref<DdProductCategory[]>([])
const open = ref<boolean>(false)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const title = ref<string>("")
const parentOptions = ref<DdProductCategory[]>([])
const isExpandAll = ref<boolean>(true)
const refreshTable = ref<boolean>(true)
const baseUrl = import.meta.env.VITE_APP_BASE_API

const data = reactive({
  form: {} as DdProductCategory,
  queryParams: {
    categoryName: undefined,
    status: undefined
  } as CategoryQueryParams,
  rules: {
    parentId: [{ required: true, message: "父分类不能为空", trigger: "change" }],
    categoryCode: [
      { required: true, message: "分类编码不能为空", trigger: "blur" },
      { pattern: /^[A-Za-z0-9_-]+$/, message: "分类编码只能包含字母、数字、下划线和中划线", trigger: "blur" }
    ],
    categoryName: [{ required: true, message: "分类名称不能为空", trigger: "blur" }],
    sortOrder: [{ required: true, message: "排序不能为空", trigger: "blur" }],
    status: [{ required: true, message: "状态不能为空", trigger: "change" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 分类图标地址：后端保存相对访问路径，展示时拼接接口前缀 */
function resolveIconUrl(url?: string) {
  if (!url) return ""
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

/** 查询分类列表 */
function getList() {
  loading.value = true
  listCategory(queryParams.value).then(response => {
    categoryList.value = proxy.handleTree(response.data || [], "id")
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 组装父分类下拉树（根节点固定为“根分类（顶级）”） */
function buildParentOptions(list: DdProductCategory[]) {
  const tree = proxy.handleTree(list || [], "id")
  return [{ id: "0", categoryName: "根分类（顶级）", children: tree }] as DdProductCategory[]
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    parentId: "0",
    categoryCode: "",
    categoryName: "",
    iconUrl: "",
    sortOrder: 0,
    status: 1
  }
  proxy.resetForm("categoryRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 展开/折叠操作 */
function toggleExpandAll() {
  refreshTable.value = false
  isExpandAll.value = !isExpandAll.value
  nextTick(() => {
    refreshTable.value = true
  })
}

/** 新增分类（传入 row 时新增子分类） */
function handleAdd(row?: DdProductCategory) {
  reset()
  listCategory().then(response => {
    parentOptions.value = buildParentOptions(response.data || [])
    if (row && row.id) {
      form.value.parentId = row.id
    }
    open.value = true
    title.value = row && row.id ? "新增子分类" : "新增分类"
  })
}

/** 修改分类 */
function handleUpdate(row: DdProductCategory) {
  reset()
  listCategoryExcludeChild(row.id as string).then(response => {
    parentOptions.value = buildParentOptions(response.data || [])
  })
  getCategory(row.id as string).then(response => {
    const detail = response.data || {}
    form.value = {
      id: detail.id,
      parentId: detail.parentId || "0",
      categoryCode: detail.categoryCode,
      categoryName: detail.categoryName,
      iconUrl: detail.iconUrl || "",
      sortOrder: detail.sortOrder,
      status: detail.status
    }
    open.value = true
    title.value = "修改分类"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["categoryRef"].validate((valid: boolean) => {
    if (!valid) return
    const payload: DdProductCategory = {
      id: form.value.id,
      parentId: form.value.parentId,
      categoryCode: form.value.categoryCode,
      categoryName: form.value.categoryName,
      iconUrl: form.value.iconUrl,
      sortOrder: form.value.sortOrder,
      status: form.value.status
    }
    const request = payload.id ? updateCategory(payload) : addCategory(payload)
    request.then(() => {
      proxy.$modal.msgSuccess(payload.id ? "修改成功" : "新增成功")
      open.value = false
      getList()
    })
  })
}

/** 启用/停用分类 */
function handleChangeStatus(row: DdProductCategory) {
  const nextStatus = row.status === 1 ? 0 : 1
  const actionText = nextStatus === 1 ? "启用" : "停用"
  proxy.$modal.confirm('是否确认' + actionText + '分类"' + row.categoryName + '"?').then(() => {
    return changeCategoryStatus(row.id as string, nextStatus)
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + "成功")
    getList()
  }).catch(() => {})
}

/** 删除分类 */
function handleDelete(row: DdProductCategory) {
  proxy.$modal.confirm('是否确认删除分类"' + row.categoryName + '"?').then(() => {
    return delCategory(row.id as string)
  }).then(() => {
    proxy.$modal.msgSuccess("删除成功")
    getList()
  }).catch(() => {})
}

getList()
</script>

<style lang="scss">
/* 页面内使用绿色作为主要强调色，仅作用于商品分类页面及其弹窗，不影响后台整体主题 */
.dd-category-page,
.dd-category-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-category-page .category-icon {
  width: 40px;
  height: 40px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-light);
  vertical-align: middle;
}

.dd-category-page .empty-icon {
  color: var(--el-text-color-placeholder);
}
</style>
