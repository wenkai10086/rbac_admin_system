<template>
  <div class="page-card">
    <div class="page-header">
      <div class="page-title">预约管理</div>
      <el-button v-if="auth.has('reservation:create')" type="primary" :icon="Plus" @click="openCreate">
        提交预约
      </el-button>
    </div>

    <div class="search-bar">
      <el-input v-model="filters.keyword" placeholder="用途 / 设备名称" clearable style="width: 220px"
                @keyup.enter="search" />
      <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 150px">
        <el-option v-for="(item, key) in statusMap" :key="key" :label="item.label" :value="key" />
      </el-select>
      <el-checkbox v-if="auth.has('reservation:manage-all')" v-model="filters.mineOnly" label="只看我的"
                   @change="search" />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="设备" min-width="150">
        <template #default="{ row }">
          <div>{{ row.assetName }}</div>
          <div class="mono" style="color: #909399">{{ row.assetCode }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="applicantName" label="申请人" width="110" />
      <el-table-column prop="purpose" label="用途" min-width="150" show-overflow-tooltip />
      <el-table-column label="时间段" width="320">
        <template #default="{ row }">
          <span class="mono">{{ formatTime(row.startTime) }} ~ {{ formatTime(row.endTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusMap[row.status]?.type">{{ statusMap[row.status]?.label || row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批信息" min-width="160">
        <template #default="{ row }">
          <div v-if="row.approverName">{{ row.approverName }}</div>
          <div v-if="row.approveRemark" style="color: #909399; font-size: 12px">{{ row.approveRemark }}</div>
          <span v-if="!row.approverName && !row.approveRemark" style="color: #c0c4cc">-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canApprove(row)" link type="success" @click="openApproval(row, 'approve')">
            通过
          </el-button>
          <el-button v-if="canReject(row)" link type="warning" @click="openApproval(row, 'reject')">
            驳回
          </el-button>
          <el-button v-if="canComplete(row)" link type="primary" @click="complete(row)">完成</el-button>
          <el-button v-if="canEdit(row)" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="canCancel(row)" link type="info" @click="cancel(row)">取消</el-button>
          <el-button v-if="canDelete(row)" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="table-footer">
      <el-pagination
        v-model:current-page="page.current"
        v-model:page-size="page.size"
        :total="page.total"
        :page-sizes="[5, 10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="load"
        @current-change="load"
      />
    </div>

    <!-- 提交 / 编辑预约 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '修改预约单' : '提交预约单'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="设备" prop="assetId">
          <el-select v-model="form.assetId" :disabled="!!editingId" filterable placeholder="请选择可预约设备"
                     style="width: 100%">
            <el-option v-for="asset in assetOptions" :key="asset.id"
                       :label="`${asset.name}（${asset.code}）`" :value="asset.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="用途" prop="purpose">
          <el-input v-model="form.purpose" type="textarea" :rows="2" maxlength="300" show-word-limit />
        </el-form-item>
        <el-form-item label="时间段" prop="range">
          <el-date-picker v-model="form.range" type="datetimerange" value-format="YYYY-MM-DDTHH:mm:ss"
                          start-placeholder="开始时间" end-placeholder="结束时间" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交</el-button>
      </template>
    </el-dialog>

    <!-- 审批备注 -->
    <el-dialog v-model="approvalVisible" :title="approvalAction === 'approve' ? '审批通过' : '审批驳回'"
               width="460px">
      <el-form label-width="70px">
        <el-form-item label="备注">
          <el-input v-model="approvalRemark" type="textarea" :rows="3" maxlength="300" show-word-limit
                    placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalVisible = false">取消</el-button>
        <el-button :type="approvalAction === 'approve' ? 'success' : 'warning'" :loading="saving"
                   @click="submitApproval">
          确认{{ approvalAction === 'approve' ? '通过' : '驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import { assetApi, reservationApi } from '../api'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()

const statusMap = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  COMPLETED: { label: '已完成', type: 'info' },
  CANCELLED: { label: '已取消', type: 'info' }
}

const rows = ref([])
const assetOptions = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const approvalVisible = ref(false)
const approvalAction = ref('approve')
const approvalRemark = ref('')
const approvalRow = ref(null)
const editingId = ref(null)
const formRef = ref()

const filters = reactive({ keyword: '', status: '', mineOnly: false })
const page = reactive({ current: 1, size: 10, total: 0 })
const form = reactive({ assetId: null, purpose: '', range: [] })

const rules = {
  assetId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  purpose: [{ required: true, message: '请填写预约用途', trigger: 'blur' }],
  range: [
    {
      validator: (rule, value, callback) => {
        if (!value || value.length !== 2) {
          callback(new Error('请选择开始与结束时间'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

function isOwner(row) {
  return row.applicantId === auth.user?.id
}

function canApprove(row) {
  return auth.has('reservation:approve') && row.status === 'PENDING'
}

function canReject(row) {
  return auth.has('reservation:reject') && row.status === 'PENDING'
}

function canComplete(row) {
  return auth.has('reservation:complete') && row.status === 'APPROVED'
}

function canEdit(row) {
  return (
    auth.has('reservation:update') &&
    row.status === 'PENDING' &&
    (isOwner(row) || auth.has('reservation:manage-all'))
  )
}

function canCancel(row) {
  return (
    auth.has('reservation:cancel') &&
    ['PENDING', 'APPROVED'].includes(row.status) &&
    (isOwner(row) || auth.has('reservation:manage-all'))
  )
}

function canDelete(row) {
  return (
    auth.has('reservation:delete') &&
    ['PENDING', 'REJECTED', 'CANCELLED'].includes(row.status) &&
    (isOwner(row) || auth.has('reservation:manage-all'))
  )
}

async function load() {
  loading.value = true
  try {
    const res = await reservationApi.page({
      page: page.current,
      size: page.size,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      mineOnly: filters.mineOnly
    })
    rows.value = res.data.records
    page.total = res.data.total
  } finally {
    loading.value = false
  }
}

function search() {
  page.current = 1
  load()
}

function reset() {
  filters.keyword = ''
  filters.status = ''
  filters.mineOnly = false
  page.current = 1
  load()
}

async function loadAssetOptions() {
  try {
    const res = await assetApi.options()
    assetOptions.value = res.data
  } catch (e) {
    // ignore
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { assetId: null, purpose: '', range: [] })
  loadAssetOptions()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    assetId: row.assetId,
    purpose: row.purpose,
    range: [row.startTime, row.endTime]
  })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      purpose: form.purpose,
      startTime: form.range[0],
      endTime: form.range[1]
    }
    if (editingId.value) {
      await reservationApi.update(editingId.value, payload)
      ElMessage.success('预约单已更新')
    } else {
      await reservationApi.create({ assetId: form.assetId, ...payload })
      ElMessage.success('预约已提交，等待审批')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

function openApproval(row, action) {
  approvalRow.value = row
  approvalAction.value = action
  approvalRemark.value = ''
  approvalVisible.value = true
}

async function submitApproval() {
  saving.value = true
  try {
    if (approvalAction.value === 'approve') {
      await reservationApi.approve(approvalRow.value.id, approvalRemark.value)
      ElMessage.success('已通过')
    } else {
      await reservationApi.reject(approvalRow.value.id, approvalRemark.value)
      ElMessage.success('已驳回')
    }
    approvalVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function complete(row) {
  await ElMessageBox.confirm('确认将预约单标记为「已完成」吗？', '提示', { type: 'warning' })
  try {
    await reservationApi.complete(row.id)
    ElMessage.success('已完成')
    load()
  } catch (e) {
    // ignore
  }
}

async function cancel(row) {
  await ElMessageBox.confirm('确认取消该预约吗？', '提示', { type: 'warning' })
  try {
    await reservationApi.cancel(row.id)
    ElMessage.success('已取消')
    load()
  } catch (e) {
    // ignore
  }
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该预约单吗？', '提示', { type: 'warning' })
  try {
    await reservationApi.remove(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(load)
</script>
