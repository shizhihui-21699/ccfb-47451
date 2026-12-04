<template>
  <div>
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover" class="stat-card" @click="card.path && $router.push(card.path)">
          <div class="stat">
            <el-icon :size="30" :color="card.color"><component :is="card.icon" /></el-icon>
            <div>
              <div class="num">{{ card.value }}</div>
              <div class="label">{{ card.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 16px">
      <template #header>
        <div class="card-header">
          <span>逾期未落地报告（待办）</span>
          <el-button link type="primary" @click="$router.push('/arrivals')">全部落地报告</el-button>
        </div>
      </template>
      <el-table :data="overdue" size="small" empty-text="暂无逾期，情况良好">
        <el-table-column prop="certNo" label="证明编号" min-width="200" />
        <el-table-column prop="animalCategory" label="动物种类" width="100" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="validFrom" label="出证时间" min-width="160">
          <template #default="{ row }">{{ fmt(row.validFrom) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push('/arrivals')">去报告</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { listApplications, listCerts, listIsolations, overdueList } from '../api'

const apps = ref([])
const certs = ref([])
const isolations = ref([])
const overdue = ref([])

const cards = computed(() => [
  { label: '申报总数', value: apps.value.length, icon: 'Document', color: '#409eff', path: '/applications' },
  { label: '检疫证明', value: certs.value.length, icon: 'Tickets', color: '#67c23a', path: '/certs' },
  { label: '隔离观察中', value: isolations.value.filter(i => i.status === 'ISOLATING').length,
    icon: 'Timer', color: '#e6a23c', path: '/isolations' },
  { label: '逾期未报告', value: overdue.value.length, icon: 'Warning', color: '#f56c6c', path: '/arrivals' }
])

function fmt(t) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}

onMounted(async () => {
  const [a, c, i, o] = await Promise.all([
    listApplications(), listCerts(), listIsolations(), overdueList()
  ])
  apps.value = a
  certs.value = c
  isolations.value = i
  overdue.value = o
})
</script>

<style scoped>
.stat-card { cursor: pointer; }
.stat { display: flex; align-items: center; gap: 14px; }
.num { font-size: 26px; font-weight: 700; color: #303133; }
.label { color: #909399; font-size: 13px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
