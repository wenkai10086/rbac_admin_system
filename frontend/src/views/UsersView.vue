<template>
  <div class="page-card">
    <div class="page-header">
      <div class="page-title">用户管理</div>
      <el-button v-if="auth.has('user:create')" type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
    </div>

    <div class="search-bar">
      <el-input v-model="filters.keyword" placeholder="用户名 / 昵称 / 邮箱" clearable style="width: 220px"
                @keyup.enter="search" />
      <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="启用" value="ENABLED" />
        <el-option label="禁用" value="DISABLED" />
      </el-select>
      <el-select v-model="filters.roleId" placeholder="全部角色" clearable style="width: 160px">
        <el-option v-for="role in roles" :key="role.id" :label="role.name" :value="role.id" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="130" />
      <el-table-column prop="nickname" label="昵称" width="130" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column label="角色" min-width="180">
        <template #default="{ row }">
          <el-tag v-for="role in row.roles" :key="role.id" effect="plain" style="margin: 2px 6px 2px 0">
            {{ role.name }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ENABLED' ? 'success' : 'danger'">
            {{ row.status === 'ENABLED' ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="270" fixed="right">
        <template #default="{ row }">
          <el-button v-if="auth.has('user:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="auth.has('user:assign-role') && row.id !== auth.user?.id" link type="primary"
                     @click="openAssign(row)">分配角色</el-button>
          <el-button v-if="auth.has('user:toggle-status') && row.id !== auth.user?.id" link
                     :type="row.status === 'ENABLED' ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 'ENABLED' ? '禁用' : '启用' }}
          </el-button>
          <el-button v-if="auth.has('user:delete') && row.id !== auth.user?.id" link type="danger"
                     @click="remove(row)">删除</el-button>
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

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑用户' : '新增用户'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item v-if="!editingId" label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="3-30 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item v-if="!editingId" label="角色" prop="roleIds">
          <el-select v-model="form.roleIds" multiple placeholder="默认分配普通员工" style="width: 100%">
            <el-option v-for="role in roles" :key="role.id" :label="role.name" :value="role.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="密码" :prop="editingId ? 'optionalPassword' : 'password'">
          <el-input v-model="form.password" type="password" show-password
                    :placeholder="editingId ? '留空表示不修改密码' : '6-32 位，需同时包含字母和数字'" />
        </el-form-item>
        <el-form-item v-if="editingId" label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio value="ENABLED">启用</el-radio>
            <el-radio value="DISABLED">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 分配角色 -->
    <el-dialog v-model="assignVisible" title="分配角色" width="460px">
      <el-form label-width="70px">
        <el-form-item label="用户">
          <span>{{ assignRow?.nickname }}（{{ assignRow?.username }}）</span>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="assignRoleIds" multiple style="width: 100%">
            <el-option v-for="role in roles" :key="role.id" :label="role.name" :value="role.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAssign">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import { roleApi, userApi } from '../api'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()

const rows = ref([])
const roles = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const assignVisible = ref(false)
const editingId = ref(null)
const assignRow = ref(null)
const assignRoleIds = ref([])
const formRef = ref()

const filters = reactive({ keyword: '', status: '', roleId: null })
const page = reactive({ current: 1, size: 10, total: 0 })
const form = reactive({
  username: '',
  email: '',
  nickname: '',
  password: '',
  status: 'ENABLED',
  roleIds: []
})

const passwordPattern = /^(?=.*[A-Za-z])(?=.*\d).{6,32}$/

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,30}$/, message: '3-30 位字母、数字或下划线', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { pattern: passwordPattern, message: '6-32 位，且同时包含字母和数字', trigger: 'blur' }
  ],
  optionalPassword: [
    {
      validator: (rule, value, callback) => {
        if (value && !passwordPattern.test(value)) {
          callback(new Error('6-32 位，且同时包含字母和数字'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

async function loadRoles() {
  try {
    const res = await roleApi.list()
    roles.value = res.data
  } catch (e) {
    // ignore
  }
}

async function load() {
  loading.value = true
  try {
    const res = await userApi.page({
      page: page.current,
      size: page.size,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      roleId: filters.roleId || undefined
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
  filters.roleId = null
  page.current = 1
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    username: '',
    email: '',
    nickname: '',
    password: '',
    status: 'ENABLED',
    roleIds: []
  })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    email: row.email,
    nickname: row.nickname,
    password: '',
    status: row.status,
    roleIds: []
  })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await userApi.update(editingId.value, {
        email: form.email,
        nickname: form.nickname,
        status: form.status,
        password: form.password || null
      })
      ElMessage.success('用户已更新')
    } else {
      await userApi.create({
        username: form.username,
        email: form.email,
        nickname: form.nickname,
        password: form.password,
        status: form.status,
        roleIds: form.roleIds
      })
      ElMessage.success('用户已创建')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

function openAssign(row) {
  assignRow.value = row
  assignRoleIds.value = row.roles.map((role) => role.id)
  assignVisible.value = true
}

async function submitAssign() {
  if (!assignRoleIds.value.length) {
    ElMessage.warning('请至少选择一个角色')
    return
  }
  saving.value = true
  try {
    await userApi.assignRoles(assignRow.value.id, assignRoleIds.value)
    ElMessage.success('角色已更新')
    assignVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const target = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await ElMessageBox.confirm(`确认${target === 'ENABLED' ? '启用' : '禁用'}用户「${row.username}」吗？`, '提示',
    { type: 'warning' })
  try {
    await userApi.updateStatus(row.id, target)
    ElMessage.success('状态已更新')
    load()
  } catch (e) {
    // ignore
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
  try {
    await userApi.remove(row.id)
    ElMessage.success('用户已删除')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(async () => {
  await Promise.all([loadRoles(), load()])
})
</script>
