<template>
  <div class="page-container">
    <div class="form-head">
      <el-button :icon="ArrowLeft" @click="router.back()">返回</el-button>
      <h2 class="page-title" style="margin:0">{{ isEdit ? '编辑检疫申报' : '新建产地检疫申报' }}</h2>
    </div>

    <el-card shadow="never" v-loading="loadingMeta">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="118px" style="max-width: 980px">
        <el-divider content-position="left">养殖户与动物</el-divider>
        <el-form-item label="养殖户/场" prop="farmerId">
          <el-select v-model="form.farmerId" placeholder="请选择养殖户档案" filterable style="width: 420px">
            <el-option v-for="f in farmers" :key="f.id" :label="`${f.name}（${f.farmName || '—'}）`" :value="f.id" />
          </el-select>
          <el-button link type="primary" :icon="Plus" @click="farmerDialog = true">新建养殖户</el-button>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :xs="24" :sm="8">
            <el-form-item label="畜种" prop="animalType">
              <el-select v-model="form.animalType" style="width: 100%" @change="onAnimalChange">
                <el-option v-for="a in options.animalTypes || []" :key="a.code" :label="a.label" :value="a.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="数量" prop="animalCount">
              <el-input-number v-model="form.animalCount" :min="1" :max="999999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="用途" prop="useType">
              <el-select v-model="form.useType" style="width: 100%">
                <el-option v-for="u in options.useTypes || []" :key="u.code" :label="u.label" :value="u.code" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert v-if="form.useType==='BREEDING' || form.useType==='DAIRY'" type="warning" :closable="false" show-icon
          title="种用/乳用动物须在现场检疫时关联 90 天内合格实验室检测报告（猪：非洲猪瘟/口蹄疫/猪瘟/布病；牛：布病/结核/口蹄疫；羊：布病/口蹄疫；禽：禽流感/新城疫），跨省到达后还须隔离观察 45 天。"
          style="margin-bottom: 12px" />

        <el-divider content-position="left">起运地与目的地</el-divider>
        <el-form-item label="产地（乡镇/县）" prop="originRegionCode">
          <el-cascader v-model="form.originRegionCode" :options="regionTree" :props="cascaderProps"
            placeholder="选择产地乡镇或县" filterable style="width: 420px" @change="calcDistance" />
        </el-form-item>
        <el-form-item label="目的地（省/县）" prop="destRegionCode">
          <el-cascader v-model="form.destRegionCode" :options="regionTree" :props="cascaderProps"
            placeholder="选择目的地省/市/县" filterable style="width: 420px" @change="calcDistance" />
        </el-form-item>
        <el-form-item label="目的地详细地址">
          <el-input v-model="form.destAddress" placeholder="如：xx市xx区定点屠宰场/隔离场" style="width: 420px" />
        </el-form-item>
        <el-form-item label="运输距离(km)">
          <el-input-number v-model="form.distanceKm" :min="0" :max="50000" style="width: 200px" />
          <el-button link type="primary" @click="calcDistance">按经纬度估算</el-button>
          <el-tag v-if="distanceHint" :type="distanceHint.crossProvince ? 'danger' : 'info'" effect="plain" style="margin-left:8px">
            {{ distanceHint.crossProvince ? '跨省 → 动物A' : '省内 → 动物B' }} · 直线约 {{ distanceHint.haversineKm }}km
          </el-tag>
        </el-form-item>
        <el-form-item label="目的地接收备案号">
          <el-input v-model="form.destConfirmNo" placeholder="跨省调运必填：目的地接收/备案确认号" style="width: 420px" />
        </el-form-item>

        <el-divider content-position="left">运输安排</el-divider>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="8">
            <el-form-item label="运输方式">
              <el-select v-model="form.transportMode" style="width: 100%">
                <el-option label="公路" value="公路" /><el-option label="铁路" value="铁路" />
                <el-option label="水路" value="水路" /><el-option label="航空" value="航空" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="车牌号">
              <el-input v-model="form.vehiclePlate" placeholder="如 鲁QD8821" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="驾驶员">
              <el-input v-model="form.driverName" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="8">
            <el-form-item label="承运单位">
              <el-input v-model="form.carrierName" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="计划出栏时间">
              <el-date-picker v-model="form.plannedDepartAt" type="datetime" placeholder="选择时间"
                value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.applyRemark" type="textarea" :rows="2" placeholder="其他需要说明的情况" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submit">提交申报</el-button>
          <el-button @click="previewRules" :loading="previewing">规则预校验</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 规则预校验结果 -->
    <el-dialog v-model="previewVisible" title="规则预校验（不含现场临床结论）" width="720px">
      <el-alert :title="preview?.summary || ''" :type="preview?.passed ? 'success' : 'error'" :closable="false" show-icon style="margin-bottom:12px" />
      <div v-for="item in preview?.items || []" :key="item.code + item.name" :class="['rule-item', 'rule-' + item.level]">
        <el-icon style="margin-top:3px">
          <CircleCheckFilled v-if="item.level==='PASS' || item.level==='INFO'" />
          <CircleCloseFilled v-else-if="item.level==='BLOCK'" />
          <WarningFilled v-else />
        </el-icon>
        <div>
          <span class="rule-name">[{{ levelText(item.level) }}] {{ item.name }}</span>
          <div>{{ item.message }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
        <el-button type="primary" @click="previewVisible = false; submit()">仍提交申报</el-button>
      </template>
    </el-dialog>

    <!-- 新建养殖户 -->
    <el-dialog v-model="farmerDialog" title="新建养殖户档案" width="560px">
      <el-form :model="newFarmer" label-width="96px">
        <el-form-item label="姓名/名称" required><el-input v-model="newFarmer.name" /></el-form-item>
        <el-form-item label="养殖场名称"><el-input v-model="newFarmer.farmName" /></el-form-item>
        <el-form-item label="养殖档案号"><el-input v-model="newFarmer.farmCode" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="newFarmer.phone" /></el-form-item>
        <el-form-item label="所在乡镇" required>
          <el-cascader v-model="newFarmer.regionCode" :options="regionTree" :props="cascaderProps"
            placeholder="选择乡镇/县" filterable style="width:100%" />
        </el-form-item>
        <el-form-item label="地址"><el-input v-model="newFarmer.address" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="farmerDialog = false">取消</el-button>
        <el-button type="primary" :loading="farmerSaving" @click="createFarmer">保存并选择</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { buildRegionTree } from '../utils/dict'

const route = useRoute()
const router = useRouter()
const isEdit = !!route.params.id

const formRef = ref()
const loadingMeta = ref(false)
const saving = ref(false)
const previewing = ref(false)
const previewVisible = ref(false)
const preview = ref(null)
const farmers = ref([])
const regions = ref([])
const regionTree = ref([])
const options = ref({})
const distanceHint = ref(null)
const farmerDialog = ref(false)
const farmerSaving = ref(false)

const cascaderProps = { checkStrictly: true, emitPath: false, value: 'value', label: 'label', children: 'children' }

const form = reactive({
  farmerId: null, animalType: 'PIG', animalCount: 10, useType: 'SLAUGHTER',
  originRegionCode: '371327001', destRegionCode: '320721', destAddress: '',
  distanceKm: null, transportMode: '公路', vehiclePlate: '', driverName: '', carrierName: '',
  destConfirmNo: '', plannedDepartAt: null, applyRemark: ''
})

const rules = {
  farmerId: [{ required: true, message: '请选择养殖户', trigger: 'change' }],
  animalType: [{ required: true, message: '请选择畜种', trigger: 'change' }],
  animalCount: [{ required: true, message: '请填写数量', trigger: 'blur' }],
  useType: [{ required: true, message: '请选择用途', trigger: 'change' }],
  originRegionCode: [{ required: true, message: '请选择产地', trigger: 'change' }],
  destRegionCode: [{ required: true, message: '请选择目的地', trigger: 'change' }]
}

const newFarmer = reactive({ name: '', farmName: '', farmCode: '', phone: '', regionCode: null, address: '' })

function onAnimalChange() {
  // 畜种切换无需额外处理，检测项提示随用途展示
}

async function loadMeta() {
  loadingMeta.value = true
  try {
    const [meta, farmerList] = await Promise.all([
      http.get('/meta/options'),
      http.get('/farmers')
    ])
    options.value = meta
    farmers.value = farmerList
    regions.value = await http.get('/meta/regions')
    regionTree.value = buildRegionTree(regions.value)
    if (isEdit) await loadExisting()
    calcDistance()
  } finally {
    loadingMeta.value = false
  }
}

async function loadExisting() {
  const a = await http.get(`/applications/${route.params.id}`)
  Object.assign(form, {
    farmerId: a.farmerId, animalType: a.animalType, animalCount: a.animalCount, useType: a.useType,
    originRegionCode: a.originRegionCode, destRegionCode: a.destRegionCode, destAddress: a.destAddress || '',
    distanceKm: a.distanceKm, transportMode: a.transportMode || '公路', vehiclePlate: a.vehiclePlate || '',
    driverName: a.driverName || '', carrierName: a.carrierName || '', destConfirmNo: a.destConfirmNo || '',
    plannedDepartAt: a.plannedDepartAt || null, applyRemark: a.applyRemark || ''
  })
}

async function calcDistance() {
  if (!form.originRegionCode || !form.destRegionCode) return
  try {
    const d = await http.get('/meta/distance', { params: { originCode: form.originRegionCode, destCode: form.destRegionCode } })
    distanceHint.value = d
    if (!form.distanceKm && d.suggestedKm) form.distanceKm = d.suggestedKm
  } catch { /* ignore */ }
}

async function submit() {
  await formRef.value.validate().catch(() => { throw new Error('validate') })
  saving.value = true
  try {
    const payload = { ...form }
    if (isEdit) {
      await http.put(`/applications/${route.params.id}`, payload)
      ElMessage.success('申报已更新')
    } else {
      const a = await http.post('/applications', payload)
      ElMessage.success(`申报成功，申报号 ${a.applyNo}`)
      router.push(`/applications/${a.id}`)
      return
    }
    router.push(`/applications/${route.params.id}`)
  } finally {
    saving.value = false
  }
}

async function previewRules() {
  previewing.value = true
  try {
    preview.value = await http.post('/access-rules/check', {
      originRegionCode: form.originRegionCode,
      destProvinceCode: (form.destRegionCode || '').slice(0, 2) + '0000',
      destRegionCode: form.destRegionCode,
      animalType: form.animalType,
      useType: form.useType,
      destConfirmNo: form.destConfirmNo
    })
    previewVisible.value = true
  } finally {
    previewing.value = false
  }
}

async function createFarmer() {
  if (!newFarmer.name || !newFarmer.regionCode) {
    ElMessage.warning('请填写姓名并选择所在乡镇')
    return
  }
  farmerSaving.value = true
  try {
    const f = await http.post('/farmers', { ...newFarmer })
    farmers.value.push(f)
    form.farmerId = f.id
    ElMessage.success('养殖户已创建并选中')
    farmerDialog.value = false
    Object.assign(newFarmer, { name: '', farmName: '', farmCode: '', phone: '', regionCode: null, address: '' })
  } finally {
    farmerSaving.value = false
  }
}

function levelText(l) {
  return { BLOCK: '阻断', WARN: '提示', PASS: '通过', INFO: '告知' }[l] || l
}

onMounted(loadMeta)
</script>

<style scoped>
.form-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
</style>
