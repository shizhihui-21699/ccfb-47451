<template>
  <div>
    <el-card>
      <div class="toolbar">
        <div class="search-bar">
          <el-select v-model="status" placeholder="全部状态" clearable style="width: 180px" @change="load">
            <el-option v-for="(v, k) in APP_STATUS_MAP" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
        <el-button v-if="userStore.isAdmin || userStore.isFarmer" type="primary" :icon="Plus" @click="openCreate">
          新建申报
        </el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="appNo" label="申报编号" min-width="170" />
        <el-table-column prop="originCountyName" label="产地" min-width="140" />
        <el-table-column prop="animalCategory" label="动物种类" width="100" />
        <el-table-column label="数量" width="90">
          <template #default="{ row }">{{ row.quantity }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column label="用途" width="90">
          <template #default="{ row }">{{ PURPOSE_MAP[row.purpose] }}</template>
        </el-table-column>
        <el-table-column label="目的地" min-width="150">
          <template #default="{ row }">
            <el-tag v-if="isCross(row)" type="danger" size="small">跨省</el-tag>
            <el-tag v-else type="success" size="small">省内</el-tag>
            {{ row.destinationAddress || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="140">
          <template #default="{ row }">
            <el-tag :type="dictType(APP_STATUS_MAP, row.status)">{{ dictLabel(APP_STATUS_MAP, row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push(`/applications/${row.id}`)">办理</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" title="新建检疫申报" width="640px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px">
        <el-form-item label="养殖户" prop="farmerId">
          <el-select v-model="form.farmerId" filterable placeholder="选择养殖户" style="width: 100%">
            <el-option v-for="f in farmers" :key="f.id" :label="`${f.name}（${f.phone || ''}）`" :value="f.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="产地县代码" prop="originCountyCode">
          <el-input v-model="form.originCountyCode" placeholder="6位行政区划代码，如 340121" />
        </el-form-item>
        <el-form-item label="产地县名称">
          <el-input v-model="form.originCountyName" />
        </el-form-item>
        <el-form-item label="养殖场地址">
          <el-input v-model="form.farmAddress" />
        </el-form-item>
        <el-form-item label="动物种类" prop="animalCategory">
          <el-select v-model="form.animalCategory" style="width: 100%">
            <el-option v-for="c in ANIMAL_CATEGORY_OPTIONS" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-row :gutter="8">
          <el-col :span="12">
            <el-form-item label="数量" prop="quantity">
              <el-input-number v-model="form.quantity" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位">
              <el-input v-model="form.unit" placeholder="头/只/羽" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="用途" prop="purpose">
          <el-radio-group v-model="form.purpose">
            <el-radio v-for="o in PURPOSE_OPTIONS" :key="o.value" :value="o.value">{{ o.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="目的省代码">
          <el-input v-model="form.destinationProvince" placeholder="2位省级代码，如 32；省内调运可留空" />
        </el-form-item>
        <el-form-item label="目的市/地址">
          <el-input v-model="form.destinationAddress" placeholder="具体落地地址" />
        </el-form-item>
        <el-form-item label="运输方式">
          <el-select v-model="form.transportMode" style="width: 100%">
            <el-option label="公路" value="公路" />
            <el-option label="铁路" value="铁路" />
            <el-option label="水路" value="水路" />
          </el-select>
        </el-form-item>
        <el-form-item label="预计出栏日">
          <el-date-picker v-model="form.expectedShipDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交申报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { listApplications, createApplication, listFarmers } from '../api'
import { APP_STATUS_MAP, PURPOSE_MAP, PURPOSE_OPTIONS, ANIMAL_CATEGORY_OPTIONS,
  dictLabel, dictType } from '../utils/dict'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const rows = ref([])
const farmers = ref([])
const status = ref('')
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  farmerId: null, originCountyCode: '340121', originCountyName: '', farmAddress: '',
  animalCategory: '生猪', quantity: 100, unit: '头', purpose: 'COMMON',
  destinationProvince: '', destinationAddress: '', transportMode: '公路', expectedShipDate: ''
})
const rules = {
  farmerId: [{ required: true, message: '请选择养殖户', trigger: 'change' }],
  originCountyCode: [{ required: true, message: '请输入产地县代码', trigger: 'blur' }],
  animalCategory: [{ required: true, message: '请选择动物种类', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  purpose: [{ required: true, message: '请选择用途', trigger: 'change' }]
}

function isCross(row) {
  return row.destinationProvince && row.originCountyCode
    && row.destinationProvince !== row.originCountyCode.substring(0, 2)
}

async function load() {
  loading.value = true
  try {
    rows.value = await listApplications(status.value || undefined)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  dialog.value = true
  listFarmers().then(d => { farmers.value = d })
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    await createApplication({ ...form })
    ElMessage.success('申报成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
