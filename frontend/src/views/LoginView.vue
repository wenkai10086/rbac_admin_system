<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-title">RBAC 权限管理后台</div>
      <div class="login-subtitle">设备预约 · 角色权限 · 审计日志</div>

      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" label-position="top"
                   @keyup.enter="submitLogin">
            <el-form-item label="用户名 / 邮箱" prop="account">
              <el-input v-model="loginForm.account" placeholder="请输入用户名或邮箱" clearable />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" />
            </el-form-item>
            <el-button type="primary" style="width: 100%" :loading="loading" @click="submitLogin">
              登 录
            </el-button>
          </el-form>
          <div class="account-tip" style="margin-top: 16px">
            演示账号：admin / admin123（超级管理员）<br />
            asset_admin / asset123（资产管理员）<br />
            employee / employee123（普通员工）<br />
            auditor / auditor123（审计员）
          </div>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-position="top">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="registerForm.username" placeholder="3-30 位字母、数字或下划线" clearable />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="registerForm.email" placeholder="用于登录与找回" clearable />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="registerForm.nickname" placeholder="选填" clearable />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="registerForm.password" type="password" show-password
                        placeholder="6-32 位，需同时包含字母和数字" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="registerForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-button type="primary" style="width: 100%" :loading="registering" @click="submitRegister">
              注 册
            </el-button>
            <div class="account-tip" style="margin-top: 16px">
              新用户默认分配「普通员工」角色（最低权限角色）。
            </div>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'
import { authApi } from '../api'

const router = useRouter()
const auth = useAuthStore()

const tab = ref('login')
const loading = ref(false)
const registering = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ account: 'admin', password: 'admin123' })
const registerForm = reactive({ username: '', email: '', nickname: '', password: '', confirmPassword: '' })

const loginRules = {
  account: [{ required: true, message: '请输入用户名或邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const passwordPattern = /^(?=.*[A-Za-z])(?=.*\d).{6,32}$/

const registerRules = {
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
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== registerForm.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

async function submitLogin() {
  await loginFormRef.value.validate()
  loading.value = true
  try {
    const data = await auth.login({ account: loginForm.account, password: loginForm.password })
    ElMessage.success(`欢迎回来，${data.user.nickname || data.user.username}`)
    router.push('/dashboard')
  } catch (e) {
    // 错误提示由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}

async function submitRegister() {
  await registerFormRef.value.validate()
  registering.value = true
  try {
    await authApi.register({
      username: registerForm.username,
      email: registerForm.email,
      nickname: registerForm.nickname,
      password: registerForm.password
    })
    ElMessage.success('注册成功，请使用新账号登录')
    loginForm.account = registerForm.username
    loginForm.password = ''
    tab.value = 'login'
    registerFormRef.value.resetFields()
  } catch (e) {
    // ignore
  } finally {
    registering.value = false
  }
}
</script>
