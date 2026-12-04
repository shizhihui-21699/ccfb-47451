<template>
  <el-card>
    <div class="search-bar">
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="load">
        <el-option v-for="(v, k) in ARRIVAL_STATUS_MAP" :key="k" :label="v.label" :value="k" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="id" label="隔离ID" width="90" />
      <el-table-column label="证明编号" min-width="200">
        <template #default="{ row }">{{ certNoMap[row.certId] || row.certId }}</template>
      </el-table-column>
      <el-table-column prop="beginDate" label="开始日期" width="120" />
      <el-table-column prop="plannedEndDate" label="计划期满" width="120" />
      <el-table-column prop="actualEndDate" label="实际结束" width="120" />
      <el-table-column label="剩余天数" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.status === 'ISOLATING'" :type="remainDays(row) <= 3 ? 'danger' : 'warning'">
            {{ remainDays(row) }} 天
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="观察结果" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.result" :type="row.result === 'QUALIFIED' ? 'success' : 'danger'">
            {{ row.result === 'QUALIFIED' ? '合格' : '异常' }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="dictType(ARRIVAL_STATUS_MAP, row.status)">
            {{ dictLabel(ARRIVAL_STATUS_MAP, row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'ISOLATING'" link type="primary" @click="openFinish(row)">
            期满确认
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" title="隔离观察期满确认" width="480px">
      <el-form label-width="100px">
        <el-form-item label="隔离记录ID">{{ current?.id }}</el-form-item>
        <el-form-item label="计划期满日">{{ current?.plannedEndDate }}</el-form-item>
        <el-form-item label="观察结果">
          <el-radio-group v-model="result">
            <el-radio value="QUALIFIED">合格（准予解除）</el-radio>
            <el-radio value="UNQUALIFIED">异常（按规定处置）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">确认结束</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listIsolations, finishIsolation, listCerts } from '../api'
import { ARRIVAL_STATUS_MAP, dictLabel, dictType } from '../utils/dict'

const rows = ref([])
const certs = ref([])
const loading = ref(false)
const status = ref('ISOLATING')
const dialog = ref(false)
const current = ref(null)
const result = ref('QUALIFIED')
const remark = ref('')

const certNoMap = computed(() => Object.fromEntries(certs.value.map(c => [c.id, c.certNo])))

function remainDays(row) {
  if (!row.plannedEndDate) return 0
  const diff = new Date(row.plannedEndDate) - new Date()
  return Math.max(0, Math.ceil(diff / 86400000))
}

async function load() {
  loading.value = true
  try {
    const [r, c] = await Promise.all([
      listIsolations(status.value || undefined), listCerts()
    ])
    rows.value = r
    certs.value = c
  } finally {
    loading.value = false
  }
}

function openFinish(row) {
  current.value = row
  result.value = 'QUALIFIED'
  remark.value = ''
  dialog.value = true
}

async function submit() {
  await finishIsolation(current.value.id, { result: result.value, remark: remark.value })
  ElMessage.success('隔离观察已结束')
  dialog.value = false
  load()
}

onMounted(load)
</script>
