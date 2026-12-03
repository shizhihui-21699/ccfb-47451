<template>
  <div class="page-container">
    <h2 class="page-title">落地隔离观察台账</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="filter" @change="load">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="OBSERVING">观察中</el-radio-button>
          <el-radio-button value="RELEASED">已解除</el-radio-button>
        </el-radio-group>
        <div class="spacer" />
        <span class="muted">跨省种用/乳用隔离 45 天、继续饲养 14 天、屠宰直接进场</span>
      </div>
      <el-table :data="filtered" v-loading="loading" stripe>
        <el-table-column prop="certNo" label="证明编号" width="170">
          <template #default="{ row }">
            <el-link type="primary" @click="router.push(`/certificates/${row.certId}`)">{{ row.certNo }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="动物" width="120">
          <template #default="{ row }">{{ animalLabel(row.animalType) }} {{ row.animalCount }}{{ unit(row) }}<div class="muted">{{ useLabel(row.useType) }}</div></template>
        </el-table-column>
        <el-table-column prop="destName" label="目的地" min-width="160" />
        <el-table-column prop="isolationSite" label="隔离场点" min-width="170" show-overflow-tooltip />
        <el-table-column label="观察周期" width="200">
          <template #default="{ row }">{{ fmtDate(row.startDate) }} → {{ fmtDate(row.endDate) }}（{{ row.requiredDays }}天）</template>
        </el-table-column>
        <el-table-column label="剩余/状态" width="130">
          <template #default="{ row }">
            <el-tag :type="OBS_STATUS[row.status]?.type" size="small">{{ OBS_STATUS[row.status]?.label }}</el-tag>
            <div v-if="row.status==='OBSERVING'" class="muted" :style="{color: remain(row)<=3?'#b42318':''}">
              剩 {{ remain(row) }} 天
            </div>
            <div v-else class="muted">{{ fmtDate(row.releasedAt) }} 解除</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">检查记录</el-button>
            <el-button v-if="row.status==='OBSERVING' && can('RECEIVER','VET','ADMIN')" link type="success" size="small" @click="doRelease(row)">解除隔离</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailVisible" title="隔离观察检查记录" width="720px">
      <div v-if="current">
        <el-descriptions :column="2" border size="small" style="margin-bottom:12px">
          <el-descriptions-item label="证明号">{{ current.observation.certNo }}</el-descriptions-item>
          <el-descriptions-item label="隔离场点">{{ current.observation.isolationSite }}</el-descriptions-item>
          <el-descriptions-item label="周期">{{ current.observation.startDate }} ~ {{ current.observation.endDate }}（{{ current.observation.requiredDays }}天）</el-descriptions-item>
          <el-descriptions-item label="状态">{{ OBS_STATUS[current.observation.status]?.label }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">健康检查记录</el-divider>
        <el-timeline>
          <el-timeline-item v-for="l in current.logs" :key="l.id" :timestamp="`${l.checkDate} · ${l.inspectorName || ''}`"
            :type="l.healthStatus==='NORMAL' ? 'success' : 'danger'">
            <el-tag :type="l.healthStatus==='NORMAL' ? 'success' : 'danger'" size="small">
              {{ l.healthStatus==='NORMAL' ? '正常' : '异常' }}
            </el-tag>
            <span v-if="l.temperature"> 体温 {{ l.temperature }}℃</span>
            <div class="muted">{{ l.note }}</div>
          </el-timeline-item>
          <div v-if="!current.logs?.length" class="muted">暂无检查记录</div>
        </el-timeline>

        <el-divider content-position="left">新增检查</el-divider>
        <el-form :model="logForm" label-width="84px" inline>
          <el-form-item label="日期">
            <el-date-picker v-model="logForm.checkDate" type="date" value-format="YYYY-MM-DD" style="width:150px" />
          </el-form-item>
          <el-form-item label="状况">
            <el-select v-model="logForm.healthStatus" style="width:110px">
              <el-option label="正常" value="NORMAL" /><el-option label="异常" value="ABNORMAL" />
            </el-select>
          </el-form-item>
          <el-form-item label="体温">
            <el-input-number v-model="logForm.temperature" :min="30" :max="45" :step="0.1" :precision="1" style="width:120px" />
          </el-form-item>
          <el-form-item label="记录">
            <el-input v-model="logForm.note" placeholder="巡查情况" style="width:260px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="logSaving" @click="addLog">添加记录</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { animalLabel, useLabel, fmtDate, OBS_STATUS } from '../utils/dict'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const filter = ref('')
const detailVisible = ref(false)
const current = ref(null)
const logSaving = ref(false)
const logForm = reactive({ checkDate: new Date().toISOString().slice(0, 10), healthStatus: 'NORMAL', temperature: 38.5, note: '' })

const filtered = computed(() => filter.value ? list.value.filter((o) => o.status === filter.value) : list.value)

function unit(row) { return row.animalType === 'PIG' || row.animalType === 'CATTLE' ? '头' : '只' }
function remain(row) {
  return Math.ceil((new Date(row.endDate) - new Date(new Date().toDateString())) / 86400000)
}

async function load() {
  loading.value = true
  try { list.value = await http.get('/observations') } finally { loading.value = false }
}

async function openDetail(row) {
  current.value = await http.get(`/observations/${row.id}`)
  Object.assign(logForm, { checkDate: new Date().toISOString().slice(0, 10), healthStatus: 'NORMAL', temperature: 38.5, note: '' })
  detailVisible.value = true
}

async function addLog() {
  if (!logForm.checkDate) return ElMessage.warning('请选择检查日期')
  logSaving.value = true
  try {
    await http.post(`/observations/${current.value.observation.id}/logs`, { ...logForm })
    ElMessage.success('检查记录已添加')
    current.value = await http.get(`/observations/${current.value.observation.id}`)
    logForm.note = ''
  } finally { logSaving.value = false }
}

async function doRelease(row) {
  const { value } = await ElMessageBox.prompt('隔离期满且检查合格后解除隔离，可填写解除说明：', '解除隔离', {
    confirmButtonText: '确认解除', type: 'success', inputValue: '隔离期满，临床检查无异常，同意解除隔离。'
  })
  await http.post(`/observations/${row.id}/release`, { note: value })
  ElMessage.success('已解除隔离')
  detailVisible.value = false
  load()
}

onMounted(load)
</script>
