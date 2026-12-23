import { createRouter, createWebHashHistory } from 'vue-router'
import { useAuthStore } from '../store/auth'
import LoginView from '../views/LoginView.vue'
import LayoutView from '../views/LayoutView.vue'
import DashboardView from '../views/DashboardView.vue'
import AssetsView from '../views/AssetsView.vue'
import ReservationsView from '../views/ReservationsView.vue'
import UsersView from '../views/UsersView.vue'
import RolesView from '../views/RolesView.vue'
import AuditLogsView from '../views/AuditLogsView.vue'

const routes = [
  { path: '/login', name: 'login', component: LoginView, meta: { public: true, title: '登录' } },
  {
    path: '/',
    component: LayoutView,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: DashboardView, meta: { title: '工作台' } },
      {
        path: 'assets',
        name: 'assets',
        component: AssetsView,
        meta: { title: '设备管理', icon: 'Cpu', permission: 'asset:list' }
      },
      {
        path: 'reservations',
        name: 'reservations',
        component: ReservationsView,
        meta: { title: '预约管理', icon: 'Calendar', permission: 'reservation:list' }
      },
      {
        path: 'users',
        name: 'users',
        component: UsersView,
        meta: { title: '用户管理', icon: 'User', permission: 'user:list' }
      },
      {
        path: 'roles',
        name: 'roles',
        component: RolesView,
        meta: { title: '角色权限', icon: 'Lock', permission: 'role:list' }
      },
      {
        path: 'audit-logs',
        name: 'auditLogs',
        component: AuditLogsView,
        meta: { title: '审计日志', icon: 'Document', permission: 'audit:list' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    return auth.isLoggedIn && to.path === '/login' ? '/dashboard' : true
  }
  if (!auth.isLoggedIn) {
    return '/login'
  }
  if (to.meta.permission && !auth.has(to.meta.permission)) {
    return '/dashboard'
  }
  return true
})

export default router
