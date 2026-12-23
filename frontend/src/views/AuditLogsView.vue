<template>
  <div class="page-card">
    <div class="page-header">
      <div class="page-title">审计日志</div>
      <span style="color: #909399; font-size: 13px">记录设备、预约、用户、角色等关键操作</span>
    </div>

    <div class="search-bar">
      <el-input v-model="filters.keyword" placeholder="操作人 / 详情 / 对象类型" clearable style="width: 240px"
                @keyup.enter="search" />
      <el-select v-model="filters.action" placeholder="全部动作" clearable filterable style="width: 210px">
        <el-option v-for="action in actions" :key="action" :label="action" :value="action" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="createdAt" label="时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="username" label="操作人" width="120" />
      <el-table-column prop="action" label="动作" width="190">
        <template #default="{ row }"><span class="mono">{{ row.action }}</span></template>
      </el-table-column>
      <el-table-column prop="targetType" label="对象类型" width="120" />
      <el-table-column prop="targetId" label="对象 ID" width="90" />
      <el-table-column prop="detail" label="详情" min-width="260" show-overflow-tooltip />
    </el-table>

    <div class="table-footer">
      <el-pagination
        v-model:current-page="page.current"
        v-model:page-size="page.size"
        :total="page.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="load"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { RefreshLeft, Search } from '@element-plus/icons-vue'
import { auditApi } from '../api'

const actions = [
  'system:init',
  'user:create',
  'user:update',
  'user:delete',
  'user:status',
  'user:assign-role',
  'role:create',
  'role:update',
  'role:delete',
  'role:assign-permission',
  'asset:create',
  'asset:update',
  'asset:delete',
  'reservation:create',
  'reservation:update',
  'reservation:delete',
  'reservation:approve',
  'reservation:reject',
  'reservation:complete',
  'reservation:cancel'
]

const rows = ref([])
const loading = ref(false)
const filters = reactive({ keyword: '', action: '' })
const page = reactive({ current: 1, size: 10, total: 0 })

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

async function load() {
  loading.value = true
  try {
    const res = await auditApi.page({
      page: page.current,
      size: page.size,
      keyword: filters.keyword || undefined,
      action: filters.action || undefined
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
  filters.action = ''
  page.current = 1
  load()
}

onMounted(load)
</script>
