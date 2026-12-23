<template>
  <div class="page-card">
    <div class="page-header">
      <div class="page-title">角色与权限</div>
      <el-button v-if="auth.has('role:create')" type="primary" :icon="Plus" @click="openCreate">新增角色</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="code" label="角色编码" width="170">
        <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
      </el-table-column>
      <el-table-column prop="name" label="角色名称" width="140" />
      <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
      <el-table-column label="已分配权限" min-width="320">
        <template #default="{ row }">
          <el-tag size="small" type="info" effect="plain" style="margin: 2px 6px 2px 0">
            共 {{ row.permissions.length }} 项
          </el-tag>
          <el-tag v-for="p in row.permissions.slice(0, 6)" :key="p.id" size="small" effect="plain"
                  style="margin: 2px 6px 2px 0">
            {{ p.code }}
          </el-tag>
          <span v-if="row.permissions.length > 6" style="color: #909399; font-size: 12px">
            等 {{ row.permissions.length }} 项
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="auth.has('role:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="auth.has('role:assign-permission')" link type="success" @click="openPermissions(row)">
            分配权限
          </el-button>
          <el-button v-if="auth.has('role:delete')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-alert style="margin-top: 16px" type="warning" :closable="false" show-icon
              title="角色权限修改后立即生效：接口权限每次请求都从数据库读取，无需重新登录（刷新页面即可看到菜单变化）。" />

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑角色' : '新增角色'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色编码" prop="code">
          <el-input v-model="form.code" placeholder="如 ORDER_MANAGER" :disabled="editingCode === 'SUPER_ADMIN'" />
        </el-form-item>
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permissionVisible" :title="`分配权限 - ${currentRole?.name || ''}`" width="720px">
      <div style="max-height: 480px; overflow-y: auto; padding-right: 8px">
        <div v-for="group in permissionGroups" :key="group.name" style="margin-bottom: 18px">
          <div style="display: flex; align-items: center; gap: 10px; margin-bottom: 8px">
            <strong>{{ group.name }}</strong>
            <el-button link type="primary" size="small" @click="checkGroup(group)">全选本组</el-button>
            <el-button link type="info" size="small" @click="uncheckGroup(group)">取消本组</el-button>
          </div>
          <el-checkbox-group v-model="checkedPermissionIds">
            <el-checkbox v-for="p in group.items" :key="p.id" :value="p.id" style="width: 220px">
              {{ p.name }}
              <span class="mono" style="color: #909399">{{ p.code }}</span>
            </el-checkbox>
          </el-checkbox-group>
        </div>
      </div>
      <template #footer>
        <span style="float: left; color: #909399; font-size: 12px; line-height: 32px">
          已选择 {{ checkedPermissionIds.length }} / {{ allPermissions.length }} 项
        </span>
        <el-button @click="permissionVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { permissionApi, roleApi } from '../api'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()

const rows = ref([])
const allPermissions = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const permissionVisible = ref(false)
const editingId = ref(null)
const editingCode = ref('')
const currentRole = ref(null)
const checkedPermissionIds = ref([])
const formRef = ref()

const form = reactive({ code: '', name: '', description: '' })

const rules = {
  code: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]{1,29}$/, message: '大写字母开头，可含数字与下划线，2-30 位', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
}

const permissionGroups = computed(() => {
  const map = new Map()
  for (const permission of allPermissions.value) {
    if (!map.has(permission.groupName)) {
      map.set(permission.groupName, [])
    }
    map.get(permission.groupName).push(permission)
  }
  return Array.from(map.entries()).map(([name, items]) => ({ name, items }))
})

async function load() {
  loading.value = true
  try {
    const res = await roleApi.list()
    rows.value = res.data
  } finally {
    loading.value = false
  }
}

async function loadPermissions() {
  try {
    const res = await permissionApi.list()
    allPermissions.value = res.data
  } catch (e) {
    // ignore
  }
}

function openCreate() {
  editingId.value = null
  editingCode.value = ''
  Object.assign(form, { code: '', name: '', description: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  editingCode.value = row.code
  Object.assign(form, { code: row.code, name: row.name, description: row.description || '' })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await roleApi.update(editingId.value, { ...form })
      ElMessage.success('角色已更新')
    } else {
      await roleApi.create({ ...form })
      ElMessage.success('角色已创建')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

function openPermissions(row) {
  currentRole.value = row
  checkedPermissionIds.value = row.permissions.map((p) => p.id)
  if (!allPermissions.value.length) {
    loadPermissions()
  }
  permissionVisible.value = true
}

function checkGroup(group) {
  const ids = new Set(checkedPermissionIds.value)
  group.items.forEach((p) => ids.add(p.id))
  checkedPermissionIds.value = Array.from(ids)
}

function uncheckGroup(group) {
  const ids = new Set(checkedPermissionIds.value)
  group.items.forEach((p) => ids.delete(p.id))
  checkedPermissionIds.value = Array.from(ids)
}

async function submitPermissions() {
  saving.value = true
  try {
    await roleApi.assignPermissions(currentRole.value.id, checkedPermissionIds.value)
    ElMessage.success('权限已更新，该角色用户下次请求即按新权限校验')
    permissionVisible.value = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除角色「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await roleApi.remove(row.id)
    ElMessage.success('角色已删除')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(async () => {
  await Promise.all([load(), loadPermissions()])
})
</script>
