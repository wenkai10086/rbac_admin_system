<template>
  <div>
    <div class="page-card" style="margin-bottom: 16px">
      <div class="page-header" style="margin-bottom: 8px">
        <div class="page-title">
          你好，{{ auth.displayName }}
          <span style="font-size: 13px; color: #909399; font-weight: 400; margin-left: 8px">
            以下角色与权限均来自后端接口 <span class="mono">GET /api/auth/me</span>
          </span>
        </div>
        <el-button :icon="Refresh" circle @click="reload" />
      </div>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="用户 ID">{{ user?.id }}</el-descriptions-item>
        <el-descriptions-item label="用户名">{{ user?.username }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ user?.email }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag v-for="role in auth.roles" :key="role" type="warning" effect="plain" style="margin-right: 6px">
            {{ roleLabel(role) }}（{{ role }}）
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="权限数量">{{ auth.permissions.length }}</el-descriptions-item>
        <el-descriptions-item label="数据范围">
          <span v-if="auth.has('reservation:manage-all')">全部数据</span>
          <span v-else>仅本人数据</span>
        </el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <div class="page-header">
        <div class="page-title">我的权限清单（按模块分组）</div>
      </div>
      <div v-for="group in groups" :key="group.name" style="margin-bottom: 16px">
        <div style="font-weight: 600; margin-bottom: 8px">{{ group.name }}</div>
        <el-tag v-for="code in group.codes" :key="code" class="perm-tag" type="info" effect="plain">
          {{ code }}
        </el-tag>
        <span v-if="group.codes.length === 0" style="color: #c0c4cc; font-size: 13px">无</span>
      </div>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="演示说明"
        description="管理员在「角色权限」中调整某个角色的权限后，该角色用户刷新页面（或重新请求接口）即按新权限生效；所有权限校验都在后端完成，直接调用接口同样会被拦截（403）。"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()
const user = computed(() => auth.user)

const roleLabels = {
  SUPER_ADMIN: '超级管理员',
  ASSET_ADMIN: '资产管理员',
  EMPLOYEE: '普通员工',
  AUDITOR: '审计员'
}

function roleLabel(code) {
  return roleLabels[code] || code
}

const groupDefs = [
  { name: '用户管理', prefix: 'user:' },
  { name: '角色与权限管理', prefix: 'role:' },
  { name: '角色与权限管理', prefix: 'permission:' },
  { name: '设备管理', prefix: 'asset:' },
  { name: '预约管理', prefix: 'reservation:' },
  { name: '审计日志', prefix: 'audit:' }
]

const groups = computed(() => {
  const result = []
  for (const def of groupDefs) {
    const codes = auth.permissions.filter((p) => p.startsWith(def.prefix))
    const existing = result.find((g) => g.name === def.name)
    if (existing) {
      existing.codes.push(...codes)
    } else {
      result.push({ name: def.name, codes: [...codes] })
    }
  }
  return result
})

async function reload() {
  try {
    await auth.refreshMe()
    ElMessage.success('权限已刷新')
  } catch (e) {
    // ignore
  }
}
</script>
