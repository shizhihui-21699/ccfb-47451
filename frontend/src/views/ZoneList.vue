<template>
  <div class="page-container">
    <h2 class="page-title">疫区 / 受威胁区封锁管控</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="muted">系统按封锁范围（县/乡镇）与封锁起止时间自动判定是否限制调出；封锁到期或手工解除后自动恢复。</span>
        <div class="spacer" />
        <el-button v-if="can('ADMIN')" type="primary" :icon="Plus" @click="openCreate">新增管控区</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="active(row) ? 'danger' : (row.status==='LIFTED' ? 'info' : 'success')">
              {{ active(row) ? '管控生效中' : (row.status === 'LIFTED' ? '已解除' : '已到期') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="管控区" min-width="190">
          <template #default="{ row }">
            <b>{{ row.name }}</b>
            <div class="muted">{{ row.zoneNo }} · 病种：{{ row.disease || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="范围" min-width="200">
          <template #default="{ row }">
            {{ row.regionName }}
            <div class="muted">{{ row.scopeDesc }}</div>
            <div class="muted" v-if="row.targetAnimalTypes">针对畜种：{{ row.targetAnimalTypes }}</div>
          </template>
        </el-table-column>
        <el-table-column label="限制方式" width="170">
          <template #default="{ row }">
            <el-tag :type="ZONE_MODE[row.mode]?.type" size="small">{{ ZONE_MODE[row.mode]?.label || row.mode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="封锁时间" width="280">
          <template #default="{ row }">
            {{ fmtDateTime(row.lockStart) }}<br />
            <span class="muted">至 {{ row.lockEnd ? fmtDateTime(row.lockEnd) : '以解除公告为准' }}</span>
            <div v-if="row.liftedAt" class="muted">已于 {{ fmtDate(row.liftedAt) }} 解除：{{ row.liftNote }}</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right" v-if="can('ADMIN')">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)" v-if="can('ADMIN')">编辑</el-button>
            <el-button link type="danger" size="small" v-if="can('ADMIN') && row.status==='ACTIVE' && active(row)"
              @click="doLift(row)">解除封锁</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑管控区' : '新增管控区'" width="680px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="封锁令编号"><el-input v-model="form.zoneNo" placeholder="如 莒防指〔2026〕9号" /></el-form-item>
        <el-form-item label="管控区名称" required><el-input v-model="form.name" placeholder="如 坪上镇口蹄疫疫区" /></el-form-item>
        <el-form-item label="病种"><el-input v-model="form.disease" placeholder="如 口蹄疫/非洲猪瘟" /></el-form-item>
        <el-form-item label="封锁范围" required>
          <el-cascader v-model="form.regionCode" :options="regionTree" :props="cascaderProps"
            placeholder="选择县或乡镇" filterable style="width:100%" @change="onRegionChange" />
        </el-form-item>
        <el-form-item label="范围描述"><el-input v-model="form.scopeDesc" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="限制方式" required>
          <el-radio-group v-model="form.mode">
            <el-radio value="LOCK_ALL">疫区封锁：禁止所有目标易感动物调出</el-radio>
            <el-radio value="CROSS_ONLY">受威胁区：仅禁止跨省调出，省内可出证</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="针对畜种">
          <el-select v-model="targetList" multiple placeholder="不选=所有易感动物" style="width:100%">
            <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" required>
          <el-date-picker v-model="form.lockStart" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="计划解除时间">
          <el-date-picker v-model="form.lockEnd" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%"
            placeholder="留空表示以官方解除公告为准（需手工解除）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { ZONE_MODE, fmtDateTime, fmtDate, buildRegionTree } from '../utils/dict'

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const regionTree = ref([])
const options = ref({})
const targetList = ref([])
const cascaderProps = { checkStrictly: true, emitPath: false, value: 'value', label: 'label', children: 'children' }

const form = reactive({ id: null, zoneNo: '', name: '', disease: '', regionCode: null, regionName: '', scopeDesc: '', mode: 'LOCK_ALL', targetAnimalTypes: '', lockStart: null, lockEnd: null })

function active(row) {
  return row.status === 'ACTIVE' && (!row.lockEnd || new Date(row.lockEnd) > new Date())
}

function onRegionChange(code) {
  const node = findNode(regionTree.value, code)
  form.regionName = node ? node.name : ''
}
function findNode(nodes, code) {
  for (const n of nodes) {
    if (n.value === code) return n
    if (n.children) { const f = findNode(n.children, code); if (f) return f }
  }
  return null
}

async function load() {
  loading.value = true
  try { list.value = await http.get('/zones') } finally { loading.value = false }
}

function openCreate() {
  Object.assign(form, { id: null, zoneNo: '', name: '', disease: '', regionCode: null, regionName: '', scopeDesc: '', mode: 'LOCK_ALL', targetAnimalTypes: '', lockStart: new Date().toISOString().slice(0, 19), lockEnd: null })
  targetList.value = []
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row })
  targetList.value = row.targetAnimalTypes ? row.targetAnimalTypes.split(',') : []
  dialogVisible.value = true
}

async function save() {
  if (!form.name || !form.regionCode || !form.lockStart) {
    ElMessage.warning('请填写名称、封锁范围和开始时间')
    return
  }
  form.targetAnimalTypes = targetList.value.join(',')
  saving.value = true
  try {
    if (form.id) await http.put(`/zones/${form.id}`, { ...form })
    else await http.post('/zones', { ...form })
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}

async function doLift(row) {
  const { value } = await ElMessageBox.prompt(`确认解除「${row.name}」封锁？请填写解除依据。`, '解除封锁', {
    confirmButtonText: '确认解除', type: 'warning',
    inputValidator: (v) => (v && v.trim() ? true : '请填写解除说明')
  })
  await http.post(`/zones/${row.id}/lift`, { note: value })
  ElMessage.success('封锁已解除，调出限制自动取消')
  load()
}

onMounted(async () => {
  const [meta, regions] = await Promise.all([http.get('/meta/options'), http.get('/meta/regions')])
  options.value = meta
  regionTree.value = buildRegionTree(regions)
  load()
})
</script>
