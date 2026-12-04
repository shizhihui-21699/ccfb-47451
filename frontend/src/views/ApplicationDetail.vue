<template>
  <div v-loading="loading">
    <el-page-header @back="$router.back()" title="返回" :content="`申报单 ${app.appNo || ''}`" style="margin-bottom: 12px" />

    <el-card>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="申报编号">{{ app.appNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="dictType(APP_STATUS_MAP, app.status)">{{ dictLabel(APP_STATUS_MAP, app.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="用途">
          <el-tag v-if="app.purpose === 'BREEDING' || app.purpose === 'DAIRY'" type="warning">
            {{ PURPOSE_MAP[app.purpose] }}（须实验室检测）
          </el-tag>
          <span v-else>{{ PURPOSE_MAP[app.purpose] }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="产地">{{ app.originCountyName }}（{{ app.originCountyCode }}）</el-descriptions-item>
        <el-descriptions-item label="动物种类">{{ app.animalCategory }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ app.quantity }} {{ app.unit }}</el-descriptions-item>
        <el-descriptions-item label="调运类型">
          <el-tag :type="isCross ? 'danger' : 'success'">{{ isCross ? '跨省（动物A证）' : '省内（动物B证）' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="目的地" :span="2">
          {{ app.destinationProvince || '' }} {{ app.destinationAddress || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="养殖场地址" :span="3">{{ app.farmAddress }}</el-descriptions-item>
        <el-descriptions-item v-if="app.rejectReason" label="驳回原因" :span="3">
          <span style="color: #f56c6c">{{ app.rejectReason }}</span>
        </el-descriptions-item>
      </el-descriptions>

      <div class="action-bar">
        <template v-if="app.status === 'SUBMITTED' && (userStore.isVet || userStore.isAdmin)">
          <el-button type="primary" @click="doAccept">受理</el-button>
          <el-button type="danger" @click="doReject">不予受理</el-button>
        </template>
        <template v-if="app.status === 'ACCEPTED' && (userStore.isVet || userStore.isAdmin)">
          <el-button type="primary" @click="quarantineDialog = true">登记现场检疫</el-button>
        </template>
        <template v-if="app.status === 'QUARANTINED' && (userStore.isVet || userStore.isAdmin)">
          <el-button @click="runPrecheck">规则预检</el-button>
          <el-button type="success" @click="issueDialog = true">出具检疫证明</el-button>
        </template>
      </div>
    </el-card>

    <el-tabs style="margin-top: 12px">
      <el-tab-pane label="规则预检">
        <el-card>
          <div class="search-bar">
            <el-input-number v-model="precheckDistance" :min="1" :step="100" placeholder="预估距离(公里)"
                             style="width: 200px" />
            <el-button type="primary" @click="runPrecheck">执行预检</el-button>
            <span class="tip">预检不落库，用于申报后提前发现阻断项</span>
          </div>
          <el-empty v-if="!precheckResult" description="尚未执行预检" />
          <el-alert v-else :title="precheckResult.blocked ? '存在阻断项，当前不能出证' : '无硬性阻断项，可以继续办理'"
                    :type="precheckResult.blocked ? 'error' : 'success'" :closable="false" show-icon
                    style="margin-bottom: 10px" />
          <el-table v-if="precheckResult" :data="precheckResult.issues" border size="small">
            <el-table-column prop="ruleCode" label="规则" width="200" />
            <el-table-column prop="ruleName" label="名称" width="150" />
            <el-table-column label="级别" width="100">
              <template #default="{ row }">
                <el-tag :type="row.blocking ? 'danger' : 'warning'">{{ row.blocking ? '阻断' : '提示' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="说明" min-width="320" />
          </el-table>
          <div v-if="precheckResult && precheckResult.issues.length === 0" class="tip">全部规则通过，无任何提示</div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="现场检疫记录">
        <el-card>
          <el-table :data="quarantineRecords" border size="small">
            <el-table-column prop="quarantineTime" label="检疫时间" min-width="160">
              <template #default="{ row }">{{ fmt(row.quarantineTime) }}</template>
            </el-table-column>
            <el-table-column prop="quarantinePlace" label="检疫地点" min-width="140" />
            <el-table-column label="临床检查" width="100">
              <template #default="{ row }">
                <el-tag :type="row.clinicalResult === 'QUALIFIED' ? 'success' : 'danger'">
                  {{ row.clinicalResult === 'QUALIFIED' ? '合格' : '不合格' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="检疫结论" width="100">
              <template #default="{ row }">
                <el-tag :type="row.conclusion === 'QUALIFIED' ? 'success' : 'danger'">
                  {{ row.conclusion === 'QUALIFIED' ? '合格' : '不合格' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="checkItems" label="检查项目" min-width="180" />
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane :label="testTabLabel">
        <el-card>
          <div v-if="userStore.isVet || userStore.isAdmin" class="toolbar">
            <span class="tip">种用/乳用动物须登记实验室检测合格报告，出证规则 R3 强制校验</span>
            <el-button type="primary" @click="testDialog = true">登记检测报告</el-button>
          </div>
          <el-table :data="testReports" border size="small">
            <el-table-column prop="reportNo" label="报告编号" min-width="150" />
            <el-table-column label="用途" width="90">
              <template #default="{ row }">{{ PURPOSE_MAP[row.animalPurpose] }}</template>
            </el-table-column>
            <el-table-column prop="testItems" label="检测项目" min-width="180" />
            <el-table-column prop="labName" label="检测机构" min-width="140" />
            <el-table-column prop="reportDate" label="报告日期" width="120" />
            <el-table-column label="结果" width="90">
              <template #default="{ row }">
                <el-tag :type="row.result === 'QUALIFIED' ? 'success' : 'danger'">
                  {{ row.result === 'QUALIFIED' ? '合格' : '不合格' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="检疫证明">
        <el-card>
          <el-table :data="certs" border size="small" empty-text="尚未出证">
            <el-table-column prop="certNo" label="证明编号" min-width="210" />
            <el-table-column label="类型" width="140">
              <template #default="{ row }">
                <el-tag :type="dictType(CERT_TYPE_MAP, row.certType)">{{ dictLabel(CERT_TYPE_MAP, row.certType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="数量" width="90">
              <template #default="{ row }">{{ row.quantity }} {{ row.unit }}</template>
            </el-table-column>
            <el-table-column label="有效期" min-width="280">
              <template #default="{ row }">
                {{ fmt(row.validFrom) }} 至 {{ fmt(row.validUntil) }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="dictType(CERT_STATUS_MAP, row.status)">{{ dictLabel(CERT_STATUS_MAP, row.status) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 现场检疫登记 -->
    <el-dialog v-model="quarantineDialog" title="现场检疫登记" width="560px">
      <el-form :model="qForm" label-width="110px">
        <el-form-item label="官方兽医">
          <el-select v-model="qForm.vetId" style="width: 100%">
            <el-option v-for="v in vets" :key="v.id" :label="`${v.name}（${v.certNo || ''}）`" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="检疫地点">
          <el-input v-model="qForm.quarantinePlace" :placeholder="app.farmAddress" />
        </el-form-item>
        <el-form-item label="临床检查">
          <el-radio-group v-model="qForm.clinicalResult">
            <el-radio value="QUALIFIED">合格</el-radio>
            <el-radio value="UNQUALIFIED">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="是否需实验室">
          <el-switch v-model="qForm.labRequired" />
        </el-form-item>
        <el-form-item label="检疫结论">
          <el-radio-group v-model="qForm.conclusion">
            <el-radio value="QUALIFIED">合格</el-radio>
            <el-radio value="UNQUALIFIED">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="检查项目">
          <el-input v-model="qForm.checkItems" type="textarea" :rows="2"
                    placeholder="如：群体检查、个体检查、口鼻蹄部视诊、体温检测" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="quarantineDialog = false">取消</el-button>
        <el-button type="primary" @click="submitQuarantine">提交</el-button>
      </template>
    </el-dialog>

    <!-- 检测报告登记 -->
    <el-dialog v-model="testDialog" title="种用/乳用检测报告登记" width="560px">
      <el-form :model="tForm" label-width="110px">
        <el-form-item label="报告编号">
          <el-input v-model="tForm.reportNo" />
        </el-form-item>
        <el-form-item label="对应用途">
          <el-radio-group v-model="tForm.animalPurpose">
            <el-radio value="BREEDING">种用</el-radio>
            <el-radio value="DAIRY">乳用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="检测项目">
          <el-input v-model="tForm.testItems" placeholder="如：布鲁氏菌病、结核病、口蹄疫等" />
        </el-form-item>
        <el-form-item label="检测机构">
          <el-input v-model="tForm.labName" />
        </el-form-item>
        <el-form-item label="报告日期">
          <el-date-picker v-model="tForm.reportDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="检测结果">
          <el-radio-group v-model="tForm.result">
            <el-radio value="QUALIFIED">合格</el-radio>
            <el-radio value="UNQUALIFIED">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="testDialog = false">取消</el-button>
        <el-button type="primary" @click="submitTest">提交</el-button>
      </template>
    </el-dialog>

    <!-- 出证 -->
    <el-dialog v-model="issueDialog" title="出具检疫证明" width="560px">
      <el-alert type="info" :closable="false" show-icon
                :title="`本单为${isCross ? '跨省调运，出具动物A证' : '省内调运，出具动物B证'}；提交时规则引擎将再次全量校验`"
                style="margin-bottom: 12px" />
      <el-form :model="iForm" label-width="120px">
        <el-form-item label="官方兽医">
          <el-select v-model="iForm.vetId" style="width: 100%">
            <el-option v-for="v in vets" :key="v.id" :label="`${v.name}（${v.certNo || ''}）`" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="运输距离(公里)" required>
          <el-input-number v-model="iForm.distanceKm" :min="1" :step="100" style="width: 100%" />
          <div class="tip">系统按距离核定有效期，并夹在配置的上下限之间</div>
        </el-form-item>
        <el-form-item label="承运单位">
          <el-input v-model="iForm.carrier" />
        </el-form-item>
        <el-form-item label="车牌/运输工具号">
          <el-input v-model="iForm.vehicleNo" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="issueDialog = false">取消</el-button>
        <el-button type="success" @click="submitIssue">确认出证</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getApplication, acceptApplication, rejectApplication, quarantine, listQuarantine,
  addTestReport, listTestReports, precheck, issueCert, certsByApp, listVets
} from '../api'
import { APP_STATUS_MAP, CERT_TYPE_MAP, CERT_STATUS_MAP, PURPOSE_MAP,
  dictLabel, dictType } from '../utils/dict'
import { useUserStore } from '../store/user'

const route = useRoute()
const userStore = useUserStore()
const appId = route.params.id

const loading = ref(false)
const app = ref({})
const vets = ref([])
const quarantineRecords = ref([])
const testReports = ref([])
const certs = ref([])
const precheckResult = ref(null)
const precheckDistance = ref(500)

const quarantineDialog = ref(false)
const testDialog = ref(false)
const issueDialog = ref(false)

const qForm = reactive({ vetId: null, quarantinePlace: '', clinicalResult: 'QUALIFIED',
  labRequired: false, conclusion: 'QUALIFIED', checkItems: '' })
const tForm = reactive({ reportNo: '', animalPurpose: 'BREEDING', testItems: '',
  labName: '', reportDate: '', result: 'QUALIFIED' })
const iForm = reactive({ vetId: null, distanceKm: 500, carrier: '', vehicleNo: '' })

const isCross = computed(() => app.value.destinationProvince && app.value.originCountyCode
  && app.value.destinationProvince !== app.value.originCountyCode.substring(0, 2))
const testTabLabel = computed(() =>
  (app.value.purpose === 'BREEDING' || app.value.purpose === 'DAIRY') ? '检测报告（必查）' : '检测报告')

function fmt(t) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}

async function loadAll() {
  loading.value = true
  try {
    const [a, q, t, c, v] = await Promise.all([
      getApplication(appId), listQuarantine(appId), listTestReports(appId),
      certsByApp(appId), listVets()
    ])
    app.value = a
    quarantineRecords.value = q
    testReports.value = t
    certs.value = c
    vets.value = v
    if (v[0]) {
      qForm.vetId = v[0].id
      iForm.vetId = v[0].id
    }
  } finally {
    loading.value = false
  }
}

async function doAccept() {
  await acceptApplication(appId)
  ElMessage.success('已受理')
  loadAll()
}

async function doReject() {
  const { value } = await ElMessageBox.prompt('请输入不予受理原因', '不予受理', {
    confirmButtonText: '确认驳回', cancelButtonText: '取消', inputType: 'textarea',
    inputValidator: (v) => (v && v.trim() ? true : '原因不能为空')
  })
  await rejectApplication(appId, value)
  ElMessage.success('已驳回')
  loadAll()
}

async function runPrecheck() {
  precheckResult.value = await precheck(appId, precheckDistance.value || null)
}

async function submitQuarantine() {
  await quarantine(appId, { ...qForm })
  ElMessage.success('检疫记录已提交')
  quarantineDialog.value = false
  loadAll()
}

async function submitTest() {
  if (!tForm.reportNo) {
    ElMessage.warning('请填写报告编号')
    return
  }
  await addTestReport(appId, { ...tForm })
  ElMessage.success('检测报告已登记')
  testDialog.value = false
  loadAll()
}

async function submitIssue() {
  try {
    const cert = await issueCert({ applicationId: Number(appId), ...iForm })
    ElMessage.success(`出证成功：${cert.certNo}`)
    issueDialog.value = false
    loadAll()
  } catch (e) {
    // 阻断信息已由拦截器提示，同时刷新预检结果帮助定位
    runPrecheck()
  }
}

onMounted(loadAll)
</script>

<style scoped>
.action-bar { margin-top: 14px; display: flex; gap: 10px; }
.tip { color: #909399; font-size: 13px; }
</style>
