<template>
  <el-card>
    <div class="toolbar">
      <div class="search-bar">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="load">
          <el-option v-for="(v, k) in ARRIVAL_STATUS_MAP" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
      </div>
      <el-button type="success" @click="reportDialog = true">登记落地报告</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="id" label="报告ID" width="90" />
      <el-table-column label="证明编号" min-width="200">
        <template #default="{ row }">{{ certNoMap[row.certId] || row.certId }}</template>
      </el-table-column>
      <el-table-column prop="arrivalAddress" label="落地地址" min-width="180" />
      <el-table-column prop="reporter" label="报告人" width="110" />
      <el-table-column label="报告时间" min-width="150">
        <template #default="{ row }">{{ fmt(row.reportTime) }}</template>
      </el-table-column>
      <el-table-column label="报告时限" min-width="150">
        <template #default="{ row }">
          <span :class="row.overdue ? 'block-tag' : ''">{{ fmt(row.deadline) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="dictType(ARRIVAL_STATUS_MAP, row.status)">
            {{ dictLabel(ARRIVAL_STATUS_MAP, row.status) }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="reportDialog" title="落地报告登记" width="560px">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom: 12px"
                title="货主应在到达后规定时限内报告；跨省调运动物报告后自动建立隔离观察计划（种用30天、其他7天）" />
      <el-form :model="form" label-width="110px">
        <el-form-item label="检疫证明" required>
          <el-select v-model="form.certId" filterable placeholder="选择正常状态的证明" style="width: 100%">
            <el-option v-for="c in normalCerts" :key="c.id"
                       :label="`${c.certNo}（${c.animalCategory} ${c.quantity}${c.unit}）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="落地地址">
          <el-input v-model="form.arrivalAddress" placeholder="留空则取证明上的目的地" />
        </el-form-item>
        <el-form-item label="报告人" required>
          <el-input v-model="form.reporter" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.contact" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="primary" @click="submit">提交报告</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listArrivals, arrivalReport, listCerts } from '../api'
import { ARRIVAL_STATUS_MAP, dictLabel, dictType } from '../utils/dict'

const rows = ref([])
const certs = ref([])
const loading = ref(false)
const status = ref('')
const reportDialog = ref(false)
const form = reactive({ certId: null, arrivalAddress: '', reporter: '', contact: '', remark: '' })

const certNoMap = computed(() => Object.fromEntries(certs.value.map(c => [c.id, c.certNo])))
const normalCerts = computed(() => certs.value.filter(c => c.status === 'NORMAL'))

function fmt(t) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}

async function load() {
  loading.value = true
  try {
    const [r, c] = await Promise.all([
      listArrivals(status.value || undefined), listCerts()
    ])
    rows.value = r
    certs.value = c
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.certId) {
    ElMessage.warning('请选择检疫证明')
    return
  }
  if (!form.reporter) {
    ElMessage.warning('请填写报告人')
    return
  }
  await arrivalReport({ ...form })
  ElMessage.success('落地报告已登记')
  reportDialog.value = false
  Object.assign(form, { certId: null, arrivalAddress: '', reporter: '', contact: '', remark: '' })
  load()
}

onMounted(load)
</script>
