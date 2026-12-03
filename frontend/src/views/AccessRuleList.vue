<template>
  <div class="page-container">
    <h2 class="page-title">跨省目的地接收准入规则</h2>

    <el-row :gutter="12">
      <el-col :xs="24" :lg="15">
        <el-card shadow="never">
          <template #header>
            <div class="panel-head">
              <b>规则列表</b>
              <el-button v-if="can('ADMIN')" type="primary" size="small" :icon="Plus" @click="openCreate">新增规则</el-button>
            </div>
          </template>
          <el-table :data="list" v-loading="loading" stripe size="small">
            <el-table-column label="目的地" min-width="170">
              <template #default="{ row }">
                {{ row.destProvinceName }}{{ row.destRegionName ? ' / ' + row.destRegionName : '（全省）' }}
              </template>
            </el-table-column>
            <el-table-column label="适用" width="150">
              <template #default="{ row }">
                {{ animalLabel(row.animalType) || '不限畜种' }} · {{ useLabel(row.useType) || '不限用途' }}
              </template>
            </el-table-column>
            <el-table-column label="决策" width="110">
              <template #default="{ row }">
                <el-tag :type="ACCESS_DECISION[row.decision]?.type" size="small">{{ ACCESS_DECISION[row.decision]?.label || row.decision }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="说明" min-width="220" show-overflow-tooltip />
            <el-table-column label="启用" width="70">
              <template #default="{ row }"><el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '是' : '否' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right" v-if="can('ADMIN')">
              <template #default="{ row }">
                <el-button link type="primary" size="small" v-if="can('ADMIN')" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" size="small" v-if="can('ADMIN')" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="9">
        <el-card shadow="never">
          <template #header><b>准入规则试算</b></template>
          <el-form :model="check" label-width="92px" size="small">
            <el-form-item label="产地">
              <el-cascader v-model="check.originRegionCode" :options="regionTree" :props="cascaderProps"
                placeholder="选择产地" filterable style="width:100%" />
            </el-form-item>
            <el-form-item label="目的地" required>
              <el-cascader v-model="check.destRegionCode" :options="regionTree" :props="cascaderProps"
                placeholder="选择目的地省/市/县（可选到省级）" filterable style="width:100%" />
            </el-form-item>
            <el-form-item label="畜种" required>
              <el-select v-model="check.animalType" style="width:100%">
                <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="用途" required>
              <el-select v-model="check.useType" style="width:100%">
                <el-option v-for="u in options.useTypes || []" :key="u.code" :label="u.label" :value="u.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="接收备案号">
              <el-input v-model="check.destConfirmNo" placeholder="填写后可通过备案核验" />
            </el-form-item>
            <el-button type="primary" style="width:100%" :loading="checking" @click="runCheck">运行校验</el-button>
          </el-form>
          <div v-if="report" style="margin-top:12px">
            <el-alert :title="report.summary" :type="report.passed ? 'success' : 'error'" :closable="false" show-icon style="margin-bottom:8px" />
            <div v-for="item in report.items" :key="item.code + item.name" :class="['rule-item', 'rule-' + item.level]">
              <div><span class="rule-name">[{{ levelText(item.level) }}] {{ item.name }}</span><div>{{ item.message }}</div></div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑准入规则' : '新增准入规则'" width="600px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="目的地省" required>
          <el-select v-model="form.destProvinceCode" style="width:100%" @change="onFormProvChange">
            <el-option v-for="p in provinces" :key="p.code" :label="p.name" :value="p.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="目的地县">
          <el-cascader v-model="form.destRegionCode" :options="regionTree" :props="cascaderProps" clearable
            placeholder="不选=全省规则" filterable style="width:100%" @change="onFormRegionChange" />
        </el-form-item>
        <el-form-item label="适用畜种">
          <el-select v-model="form.animalType" clearable placeholder="不限" style="width:100%">
            <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用用途">
          <el-select v-model="form.useType" clearable placeholder="不限" style="width:100%">
            <el-option v-for="u in options.useTypes || []" :key="u.code" :label="u.label" :value="u.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="决策" required>
          <el-radio-group v-model="form.decision">
            <el-radio value="ACCEPT">接收</el-radio>
            <el-radio value="TEST_REQUIRED">接收但须检测</el-radio>
            <el-radio value="REJECT">不予接收</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="规则说明"><el-input v-model="form.message" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" /></el-form-item>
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
import { ACCESS_DECISION, animalLabel, useLabel, buildRegionTree } from '../utils/dict'

const list = ref([])
const loading = ref(false)
const checking = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const report = ref(null)
const regions = ref([])
const regionTree = ref([])
const options = ref({})
const cascaderProps = { checkStrictly: true, emitPath: false, value: 'value', label: 'label', children: 'children' }

const provinces = computed(() => regions.value.filter((r) => r.level === 'PROVINCE'))

const check = reactive({ originRegionCode: '371327001', destProvinceCode: '310000', destRegionCode: '310115', destProvinceName: '上海市', animalType: 'SHEEP', useType: 'BREEDING', destConfirmNo: '' })
const form = reactive({ id: null, destProvinceCode: '', destProvinceName: '', destRegionCode: null, destRegionName: '', animalType: null, useType: null, decision: 'ACCEPT', message: '', enabled: true })

function levelText(l) { return { BLOCK: '阻断', WARN: '提示', PASS: '通过', INFO: '告知' }[l] || l }

async function load() {
  loading.value = true
  try { list.value = await http.get('/access-rules') } finally { loading.value = false }
}

function onProvChange(code) {
  check.destProvinceName = provinces.value.find((p) => p.code === code)?.name || ''
  check.destRegionCode = null
}
function onFormProvChange(code) {
  form.destProvinceName = provinces.value.find((p) => p.code === code)?.name || ''
  form.destRegionCode = null
  form.destRegionName = ''
}
function onFormRegionChange(code) {
  const node = findNode(regionTree.value, code)
  form.destRegionName = node?.name || ''
}
function findNode(nodes, code) {
  for (const n of nodes) {
    if (n.value === code) return n
    if (n.children) { const f = findNode(n.children, code); if (f) return f }
  }
  return null
}

async function runCheck() {
  if (!check.destRegionCode || !check.animalType || !check.useType) {
    ElMessage.warning('请完整选择目的地、畜种、用途')
    return
  }
  const provCode = check.destRegionCode.slice(0, 2) + '0000'
  check.destProvinceCode = provCode
  check.destProvinceName = regions.value.find((r) => r.code === provCode)?.name || ''
  checking.value = true
  try {
    report.value = await http.post('/access-rules/check', { ...check })
  } finally { checking.value = false }
}

function openCreate() {
  Object.assign(form, { id: null, destProvinceCode: '', destProvinceName: '', destRegionCode: null, destRegionName: '', animalType: null, useType: null, decision: 'ACCEPT', message: '', enabled: true })
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, { ...row, destRegionCode: row.destRegionCode || null, animalType: row.animalType || null, useType: row.useType || null })
  dialogVisible.value = true
}
async function save() {
  if (!form.destProvinceCode || !form.decision) return ElMessage.warning('请选择目的地省和决策')
  saving.value = true
  try {
    const payload = { ...form, destRegionCode: form.destRegionCode || null, animalType: form.animalType || null, useType: form.useType || null }
    if (form.id) await http.put(`/access-rules/${form.id}`, payload)
    else await http.post('/access-rules', payload)
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`删除规则「${row.destProvinceName} / ${row.decision}」？`, '删除确认', { type: 'warning' })
  await http.delete(`/access-rules/${row.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const [meta, rs] = await Promise.all([http.get('/meta/options'), http.get('/meta/regions')])
  options.value = meta
  regions.value = rs
  regionTree.value = buildRegionTree(rs)
  load()
})
</script>

<style scoped>
.panel-head { display: flex; justify-content: space-between; align-items: center; }
</style>
