<template>
  <div class="page-container" v-loading="loading">
    <div class="detail-head no-print">
      <el-button :icon="ArrowLeft" @click="router.push('/certificates')">返回列表</el-button>
      <div class="head-title">
        <h2>检疫证明 {{ cert.certNo }}</h2>
        <el-tag :type="cert.certType==='A' ? 'danger' : 'success'" effect="dark" size="large">
          {{ cert.certType === 'A' ? '动物A（跨省）' : '动物B（省内）' }}
        </el-tag>
        <el-tag :type="derived.type" size="large">{{ derived.label }}</el-tag>
      </div>
      <div class="head-actions">
        <el-button :icon="Printer" @click="doPrint">打印</el-button>
        <el-button v-if="cert.parentCertId" type="primary" plain @click="router.push(`/certificates/${cert.parentCertId}`)">
          查看父证
        </el-button>
        <template v-if="can('VET','ADMIN') && cert.status !== 'VOID' && cert.status !== 'SPLIT'">
          <el-button :icon="Van" @click="openVehicle">中途换车登记</el-button>
          <el-button type="primary" :icon="Scissor" @click="openSplit"
            :disabled="available <= 0">分批拆证（可拆 {{ available }}{{ cert.unit }}）</el-button>
          <el-button type="danger" plain :icon="Delete" @click="doVoid">作废证明</el-button>
        </template>
      </div>
    </div>

    <!-- 证照样式 -->
    <div class="cert-paper" v-if="cert.id">
      <div class="cert-head">
        <div class="cert-title">动物检疫合格证明</div>
        <div class="cert-subtitle">{{ cert.certType === 'A' ? 'ANIMAL QUARANTINE CERTIFICATE · 动物A（跨省境调运）' : 'ANIMAL QUARANTINE CERTIFICATE · 动物B（本省境内调运）' }}</div>
        <div class="cert-no" style="margin-top:10px">
          编号：{{ cert.certNo }}
          <span style="float:right; display:flex; align-items:center; gap:8px">
            <img v-if="qrUrl" :src="qrUrl" alt="qr" style="width:74px;height:74px" />
            <span class="muted" style="writing-mode:vertical-rl;font-size:11px">扫码核验</span>
          </span>
        </div>
      </div>

      <table class="cert-table">
        <tbody>
          <tr><th>货主</th><td>{{ cert.farmerName }}（{{ cert.farmName || '—' }}）</td><th>联系电话</th><td>—</td></tr>
          <tr><th>动物种类</th><td>{{ animalLabel(cert.animalType) }}（{{ useLabel(cert.useType) }}）</td>
            <th>数量</th><td><b>{{ cert.animalCount }} {{ cert.unit }}</b></td></tr>
          <tr><th>起运地点</th><td colspan="3">{{ cert.originProvinceName }}{{ cert.originRegionName }} {{ cert.originAddress || '' }}</td></tr>
          <tr><th>到达地点</th><td colspan="3">{{ cert.destProvinceName }}{{ cert.destRegionName }} {{ cert.destAddress || '' }}</td></tr>
          <tr><th>运输方式</th><td>{{ cert.transportMode || '公路' }}</td><th>运载工具牌号</th><td>{{ cert.vehiclePlate || '—' }}</td></tr>
          <tr><th>承运人/驾驶员</th><td>{{ cert.carrierName || '—' }} / {{ cert.driverName || '—' }}</td>
            <th>目的地接收备案</th><td>{{ cert.destConfirmNo || '省内调运无需' }}</td></tr>
          <tr><th>检疫结论</th><td colspan="3">经官方兽医现场检疫，该批动物临床检查合格，符合产地检疫要求，准予调运。</td></tr>
          <tr><th>有效期</th><td colspan="3">
            自 {{ fmtDateTime(cert.validFrom) }} 起 {{ cert.validityDays }} 天内有效（按运输距离 {{ Math.round(cert.distanceKm || 0) }} 公里核定，至 {{ fmtDateTime(cert.validUntil) }}）
          </td></tr>
          <tr><th>签发机构</th><td>莒南县动物卫生监督所（演示）</td><th>官方兽医</th><td>{{ cert.issuedVetName }}</td></tr>
          <tr><th>签发时间</th><td>{{ fmtDateTime(cert.issuedAt) }}</td><th>核验码</th><td>{{ cert.qrPayload }}</td></tr>
        </tbody>
      </table>
      <div class="cert-foot">
        <span>本证明一式两联，货主与承运方各执一联；中途换车、分批调运须按规定办理换车登记或拆证。</span>
      </div>
    </div>

    <el-row :gutter="12" style="margin-top:14px">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="mb12">
          <template #header><b>拆分子证（{{ children.length }}）</b></template>
          <el-table :data="children" size="small" empty-text="暂无拆分子证">
            <el-table-column prop="certNo" label="分证编号" min-width="150">
              <template #default="{ row }">
                <el-link type="primary" @click="router.push(`/certificates/${row.id}`)">{{ row.certNo }}</el-link>
              </template>
            </el-table-column>
            <el-table-column label="数量" width="90"><template #default="{ row }">{{ row.animalCount }}{{ row.unit }}</template></el-table-column>
            <el-table-column prop="vehiclePlate" label="车牌" width="100" />
            <el-table-column label="目的地" min-width="140">
              <template #default="{ row }">{{ row.destProvinceName }}{{ row.destRegionName }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><el-tag :type="certDerivedStatus(row).type" size="small">{{ certDerivedStatus(row).label }}</el-tag></template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>中途换车记录（{{ vehicleChanges.length }}）</b></template>
          <el-timeline>
            <el-timeline-item v-for="v in vehicleChanges" :key="v.id" :timestamp="fmtDateTime(v.changeAt)" type="warning">
              {{ v.oldPlate || '未登记' }} → <b>{{ v.newPlate }}</b>
              <div class="muted">驾驶员：{{ v.driverName || '—' }} · 登记人：{{ v.operatorName }}</div>
              <div>{{ v.reason }}</div>
            </el-timeline-item>
            <div v-if="!vehicleChanges.length" class="muted">暂无换车记录</div>
          </el-timeline>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="mb12">
          <template #header><b>拆证记录</b></template>
          <el-collapse v-if="splitRecords.length">
            <el-collapse-item v-for="s in splitRecords" :key="s.id"
              :title="`${fmtDateTime(s.splitAt)} 拆出 ${s.itemCount} 张分证 / 共 ${s.totalCount} ${cert.unit}`" :name="s.id">
              <el-table :data="parseDetail(s.detailJson)" size="small">
                <el-table-column prop="certNo" label="分证号" min-width="150" />
                <el-table-column prop="count" label="数量" width="80" />
                <el-table-column prop="vehiclePlate" label="车牌" width="100" />
                <el-table-column prop="dest" label="目的地" min-width="130" />
              </el-table>
              <div class="muted" style="margin-top:6px">操作人：{{ s.operatorName }}</div>
            </el-collapse-item>
          </el-collapse>
          <div v-else class="muted">暂无拆证记录</div>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>落地报告与隔离观察</b></template>
          <template v-if="arrival">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="到达时间">{{ fmtDateTime(arrival.arrivalAt) }}</el-descriptions-item>
              <el-descriptions-item label="报告时间">{{ fmtDateTime(arrival.reportAt) }}（时限截止 {{ fmtDateTime(arrival.deadlineAt) }}）</el-descriptions-item>
              <el-descriptions-item label="报告人">{{ arrival.reporterName }} {{ arrival.reporterPhone || '' }}</el-descriptions-item>
              <el-descriptions-item label="接收单位">{{ arrival.receiveOrg || '—' }}</el-descriptions-item>
              <el-descriptions-item label="报告时效">
                <el-tag :type="arrival.overdue ? 'danger' : 'success'">
                  {{ arrival.overdue ? `逾期 ${arrival.overdueHours} 小时` : '按时报告' }}
                </el-tag>
              </el-descriptions-item>
            </el-descriptions>
            <el-button v-if="observation" type="primary" plain style="margin-top:10px"
              @click="router.push('/observations')">查看隔离观察台账 →</el-button>
          </template>
          <div v-else class="muted">该证明尚未登记落地报告（跨省调运到达后 24 小时内须报告）</div>
        </el-card>

        <el-card shadow="never">
          <template #header><b>操作日志</b></template>
          <el-timeline>
            <el-timeline-item v-for="l in logs" :key="l.id" :timestamp="fmtDateTime(l.createdAt)"
              :type="logType(l.action)">
              <b>{{ actionText(l.action) }}</b> · {{ l.operatorName }}
              <div class="muted">{{ l.detail }}</div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <!-- 换车弹窗 -->
    <el-dialog v-model="vehicleVisible" title="中途换车登记" width="520px">
      <el-form :model="vehicleForm" label-width="100px">
        <el-form-item label="原车牌"><el-input :model-value="cert.vehiclePlate || '未登记'" disabled /></el-form-item>
        <el-form-item label="新车牌号" required>
          <el-input v-model="vehicleForm.newPlate" placeholder="如 鲁QD9900" />
        </el-form-item>
        <el-form-item label="驾驶员"><el-input v-model="vehicleForm.driverName" /></el-form-item>
        <el-form-item label="换车原因" required>
          <el-input v-model="vehicleForm.reason" type="textarea" :rows="3" placeholder="如车辆故障、中途转运等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="vehicleVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="submitVehicle">确认登记</el-button>
      </template>
    </el-dialog>

    <!-- 拆证弹窗 -->
    <el-dialog v-model="splitVisible" title="分批拆证" width="860px" @closed="resetSplit">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom:12px"
        :title="`原证 ${cert.certNo} 共 ${cert.animalCount}${cert.unit}，已拆出 ${cert.splitOutCount || 0}${cert.unit}，本次最多可拆 ${available}${cert.unit}。每张分证独立编号、按各自目的地距离重新核定有效期；分证数量合计不得超过可拆余量。`" />
      <el-table :data="splitRows" border size="small">
        <el-table-column label="序号" width="50" type="index" />
        <el-table-column label="拆分数量（{{ cert.unit }}）" width="150">
          <template #default="{ row }">
            <el-input-number v-model="row.count" :min="1" :max="available" controls-position="right" style="width:130px" />
          </template>
        </el-table-column>
        <el-table-column label="承运车牌" width="150">
          <template #default="{ row }"><el-input v-model="row.vehiclePlate" placeholder="车牌" /></template>
        </el-table-column>
        <el-table-column label="驾驶员" width="130">
          <template #default="{ row }"><el-input v-model="row.driverName" placeholder="驾驶员" /></template>
        </el-table-column>
        <el-table-column label="分批目的地" min-width="260">
          <template #default="{ row }">
            <el-cascader v-model="row.destRegionCode" :options="regionTree" :props="cascaderProps"
              placeholder="不选则沿用原目的地" filterable style="width:100%" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70">
          <template #default="{ $index }">
            <el-button link type="danger" :disabled="splitRows.length<=1" @click="splitRows.splice($index,1)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin:10px 0; display:flex; align-items:center; gap:12px">
        <el-button :icon="Plus" @click="addSplitRow">添加一批</el-button>
        <span>合计：<b :style="{ color: splitTotal > available ? '#b42318' : '#1f6f43' }">{{ splitTotal }}</b> / {{ available }} {{ cert.unit }}</span>
      </div>
      <template #footer>
        <el-button @click="splitVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="submitSplit">生成拆分子证</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Printer, Van, Scissor, Delete, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
