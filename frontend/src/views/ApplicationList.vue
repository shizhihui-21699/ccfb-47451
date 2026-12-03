<template>
  <div class="page-container">
    <h2 class="page-title">检疫申报</h2>

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px" @change="load">
          <el-option v-for="(s, k) in APP_STATUS" :key="k" :label="s.label" :value="k" />
        </el-select>
        <el-input v-model="keyword" placeholder="申报号/养殖户/证明号/地区" clearable style="width: 260px"
          @keyup.enter="load" @clear="load" />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <div class="spacer" />
        <el-button type="primary" :icon="Plus" @click="router.push('/applications/new')"
          v-if="can('FARMER','VET','ADMIN')">新建申报</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe @row-click="(row) => router.push(`/applications/${row.id}`)"
        :row-style="{ cursor: 'pointer' }">
        <el-table-column prop="applyNo" label="申报号" width="150">
          <template #default="{ row }">
            <el-link type="primary" :underline="false">{{ row.applyNo }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="养殖户/场" min-width="150">
          <template #default="{ row }">
            <div>{{ row.farmerName }}</div>
            <div class="muted">{{ row.farmName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="动物" width="110">
          <template #default="{ row }">
            {{ animalLabel(row.animalType) }} · {{ row.animalCount }}{{ row.unit }}
            <div class="muted">{{ useLabel(row.useType) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="产地 → 目的地" min-width="220">
          <template #default="{ row }">
            <div>{{ row.originProvinceName }}{{ row.originRegionName }}</div>
            <div>↓ {{ row.destProvinceName }}{{ row.destRegionName }}
              <el-tag size="small" :type="row.originProvinceCode === row.destProvinceCode ? 'info' : 'danger'" effect="plain">
                {{ row.originProvinceCode === row.destProvinceCode ? '省内 B' : '跨省 A' }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="里程" width="80" prop="distanceKm">
          <template #default="{ row }">{{ row.distanceKm ?? '-' }} km</template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="APP_STATUS[row.status]?.type || 'info'">{{ APP_STATUS[row.status]?.label || row.status }}</el-tag>
            <div v-if="row.checkReport && !row.checkReport.passed && row.status==='ACCEPTED'" class="muted" style="color:#b42318">
              规则阻断 {{ blockCount(row) }} 项
            </div>
          </template>
        </el-table-column>
        <el-table-column label="申报时间" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="router.push(`/applications/${row.id}`)">详情/检疫</el-button>
            <el-button v-if="row.status==='SUBMITTED' && can('VET','ADMIN')" link type="success" size="small"
              @click.stop="doAccept(row)">受理</el-button>
            <el-button v-if="row.status==='INSPECTED' && can('VET','ADMIN')" link type="success" size="small"
              @click.stop="doIssue(row)">出证</el-button>
            <el-button v-if="row.status==='SUBMITTED' && can('FARMER','ADMIN')" link type="warning" size="small"
              @click.stop="doCancel(row)">撤销</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import http from '../api/http'
import { can } from '../store/auth'
import { APP_STATUS, animalLabel, useLabel, fmtDateTime } from '../utils/dict'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const status = ref('')
const keyword = ref('')

async function load() {
  loading.value = true
  try {
    list.value = await http.get('/applications', { params: { status: status.value || undefined, keyword: keyword.value || undefined } })
  } finally {
    loading.value = false
  }
}

function blockCount(row) {
  return (row.checkReport?.items || []).filter((i) => i.level === 'BLOCK').length
}

async function doAccept(row) {
  await ElMessageBox.confirm(`受理申报 ${row.applyNo}？受理后将安排官方兽医现场检疫。`, '受理确认', { type: 'info' })
  await http.post(`/applications/${row.id}/accept`)
  ElMessage.success('已受理')
  load()
}

async function doIssue(row) {
  await ElMessageBox.confirm(`对 ${row.applyNo} 出证？系统将再次实时校验全部规则。`, '出证确认', { type: 'warning' })
  const cert = await http.post(`/applications/${row.id}/issue`)
  ElMessage.success(`出证成功：${cert.certNo}`)
  router.push(`/certificates/${cert.id}`)
}

async function doCancel(row) {
  await ElMessageBox.confirm(`确定撤销申报 ${row.applyNo}？`, '撤销确认', { type: 'warning' })
  await http.post(`/applications/${row.id}/cancel`)
  ElMessage.success('已撤销')
  load()
}

onMounted(load)
</script>
