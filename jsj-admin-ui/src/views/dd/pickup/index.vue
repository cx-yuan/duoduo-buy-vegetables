<template>
  <div class="app-container dd-pickup-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="96px">
      <el-form-item label="自提点名称" prop="pointName">
        <el-input v-model="queryParams.pointName" placeholder="请输入自提点名称" clearable style="width: 170px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="自提点编码" prop="pointCode">
        <el-input v-model="queryParams.pointCode" placeholder="请输入自提点编码" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="所属地区" prop="regionKeyword">
        <el-input v-model="queryParams.regionKeyword" placeholder="省/市/区县" clearable style="width: 150px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="负责人" prop="leaderId">
        <el-select v-model="queryParams.leaderId" placeholder="请选择负责人" clearable filterable style="width: 180px">
          <el-option v-for="item in leaderOptions" :key="item.id" :label="leaderOptionLabel(item)" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 110px">
          <el-option v-for="dict in dd_common_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="openAdd" v-hasPermi="['dd:pickupPoint:add']">新增自提点</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="pickupList" border>
      <el-table-column prop="pointCode" label="编码" width="130" show-overflow-tooltip />
      <el-table-column prop="pointName" label="自提点名称" min-width="150" show-overflow-tooltip />
      <el-table-column prop="fullAddress" label="完整地址" min-width="220" show-overflow-tooltip />
      <el-table-column label="团长" width="140" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.leaderName || '—' }}</span>
          <span v-if="scope.row.leaderUserName" class="sub-text">（{{ scope.row.leaderUserName }}）</span>
        </template>
      </el-table-column>
      <el-table-column prop="contactName" label="联系人" width="90" show-overflow-tooltip />
      <el-table-column prop="contactPhone" label="联系电话" width="120" align="center" />
      <el-table-column prop="businessHours" label="营业时间" width="130" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.businessHours || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleDetail(scope.row)" v-hasPermi="['dd:pickupPoint:query']">详情</el-button>
          <el-button link type="primary" icon="Edit" @click="openEdit(scope.row)" v-hasPermi="['dd:pickupPoint:edit']">编辑</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="danger"
            icon="CircleClose"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 0)"
            v-hasPermi="['dd:pickupPoint:status']"
          >停用</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="CircleCheck"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 1)"
            v-hasPermi="['dd:pickupPoint:status']"
          >启用</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 新增/编辑自提点 -->
    <el-dialog :title="dialogMode === 'add' ? '新增自提点' : '编辑自提点'" v-model="dialogVisible" width="680px" append-to-body class="dd-pickup-dialog">
      <el-form ref="pickupFormRef" :model="form" label-width="96px" class="dialog-form">
        <div class="form-group-title">基础信息</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="自提点编码" required>
              <el-input v-model="form.pointCode" placeholder="字母、数字、下划线、中划线" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="自提点名称" required>
              <el-input v-model="form.pointName" placeholder="请输入自提点名称" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="省份" required>
              <el-input v-model="form.province" placeholder="如 广东省" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="城市" required>
              <el-input v-model="form.city" placeholder="如 深圳市" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="区县" required>
              <el-input v-model="form.district" placeholder="如 南山区" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="详细地址" required>
              <el-input v-model="form.address" placeholder="请输入详细地址" maxlength="255" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-group-title">负责人及联系方式</div>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="负责人" required>
              <el-select v-model="form.leaderId" placeholder="请选择团长" filterable style="width: 100%">
                <el-option v-for="item in leaderOptions" :key="item.id" :label="leaderOptionLabel(item)" :value="item.id" />
              </el-select>
              <div class="tip">负责人通过真实团长数据选择；新增、启用或变更负责人时要求团长及后台账号有效；存在未完成订单时不允许变更负责人，也不允许修改省、市、区及详细提货地址</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系人" required>
              <el-input v-model="form.contactName" placeholder="请输入联系人" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话" required>
              <el-input v-model="form.contactPhone" placeholder="请输入联系电话" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="营业时间">
              <el-input v-model="form.businessHours" placeholder="如 07:00-21:00" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="dialogMode === 'edit'">
            <el-form-item label="当前状态">
              <dict-tag :options="dd_common_status" :value="form.status" />
              <span class="tip inline-tip">启停请通过列表中的启用/停用操作</span>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitForm">确 定</el-button>
          <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 自提点详情 -->
    <el-dialog title="自提点详情" v-model="detailOpen" width="760px" append-to-body class="dd-pickup-dialog">
      <div v-loading="detailLoading" class="detail-body">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="自提点编码">{{ detail.pointCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点名称">{{ detail.pointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="负责人">
            {{ detail.leaderName || '—' }}<span v-if="detail.leaderUserName">（{{ detail.leaderUserName }}）</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <dict-tag :options="dd_common_status" :value="detail.status" />
          </el-descriptions-item>
          <el-descriptions-item label="完整地址" :span="2">{{ detail.fullAddress || '—' }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.contactName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detail.contactPhone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="营业时间">{{ detail.businessHours || '—' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ detail.updateTime ? parseTime(detail.updateTime) : '—' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdPickupPoint">
import {
  listPickupPoint,
  listPickupPointLeaderOptions,
  getPickupPoint,
  addPickupPoint,
  updatePickupPoint,
  changePickupPointStatus
} from '@/api/dd/pickup'
import type { PickupPointListVo, PickupPointQueryParams } from '@/types/api/dd/pickup'
import type { LeaderOptionVo } from '@/types/api/dd/leader'

const { proxy } = getCurrentInstance()
const { dd_common_status } = proxy.useDict('dd_common_status')

const pickupList = ref<PickupPointListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const leaderOptions = ref<LeaderOptionVo[]>([])
const dialogVisible = ref<boolean>(false)
const dialogMode = ref<'add' | 'edit'>('add')
const submitting = ref<boolean>(false)
const changingId = ref<string>('')
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<PickupPointListVo>({})

const form = reactive({
  id: undefined as string | undefined,
  pointCode: '',
  pointName: '',
  province: '',
  city: '',
  district: '',
  address: '',
  leaderId: undefined as string | undefined,
  contactName: '',
  contactPhone: '',
  businessHours: '',
  status: 1
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    pointName: undefined,
    pointCode: undefined,
    regionKeyword: undefined,
    leaderId: undefined,
    status: undefined
  } as PickupPointQueryParams
})
const { queryParams } = toRefs(data)

const phonePattern = /^1[3-9]\d{9}$/
const codePattern = /^[A-Za-z0-9_-]+$/

function leaderOptionLabel(item: LeaderOptionVo) {
  const base = (item.leaderName || '') + (item.userName ? '（' + item.userName + '）' : '')
  return item.status === 1 ? base : base + ' [已停用]'
}

function getLeaderOptions() {
  listPickupPointLeaderOptions().then(response => {
    leaderOptions.value = response.data || []
  })
}

function getList() {
  loading.value = true
  listPickupPoint(queryParams.value).then(response => {
    pickupList.value = response.rows || []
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

function resetForm() {
  form.id = undefined
  form.pointCode = ''
  form.pointName = ''
  form.province = ''
  form.city = ''
  form.district = ''
  form.address = ''
  form.leaderId = undefined
  form.contactName = ''
  form.contactPhone = ''
  form.businessHours = ''
  form.status = 1
}

function openAdd() {
  resetForm()
  dialogMode.value = 'add'
  dialogVisible.value = true
  if (!leaderOptions.value.length) getLeaderOptions()
}

function openEdit(row: PickupPointListVo) {
  resetForm()
  form.id = row.id
  form.pointCode = row.pointCode || ''
  form.pointName = row.pointName || ''
  form.province = row.province || ''
  form.city = row.city || ''
  form.district = row.district || ''
  form.address = row.address || ''
  form.leaderId = row.leaderId
  form.contactName = row.contactName || ''
  form.contactPhone = row.contactPhone || ''
  form.businessHours = row.businessHours || ''
  form.status = row.status ?? 1
  dialogMode.value = 'edit'
  dialogVisible.value = true
  if (!leaderOptions.value.length) getLeaderOptions()
}

function submitForm() {
  if (submitting.value) return
  const pointCode = form.pointCode.trim()
  const pointName = form.pointName.trim()
  const province = form.province.trim()
  const city = form.city.trim()
  const district = form.district.trim()
  const address = form.address.trim()
  const contactName = form.contactName.trim()
  const contactPhone = form.contactPhone.trim()
  if (!pointCode || !codePattern.test(pointCode)) {
    proxy.$modal.msgWarning('自提点编码不能为空，且只能包含字母、数字、下划线和中划线')
    return
  }
  if (!pointName) {
    proxy.$modal.msgWarning('请输入自提点名称')
    return
  }
  if (!province || !city || !district) {
    proxy.$modal.msgWarning('请填写完整的省、市、区县')
    return
  }
  if (!address) {
    proxy.$modal.msgWarning('请输入详细地址')
    return
  }
  if (!form.leaderId) {
    proxy.$modal.msgWarning('请选择负责人')
    return
  }
  if (!contactName) {
    proxy.$modal.msgWarning('请输入联系人')
    return
  }
  if (!phonePattern.test(contactPhone)) {
    proxy.$modal.msgWarning('请输入正确的联系电话')
    return
  }
  submitting.value = true
  const payload = {
    id: form.id,
    pointCode,
    pointName,
    province,
    city,
    district,
    address,
    leaderId: form.leaderId,
    contactName,
    contactPhone,
    businessHours: form.businessHours.trim()
  }
  const request = dialogMode.value === 'add' ? addPickupPoint(payload) : updatePickupPoint(payload)
  request.then(() => {
    proxy.$modal.msgSuccess(dialogMode.value === 'add' ? '新增成功' : '编辑成功')
    dialogVisible.value = false
    getList()
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    submitting.value = false
  })
}

function handleDetail(row: PickupPointListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getPickupPoint(row.id as string).then(response => {
    detail.value = response.data || {}
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

function handleChangeStatus(row: PickupPointListVo, status: number) {
  if (changingId.value) return
  const actionText = status === 1 ? '启用' : '停用'
  const message = status === 1
    ? '是否确认启用自提点"' + row.pointName + '"？启用前将校验关联团长及后台账号有效。'
    : '是否确认停用自提点"' + row.pointName + '"？停用后不可被消费者选择或用于新订单，已有订单继续履约，历史数据保留。'
  proxy.$modal.confirm(message).then(() => {
    changingId.value = row.id as string
    return changePickupPointStatus({ id: row.id, status })
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    changingId.value = ''
  })
}

getLeaderOptions()
getList()
</script>

<style lang="scss">
.dd-pickup-page,
.dd-pickup-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-pickup-page .sub-text {
  color: var(--el-text-color-secondary);
}

.dd-pickup-dialog .detail-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dd-pickup-dialog .form-group-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
  margin: 4px 0 14px;
}

.dd-pickup-dialog .dialog-form .tip {
  width: 100%;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  margin-top: 4px;
}

.dd-pickup-dialog .dialog-form .inline-tip {
  width: auto;
  margin-top: 0;
  margin-left: 10px;
}
</style>
