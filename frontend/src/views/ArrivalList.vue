<template>
  <div class="page-container">
    <h2 class="page-title">跨省调运落地报告</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="muted">动物到达目的地后须在 24 小时内向当地动物卫生监督机构报告；系统自动比对时限并标记逾期，登记后自动生成隔离观察台账。</span>
        <div class="spacer" />
        <el-button v-if="can('RECEIVER','VET','ADMIN')" type="primary" :icon="Plus" @click="openCreate">登记落地报告</el-button>
      </div>
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="certNo" label="证明编号" width="170">
          <template #default="{ row }">
            <el-link type="primary" @click="goCert(row.certId)">{{ row.certNo }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="destRegionName" label="目的地" min-width="160" />
        <el-table-column prop="receiveOrg" label="接收单位" min-width="180" show-overflow-tooltip />
        <el-table-column prop="reporterName" label="报告人" width="100" />
        <el-table-column label="到达时间" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.arrivalAt) }}</template>
        </el-table-column>
        <el-table-column label="报告时间" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.reportAt) }}</template>
        </el-table-column>
        <el-table-column label="时限截止" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.deadlineAt) }}</template>
        </el-table-column>
        <el-table-column label="时效" width="120">
          <template #default="{ row }">
            <el-tag :type="row.overdue ? 'danger' : 'success'">
              {{ row.overdue ? `逾期 ${row.overdueHours}h` : '按时' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="登记落地报告" width="560px">
      <el-form :model="form" label-width="104px">
        <el-form-item label="检疫证明" required>
          <el-select v-model="form.certId" filterable placeholder="选择已出证证明" style="width:100%">
            <el-option v-for="c in certs" :key="c.id" :value="c.id"
              :label="`${c.certNo}｜${animalLabel(c.animalType)}${c.animalCount}${c.unit}｜${c.destProvinceName}${c.destRegionName}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="到达时间" required>
          <el-date-picker v-model="form.arrivalAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="报告人" required><el-input v-model="form.reporterName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.reporterPhone" /></el-form-item>
        <el-form-item label="接收单位"><el-input v-model="form.receiveOrg" placeholder="屠宰场/养殖场/隔离场" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交报告并建台账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { animalLabel, fmtDateTime } from '../utils/dict'

const router = useRouter()
const list = ref([])
const certs = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const form = reactive({ certId: null, arrivalAt: null, reporterName: '', reporterPhone: '', receiveOrg: '', remark: '' })

function goCert(id) { if (id) router.push(`/certificates/${id}`) }

async function load() {
  loading.value = true
  try { list.value = await http.get('/arrivals') } finally { loading.value = false }
}
async function openCreate() {
  form.certId = null
  form.arrivalAt = new Date(Date.now() - 2 * 3600 * 1000).toISOString().slice(0, 19)
  form.reporterName = authName()
  form.reporterPhone = ''
  form.receiveOrg = ''
  form.remark = ''
  certs.value = await http.get('/certificates')
  dialogVisible.value = true
}
function authName() {
  try { return JSON.parse(localStorage.getItem('qcert_user') || '{}')?.realName || '' } catch { return '' }
}
async function save() {
  if (!form.certId || !form.arrivalAt || !form.reporterName) return ElMessage.warning('请完整填写证明、到达时间和报告人')
  saving.value = true
  try {
    const r = await http.post('/arrivals', { ...form })
    ElMessage.success(r.observation.requiredDays > 0 ? `落地报告已登记，已启动 ${r.observation.requiredDays} 天隔离观察` : '落地报告已登记（屠宰用途免隔离）')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}
onMounted(load)
</script>
