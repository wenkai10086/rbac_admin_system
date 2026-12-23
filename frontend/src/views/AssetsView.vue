<template>
  <div class="page-card">
    <div class="page-header">
      <div class="page-title">设备管理</div>
      <el-button v-if="auth.has('asset:create')" type="primary" :icon="Plus" @click="openCreate">
        新增设备
      </el-button>
    </div>

    <div class="search-bar">
      <el-input v-model="filters.keyword" placeholder="编号 / 名称 / 分类" clearable style="width: 220px"
                @keyup.enter="search" />
      <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 150px">
        <el-option label="空闲可预约" value="AVAILABLE" />
        <el-option label="使用中" value="IN_USE" />
        <el-option label="维护中" value="MAINTENANCE" />
      </el-select>
      <el-select v-model="filters.category" placeholder="全部分类" clearable filterable allow-create
                 style="width: 160px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="code" label="设备编号" width="120" />
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="category" label="分类" width="110" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ownerName" label="归属人" width="120" />
      <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
      <el-table-column prop="createdAt" label="创建时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canEdit(row)" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="canEdit(row)" link type="danger" @click="remove(row)">删除</el-button>
          <span v-if="!canEdit(row)" style="color: #c0c4cc; font-size: 12px">仅本人可操作</span>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑设备' : '新增设备'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="设备编号" prop="code">
          <el-input v-model="form.code" placeholder="如 AST-006" />
        </el-form-item>
        <el-form-item label="设备名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" filterable allow-create style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="空闲可预约" value="AVAILABLE" />
            <el-option label="使用中" value="IN_USE" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import { assetApi } from '../api'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()
const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const categories = ['打印设备', '显示设备', '机房设备', '录音设备', '办公设备']

const filters = reactive({ keyword: '', status: '', category: '' })
const page = reactive({ current: 1, size: 10, total: 0 })

const form = reactive({ code: '', name: '', category: '办公设备', status: 'AVAILABLE', description: '' })

const rules = {
  code: [
    { required: true, message: '请输入设备编号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]{2,50}$/, message: '2-50 位字母、数字、下划线或中划线', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const statusMap = {
  AVAILABLE: { label: '空闲可预约', type: 'success' },
  IN_USE: { label: '使用中', type: 'warning' },
  MAINTENANCE: { label: '维护中', type: 'info' }
}

function statusLabel(status) {
  return statusMap[status]?.label || status
}

function statusType(status) {
  return statusMap[status]?.type || 'info'
}

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

function canEdit(row) {
  if (!auth.has('asset:update')) return false
  return row.ownerId === auth.user?.id || auth.has('asset:manage-all')
}

async function load() {
  loading.value = true
  try {
    const res = await assetApi.page({
      page: page.current,
      size: page.size,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      category: filters.category || undefined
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
  filters.category = ''
  page.current = 1
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { code: '', name: '', category: '办公设备', status: 'AVAILABLE', description: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    code: row.code,
    name: row.name,
    category: row.category,
    status: row.status,
    description: row.description || ''
  })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await assetApi.update(editingId.value, { ...form })
      ElMessage.success('已更新设备')
    } else {
      await assetApi.create({ ...form })
      ElMessage.success('已新增设备')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除设备「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await assetApi.remove(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(load)
</script>
