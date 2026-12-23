<template>
  <el-container style="height: 100%">
    <el-aside width="220px" class="aside">
      <div class="logo">RBAC 权限后台</div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#1f2d3d"
        text-color="#c0c4cc"
        active-text-color="#409eff"
        style="border-right: none"
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ currentTitle }}</div>
        <div class="header-right">
          <el-tag
            v-for="role in auth.roles"
            :key="role"
            type="warning"
            effect="plain"
            style="margin-right: 6px"
          >
            {{ roleLabel(role) }}
          </el-tag>
          <el-dropdown @command="onCommand">
            <span class="user-info">
              <el-icon><UserFilled /></el-icon>
              {{ auth.displayName }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="refresh">刷新我的权限</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main style="padding: 20px; background: #f5f7fa">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const menus = computed(() =>
  router
    .getRoutes()
    .filter((r) => r.meta?.permission && r.meta?.icon)
    .filter((r) => auth.has(r.meta.permission))
    .map((r) => ({ path: r.path, title: r.meta.title, icon: r.meta.icon }))
)

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta?.title || '工作台')

const roleLabels = {
  SUPER_ADMIN: '超级管理员',
  ASSET_ADMIN: '资产管理员',
  EMPLOYEE: '普通员工',
  AUDITOR: '审计员'
}

function roleLabel(code) {
  return roleLabels[code] || code
}

async function onCommand(command) {
  if (command === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
    return
  }
  if (command === 'refresh') {
    try {
      await auth.refreshMe()
      ElMessage.success('已刷新角色与权限')
    } catch (e) {
      // ignore
    }
  }
}

onMounted(async () => {
  try {
    await auth.refreshMe()
  } catch (e) {
    // 401 由拦截器处理
  }
})
</script>

<style scoped>
.aside {
  background: #1f2d3d;
  color: #fff;
  overflow-y: auto;
}

.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  font-size: 17px;
  font-weight: 600;
  color: #fff;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.header {
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #ebeef5;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: #303133;
  outline: none;
}
</style>
