<template>
  <div class="page-container">
    <h2 class="page-title">实验室检测报告台账</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="muted">种用/乳用动物出证前须关联 90 天内合格报告，项目须覆盖对应畜种必检项。</span>
        <div class="spacer" />
        <el-button v-if="can('VET','ADMIN')" type="primary" :icon="Plus" @click="openCreate">登记报告</el-button>
      </div>
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="reportNo" label="报告编号" width="150" />
        <el-table-column prop="labName" label="检测机构" min-width="200" show-overflow-tooltip />
        <el-table-column label="畜种" width="80">
          <template #default="{ row }">{{ animalLabel(row.animalType) }}</template>
        </el-table-column>
        <el-table-column label="检测项目" min-width="240">
          <template #default="{ row }">
            <el-tag v-for="it in row.itemList" :key="it" size="small" style="margin:2px">{{ it }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="报告日期" width="110">
          <template #default="{ row }">{{ fmtDate(row.reportDate) }}</template>
        </el-table-column>
        <el-table-column prop="sampleCount" label="样本数" width="80" />
        <el-table-column label="结论" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result==='PASS' ? 'success' : 'danger'">{{ row.result==='PASS' ? '合格' : '不合格' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" size="small" v-if="can('ADMIN')" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="登记实验室检测报告" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="报告编号" required>
          <el-input v-model="form.reportNo" :placeholder="autoNo" />
          <el-button link type="primary" @click="form.reportNo = autoNo">生成编号</el-button>
        </el-form-item>
        <el-form-item label="检测机构"><el-input v-model="form.labName" /></el-form-item>
        <el-form-item label="畜种" required>
          <el-select v-model="form.animalType" style="width:100%" @change="onAnimalChange">
            <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="检测项目" required>
          <el-select v-model="form.items" multiple filterable allow-create default-first-option
            placeholder="选择或输入项目" style="width:100%">
            <el-option v-for="it in itemOptions" :key="it" :label="it" :value="it" />
          </el-select>
        </el-form-item>
        <el-form-item label="报告日期" required>
          <el-date-picker v-model="form.reportDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="结论" required>
          <el-radio-group v-model="form.result">
            <el-radio value="PASS">合格</el-radio>
            <el-radio value="FAIL">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="样本数"><el-input-number v-model="form.sampleCount" :min="1" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { animalLabel, fmtDate } from '../utils/dict'

const list = ref([])
const options = ref({})
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)

const allItems = ['非洲猪瘟', '口蹄疫', '猪瘟', '布鲁氏菌病', '结核病', '禽流感', '新城疫']
const form = reactive({ reportNo: '', labName: '', animalType: 'PIG', items: [], reportDate: new Date().toISOString().slice(0, 10), result: 'PASS', sampleCount: 1, remark: '' })

const itemOptions = computed(() => {
  const a = (options.value.animalTypes || []).find((x) => x.code === form.animalType)
  const required = a?.requiredItems || []
  return [...new Set([...required, ...allItems])]
})
const autoNo = computed(() => {
  const d = new Date()
  const ymd = `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}`
  return `JC${ymd}${String(Math.floor(Math.random() * 9000) + 1000)}`
})

function onAnimalChange() {
  const a = (options.value.animalTypes || []).find((x) => x.code === form.animalType)
  form.items = a?.requiredItems ? [...a.requiredItems] : []
}

async function load() {
  loading.value = true
  try { list.value = await http.get('/test-reports') } finally { loading.value = false }
}
function openCreate() {
  Object.assign(form, { reportNo: autoNo.value, labName: '', animalType: 'PIG', items: ['非洲猪瘟', '口蹄疫', '猪瘟', '布鲁氏菌病'], reportDate: new Date().toISOString().slice(0, 10), result: 'PASS', sampleCount: 1, remark: '' })
  dialogVisible.value = true
}
async function save() {
  if (!form.reportNo || !form.animalType || !form.items.length || !form.reportDate) {
    ElMessage.warning('请完整填写报告信息和检测项目')
    return
  }
  saving.value = true
  try {
    await http.post('/test-reports', { ...form })
    ElMessage.success('报告已登记')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`删除报告 ${row.reportNo}？`, '删除确认', { type: 'warning' })
  await http.delete(`/test-reports/${row.id}`)
  load()
}
onMounted(async () => {
  options.value = await http.get('/meta/options')
  load()
})
</script>
