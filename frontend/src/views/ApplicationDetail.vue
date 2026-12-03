<template>
  <div class="page-container" v-loading="loading">
    <div class="detail-head">
      <el-button :icon="ArrowLeft" @click="router.push('/applications')">返回列表</el-button>
      <div class="head-title">
        <h2>{{ app.applyNo }}</h2>
        <el-tag :type="APP_STATUS[app.status]?.type || 'info'" size="large">{{ APP_STATUS[app.status]?.label || app.status }}</el-tag>
      </div>
      <div class="head-actions">
        <el-button v-if="app.status==='SUBMITTED' && can('VET','ADMIN')" type="success" @click="doAccept">受理</el-button>
        <el-button v-if="['ACCEPTED','INSPECTED'].includes(app.status) && can('VET','ADMIN')" type="primary"
          :icon="EditPen" @click="openInspect">现场检疫录入</el-button>
        <el-button v-if="app.status==='INSPECTED' && can('VET','ADMIN')" type="danger" :icon="Stamp" @click="doIssue">
          校验并出证
        </el-button>
        <el-button v-if="app.status==='SUBMITTED' && can('FARMER','ADMIN')" @click="router.push(`/applications/edit/${app.id}`)">编辑</el-button>
        <el-button v-if="app.status==='SUBMITTED' && can('FARMER','ADMIN')" type="warning" @click="doCancel">撤销</el-button>
        <el-button v-if="app.status==='ISSUED' && app.certId" type="primary" plain @click="router.push(`/certificates/${app.certId}`)">
          查看检疫证明 <el-icon><Right /></el-icon>
        </el-button>
      </div>
    </div>

    <el-alert v-if="app.status==='REJECTED'" type="error" :closable="false" show-icon class="mb12"
      :title="`不予出证：${app.rejectReason || '规则校验未通过'}`" />

    <el-row :gutter="12">
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" class="mb12">
          <template #header><b>申报信息</b></template>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="养殖户">{{ app.farmerName }}（{{ app.farmName || '—' }}）</el-descriptions-item>
            <el-descriptions-item label="畜种数量">{{ animalLabel(app.animalType) }} {{ app.animalCount }} {{ app.unit }} · {{ useLabel(app.useType) }}</el-descriptions-item>
            <el-descriptions-item label="产地">{{ app.originProvinceName }}{{ app.originRegionName }}<div class="muted">{{ app.originAddress }}</div></el-descriptions-item>
            <el-descriptions-item label="目的地">{{ app.destProvinceName }}{{ app.destRegionName }}<div class="muted">{{ app.destAddress }}</div></el-descriptions-item>
            <el-descriptions-item label="运输里程">{{ app.distanceKm }} km（{{ app.originProvinceCode === app.destProvinceCode ? '省内，动物B' : '跨省，动物A' }}）</el-descriptions-item>
            <el-descriptions-item label="接收备案号">{{ app.destConfirmNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="运输">{{ app.transportMode || '—' }} · {{ app.vehiclePlate || '未登记' }} · {{ app.driverName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="承运单位">{{ app.carrierName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="申报时间">{{ fmtDateTime(app.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="计划出栏">{{ fmtDateTime(app.plannedDepartAt) }}</el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">{{ app.applyRemark || '—' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card shadow="never">
          <template #header>
            <div class="panel-head">
              <b>规则校验报告</b>
              <el-tag v-if="app.checkReport" :type="app.checkReport.passed ? 'success' : 'danger'">
                {{ app.checkReport.summary }}
              </el-tag>
            </div>
          </template>
          <div v-if="!app.checkReport" class="muted" style="padding:12px 0">
            尚未进行现场检疫规则校验。官方兽医受理后点击「现场检疫录入」，系统将自动校验疫区封锁、目的地准入、种乳检测、有效期等规则。
          </div>
          <template v-else>
            <el-alert :title="app.checkReport.summary" :type="app.checkReport.passed ? 'success' : 'error'"
              :closable="false" show-icon style="margin-bottom:10px" />
            <div v-for="item in app.checkReport.items" :key="item.code + item.name" :class="['rule-item', 'rule-' + item.level]">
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
          </template>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="9">
        <el-card shadow="never" class="mb12">
          <template #header><b>办理流程</b></template>
          <el-timeline>
            <el-timeline-item :timestamp="fmtDateTime(app.createdAt)" type="primary" placement="top">
              养殖户申报出栏（{{ app.applyNo }}）
            </el-timeline-item>
            <el-timeline-item :timestamp="fmtDateTime(app.acceptedAt)" :type="app.acceptedAt ? 'success' : 'info'" placement="top">
              监督所受理<span v-if="app.acceptUserName"> · {{ app.acceptUserName }}</span>
              <div v-if="!app.acceptedAt" class="muted">待受理</div>
            </el-timeline-item>
            <el-timeline-item :timestamp="fmtDateTime(app.inspectedAt)" :type="app.inspectedAt ? (app.clinicalPass ? 'success' : 'danger') : 'info'" placement="top">
              官方兽医现场检疫<span v-if="app.inspectUserName"> · {{ app.inspectUserName }}</span>
              <div v-if="app.inspectedAt">临床结论：{{ app.clinicalPass ? '合格' : '不合格' }}{{ app.clinicalNote ? '（' + app.clinicalNote + '）' : '' }}</div>
              <div v-else class="muted">待现场检疫</div>
            </el-timeline-item>
            <el-timeline-item :timestamp="app.certNo ? fmtDateTime(app.updatedAt) : ''" :type="app.status==='ISSUED' ? 'success' : 'info'" placement="top">
              出具检疫证明
              <div v-if="app.certNo">证明编号：<el-link type="primary" @click="router.push(`/certificates/${app.certId}`)">{{ app.certNo }}</el-link></div>
              <div v-else class="muted">待出证</div>
            </el-timeline-item>
          </el-timeline>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>关联检测报告</b></template>
          <div v-if="linkedReports.length === 0" class="muted">未关联检测报告（屠宰用途以临床检查为主；种用/乳用必须关联合格报告）</div>
          <el-table :data="linkedReports" size="small">
            <el-table-column prop="reportNo" label="报告号" width="130" />
            <el-table-column label="项目">
              <template #default="{ row }">
                <el-tag v-for="it in row.itemList" :key="it" size="small" style="margin:2px">{{ it }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="70">
              <template #default="{ row }">
                <el-tag :type="row.result==='PASS' ? 'success' : 'danger'" size="small">{{ row.result==='PASS' ? '合格' : '不合格' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="日期" width="95">
              <template #default="{ row }">{{ fmtDate(row.reportDate) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 现场检疫录入 -->
    <el-dialog v-model="inspectVisible" title="官方兽医现场检疫录入" width="640px">
      <el-form :model="inspectForm" label-width="120px">
        <el-form-item label="临床检查结论" required>
          <el-radio-group v-model="inspectForm.clinicalPass">
            <el-radio :value="true">合格（群体健康、无疫病症状）</el-radio>
            <el-radio :value="false">不合格（发现异常）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="检查情况记录">
          <el-input v-model="inspectForm.clinicalNote" type="textarea" :rows="3"
            placeholder="体温抽检、精神状态、采食、体表/排泄物等检查情况" />
        </el-form-item>
        <el-form-item label="检测报告关联">
          <el-select v-model="inspectForm.testReportIds" multiple filterable style="width:100%"
            placeholder="种用/乳用必选；可多选覆盖全部必检项目">
            <el-option v-for="r in reports" :key="r.id" :value="r.id"
              :label="`${r.reportNo}｜${animalLabel(r.animalType)}｜${r.itemList.join('/')}｜${fmtDate(r.reportDate)}｜${r.result==='PASS'?'合格':'不合格'}`" />
          </el-select>
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon
          title="提交后系统立即运行规则引擎：疫区封锁、目的地接收、种乳检测有效期、距离有效期等；存在阻断项时单据退回「已受理」并展示原因，补正后可再次提交。" />
      </el-form>
      <template #footer>
        <el-button @click="inspectVisible = false">取消</el-button>
        <el-button type="primary" :loading="inspecting" @click="submitInspect">提交检疫结果并校验</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, EditPen, Stamp, Right } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { can } from '../store/auth'
import { APP_STATUS, animalLabel, useLabel, fmtDateTime, fmtDate } from '../utils/dict'

const route = useRoute()
const router = useRouter()
const app = ref({})
const reports = ref([])
const loading = ref(false)
const inspectVisible = ref(false)
const inspecting = ref(false)
const inspectForm = reactive({ clinicalPass: true, clinicalNote: '', testReportIds: [] })

const linkedIds = computed(() => String(app.value.testReportIdsCsv || '').split(',').map((s) => Number(s.trim())).filter(Boolean))
const linkedReports = computed(() => reports.value.filter((r) => linkedIds.value.includes(r.id)))

function levelText(l) {
  return { BLOCK: '阻断', WARN: '提示', PASS: '通过', INFO: '告知' }[l] || l
}

async function load() {
  loading.value = true
  try {
    const [a, rs] = await Promise.all([
      http.get(`/applications/${route.params.id}`),
      http.get('/test-reports')
    ])
    app.value = a
    reports.value = rs
    inspectForm.clinicalPass = a.clinicalPass ?? true
    inspectForm.clinicalNote = a.clinicalNote || ''
    inspectForm.testReportIds = linkedIds.value
  } finally {
    loading.value = false
  }
}

function openInspect() {
  inspectForm.clinicalPass = app.value.clinicalPass ?? true
  inspectForm.clinicalNote = app.value.clinicalNote || ''
  inspectForm.testReportIds = linkedIds.value
  inspectVisible.value = true
}

async function submitInspect() {
  inspecting.value = true
  try {
    const updated = await http.post(`/applications/${app.value.id}/inspect`, { ...inspectForm })
    app.value = updated
    inspectVisible.value = false
    if (updated.status === 'INSPECTED') {
      ElMessage.success('规则校验通过，可出证')
    } else {
      ElMessage.warning('仍存在阻断规则，请查看校验报告并补正后重新提交')
    }
  } finally {
    inspecting.value = false
  }
}

async function doAccept() {
  await ElMessageBox.confirm('确认受理该申报？', '受理', { type: 'info' })
  app.value = await http.post(`/applications/${app.value.id}/accept`)
  ElMessage.success('已受理')
}

async function doCancel() {
  await ElMessageBox.confirm('确定撤销该申报？', '撤销', { type: 'warning' })
  await http.post(`/applications/${app.value.id}/cancel`)
  ElMessage.success('已撤销')
  load()
}

async function doIssue() {
  await ElMessageBox.confirm('出证前将再次实时校验全部规则，确认出证？', '出证确认', { type: 'warning' })
  const cert = await http.post(`/applications/${app.value.id}/issue`)
  ElMessage.success(`出证成功：${cert.certNo}`)
  router.push(`/certificates/${cert.id}`)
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
}
.head-title h2 {
  margin: 0;
  font-size: 19px;
  color: #16352a;
}
.head-actions {
  margin-left: auto;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.mb12 { margin-bottom: 12px; }
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
