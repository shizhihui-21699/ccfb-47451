<template>
  <div class="page-container">
    <h2 class="page-title">检疫证明管理</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="load">
          <el-option v-for="(s, k) in CERT_STATUS" :key="k" :label="s.label" :value="k" />
        </el-select>
        <el-input v-model="keyword" placeholder="证明号/养殖户/车牌/目的地/申报号" clearable style="width: 300px"
          @keyup.enter="load" @clear="load" />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <div class="spacer" />
        <span class="muted">动物A 跨省调运 · 动物B 省内调运 · 拆分子证独立编号</span>
      </div>

      <el-table :data="list" v-loading="loading" stripe @row-click="(row) => router.push(`/certificates/${row.id}`)"
        :row-style="{ cursor: 'pointer' }">
        <el-table-column prop="certNo" label="证明编号" width="170">
          <template #default="{ row }">
            <el-link type="primary" :underline="false">{{ row.certNo }}</el-link>
            <el-tag size="small" :type="row.certType==='A' ? 'danger' : 'success'" effect="dark" style="margin-left:6px">
              {{ row.certType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="货主" min-width="140">
          <template #default="{ row }">{{ row.farmerName }}<div class="muted">{{ row.farmName }}</div></template>
        </el-table-column>
        <el-table-column label="动物" width="120">
          <template #default="{ row }">{{ animalLabel(row.animalType) }} {{ row.animalCount }}{{ row.unit }}<div class="muted">{{ useLabel(row.useType) }}</div></template>
        </el-table-column>
        <el-table-column label="路线" min-width="200">
          <template #default="{ row }">
            <div>{{ row.originProvinceName }}{{ row.originRegionName }}</div>
            <div>↓ {{ row.destProvinceName }}{{ row.destRegionName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="车辆" width="110">
          <template #default="{ row }">{{ row.vehiclePlate || '—' }}</template>
        </el-table-column>
        <el-table-column label="有效期" width="170">
          <template #default="{ row }">
            <div>{{ fmtDate(row.issuedAt) }} 起 {{ row.validityDays }} 天</div>
            <div class="muted">至 {{ fmtDateTime(row.validUntil) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="certDerivedStatus(row).type">{{ certDerivedStatus(row).label }}</el-tag>
            <div v-if="row.status==='PARTIAL_SPLIT'" class="muted">已拆 {{ row.splitOutCount }}/{{ row.animalCount }}</div>
            <div v-if="row.parentCertId" class="muted">分证 #{{ row.splitSeq }}</div>
          </template>
        </el-table-column>
        <el-table-column label="签发" width="140">
          <template #default="{ row }">{{ fmtDateTime(row.issuedAt) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import http from '../api/http'
import { CERT_STATUS, animalLabel, useLabel, fmtDate, fmtDateTime, certDerivedStatus } from '../utils/dict'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const status = ref('')
const keyword = ref('')

async function load() {
  loading.value = true
  try {
    list.value = await http.get('/certificates', { params: { status: status.value || undefined, keyword: keyword.value || undefined } })
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