import http from '../api/http'
import { can } from '../store/auth'
import { animalLabel, useLabel, fmtDate, fmtDateTime, certDerivedStatus, buildRegionTree } from '../utils/dict'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const actionLoading = ref(false)
const cert = ref({})
const children = ref([])
const vehicleChanges = ref([])
const splitRecords = ref([])
const logs = ref([])
const arrival = ref(null)
const observation = ref(null)
const qrUrl = ref('')
const regionTree = ref([])
const regionMap = ref({})

const vehicleVisible = ref(false)
const splitVisible = ref(false)
const vehicleForm = reactive({ newPlate: '', driverName: '', reason: '' })
const splitRows = ref([])

const cascaderProps = { checkStrictly: true, emitPath: false, value: 'value', label: 'label', children: 'children' }

const derived = computed(() => certDerivedStatus(cert.value))
const available = computed(() => (cert.value.animalCount || 0) - (cert.value.splitOutCount || 0))
const splitTotal = computed(() => splitRows.value.reduce((s, r) => s + (Number(r.count) || 0), 0))

function parseDetail(json) {
  try { return JSON.parse(json || '[]') } catch { return [] }
}

function actionText(a) {
  return { ISSUE: '出证', VEHICLE_CHANGE: '换车登记', SPLIT: '拆证', SPLIT_CHILD: '拆分子证生成', VOID: '作废', ARRIVAL: '落地报告' }[a] || a
}
function logType(a) {
  if (a === 'VOID') return 'danger'
  if (a === 'SPLIT' || a === 'SPLIT_CHILD') return 'warning'
  if (a === 'ARRIVAL') return 'success'
  return 'primary'
}

