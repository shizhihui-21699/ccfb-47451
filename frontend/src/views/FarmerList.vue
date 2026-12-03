<template>
  <div class="page-container">
    <h2 class="page-title">养殖户 / 养殖场档案</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="姓名/场名/档案号/电话" clearable style="width:260px" @input="filter" />
        <div class="spacer" />
        <el-button v-if="can('FARMER','VET','ADMIN')" type="primary" :icon="Plus" @click="openCreate">新建养殖户</el-button>
      </div>
      <el-table :data="filtered" v-loading="loading" stripe>
        <el-table-column prop="name" label="姓名/名称" width="140" />
        <el-table-column prop="farmName" label="养殖场" min-width="180" />
        <el-table-column prop="farmCode" label="养殖档案号" width="170" />
        <el-table-column prop="contactPerson" label="联系人" width="100" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column label="所在区域" min-width="150">
          <template #default="{ row }">{{ regionName(row.regionCode) }}</template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="常养畜种" width="120">
          <template #default="{ row }">
            <el-tag v-for="t in (row.animalTypes||'').split(',').filter(Boolean)" :key="t" size="small" style="margin:2px">{{ animalLabel(t) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑养殖户' : '新建养殖户'" width="560px">
      <el-form :model="form" label-width="104px">
        <el-form-item label="姓名/名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="养殖场名称"><el-input v-model="form.farmName" /></el-form-item>
        <el-form-item label="养殖档案号"><el-input v-model="form.farmCode" /></el-form-item>
        <el-form-item label="联系人"><el-input v-model="form.contactPerson" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="所在乡镇" required>
          <el-cascader v-model="form.regionCode" :options="regionTree" :props="cascaderProps" filterable style="width:100%" />
        </el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="常养畜种">
          <el-select v-model="animalTypeList" multiple placeholder="选择畜种" style="width:100%">
            <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
          </el-select>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { animalLabel, buildRegionTree } from '../utils/dict'

const list = ref([])
const regions = ref([])
const regionTree = ref([])
const options = ref({})
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const keyword = ref('')
const animalTypeList = ref([])
const cascaderProps = { checkStrictly: true, emitPath: false, value: 'value', label: 'label', children: 'children' }

const form = reactive({ id: null, name: '', farmName: '', farmCode: '', contactPerson: '', phone: '', regionCode: null, address: '', animalTypes: '' })

const filtered = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return list.value
  return list.value.filter((f) => [f.name, f.farmName, f.farmCode, f.phone].some((v) => (v || '').includes(kw)))
})

function regionName(code) {
  return regions.value.find((r) => r.code === code)?.name || code
}
function filter() { /* computed 自动响应 */ }

async function load() {
  loading.value = true
  try { list.value = await http.get('/farmers') } finally { loading.value = false }
}
function openCreate() {
  Object.assign(form, { id: null, name: '', farmName: '', farmCode: '', contactPerson: '', phone: '', regionCode: '371327001', address: '', animalTypes: '' })
  animalTypeList.value = ['PIG']
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, { ...row })
  animalTypeList.value = (row.animalTypes || '').split(',').filter(Boolean)
  dialogVisible.value = true
}
async function save() {
  if (!form.name || !form.regionCode) return ElMessage.warning('请填写名称并选择所在乡镇')
  form.animalTypes = animalTypeList.value.join(',')
  saving.value = true
  try {
    if (form.id) await http.put(`/farmers/${form.id}`, { ...form })
    else await http.post('/farmers', { ...form })
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}

onMounted(async () => {
  const [meta, rs] = await Promise.all([http.get('/meta/options'), http.get('/meta/regions')])
  options.value = meta
  regions.value = rs
  regionTree.value = buildRegionTree(rs)
  load()
})
</script>