async function load() {
  loading.value = true
  try {
    const [data, regions] = await Promise.all([
      http.get(`/certificates/${route.params.id}`),
      http.get('/meta/regions')
    ])
    cert.value = data.cert
    children.value = data.children || []
    vehicleChanges.value = data.vehicleChanges || []
    splitRecords.value = data.splitRecords || []
    logs.value = data.logs || []
    arrival.value = data.arrival || null
    observation.value = data.observation || null
    regionTree.value = buildRegionTree(regions)
    regionMap.value = Object.fromEntries(regions.map((r) => [r.code, r]))
    if (cert.value.qrPayload) {
      qrUrl.value = await QRCode.toDataURL(cert.value.qrPayload, { width: 160, margin: 1 })
    }
  } finally {
    loading.value = false
  }
}

function doPrint() {
  window.print()
}

function openVehicle() {
  vehicleForm.newPlate = ''
  vehicleForm.driverName = cert.value.driverName || ''
  vehicleForm.reason = ''
  vehicleVisible.value = true
}

async function submitVehicle() {
  if (!vehicleForm.newPlate.trim() || !vehicleForm.reason.trim()) {
    ElMessage.warning('请填写新车牌号和换车原因')
    return
  }
  actionLoading.value = true
  try {
    await http.post(`/certificates/${cert.value.id}/vehicle-change`, { ...vehicleForm })
    ElMessage.success('换车登记成功，证明继续有效')
    vehicleVisible.value = false
    load()
  } finally {
    actionLoading.value = false
  }
}

function openSplit() {
  splitRows.value = [{ count: Math.min(available.value, 10), vehiclePlate: '', driverName: '', destRegionCode: null }]
  splitVisible.value = true
}
function addSplitRow() {
  splitRows.value.push({ count: 1, vehiclePlate: '', driverName: '', destRegionCode: null })
}
function resetSplit() {
  splitRows.value = []
}

async function submitSplit() {
  if (splitTotal.value <= 0) return ElMessage.warning('请填写拆分数量')
  if (splitTotal.value > available.value) return ElMessage.error(`合计 ${splitTotal.value} 超过可拆 ${available.value}`)
  const items = splitRows.value.map((r) => {
    const reg = r.destRegionCode ? regionMap.value[r.destRegionCode] : null
    const provCode = reg ? reg.code.slice(0, 2) + '0000' : cert.value.destRegionCode?.slice(0, 2) + '0000'
    const prov = regionMap.value[provCode]
    return {
      count: Number(r.count),
      vehiclePlate: r.vehiclePlate || null,
      driverName: r.driverName || null,
      destRegionCode: reg ? reg.code : null,
      destRegionName: reg ? reg.name : null,
      destProvinceCode: provCode,
      destProvinceName: prov ? prov.name : cert.value.destProvinceName,
      distanceKm: null
    }
  })
  actionLoading.value = true
  try {
    const kids = await http.post(`/certificates/${cert.value.id}/split`, { items })
    ElMessage.success(`已生成 ${kids.length} 张分证`)
    splitVisible.value = false
    load()
  } finally {
    actionLoading.value = false
  }
}

async function doVoid() {
  const { value } = await ElMessageBox.prompt('请填写作废原因（作废后证明失效，留痕可查）', '作废证明', {
    confirmButtonText: '确认作废', cancelButtonText: '取消', type: 'error',
    inputValidator: (v) => (v && v.trim() ? true : '作废原因不能为空')
  })
  await http.post(`/certificates/${cert.value.id}/void`, { reason: value })
  ElMessage.success('证明已作废')
  load()
}

onMounted(load)
</script>

<style scoped>
.detail-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.head-title {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.head-title h2 { margin: 0; font-size: 18px; color: #16352a; }
.head-actions { margin-left: auto; display: flex; gap: 8px; flex-wrap: wrap; }
.mb12 { margin-bottom: 12px; }
.cert-table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 6px;
  font-size: 14px;
}
.cert-table th,
.cert-table td {
  border: 1px solid #d9c9a8;
  padding: 9px 12px;
  text-align: left;
  vertical-align: middle;
}
.cert-table th {
  background: #f7efdd;
  width: 110px;
  white-space: nowrap;
  color: #6b4f1d;
  font-weight: 700;
}
.cert-foot {
  margin-top: 12px;
  font-size: 12px;
  color: #8a7a55;
  text-align: right;
}
</style>
