<template>
  <el-card>
    <div class="search-bar">
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="load">
        <el-option v-for="(v, k) in CERT_STATUS_MAP" :key="k" :label="v.label" :value="k" />
      </el-select>
      <el-input v-model="certNo" placeholder="证明编号" clearable style="width: 240px" @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="certNo" label="证明编号" min-width="210" />
      <el-table-column label="类型" width="150">
        <template #default="{ row }">
          <el-tag :type="dictType(CERT_TYPE_MAP, row.certType)">{{ dictLabel(CERT_TYPE_MAP, row.certType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="animalCategory" label="种类" width="90" />
      <el-table-column label="数量" width="90">
        <template #default="{ row }">{{ row.quantity }} {{ row.unit }}</template>
      </el-table-column>
      <el-table-column label="用途" width="90">
        <template #default="{ row }">{{ PURPOSE_MAP[row.purpose] }}</template>
      </el-table-column>
      <el-table-column prop="vehicleNo" label="车牌号" width="110" />
      <el-table-column label="有效期至" min-width="160">
        <template #default="{ row }">
          <span :class="{ 'block-tag': isExpired(row) }">{{ fmt(row.validUntil) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="dictType(CERT_STATUS_MAP, row.status)">{{ dictLabel(CERT_STATUS_MAP, row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canSplit(row)" link type="primary" @click="openSplit(row)">拆分</el-button>
          <el-button v-if="row.status === 'NORMAL' && canOperate" link type="danger" @click="doRevoke(row)">作废</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="splitDialog" title="中途换车/分批拆分出证" width="720px">
      <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px"
                :title="`原证 ${source?.certNo}，数量 ${source?.quantity} ${source?.unit}；各小证数量之和必须等于原证数量，原证将置为“已拆分”`" />
      <el-form label-width="130px">
        <el-form-item label="剩余运输距离(公里)">
          <el-input-number v-model="splitDistance" :min="1" :step="100" style="width: 220px" />
          <span class="tip">小证按该距离重新核定有效期</span>
        </el-form-item>
      </el-form>
      <el-table :data="splitItems" border size="small">
        <el-table-column label="序号" width="60" type="index" />
        <el-table-column label="数量" width="140">
          <template #default="{ row }">
            <el-input-number v-model="row.quantity" :min="1" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="新车牌号" min-width="140">
          <template #default="{ row }"><el-input v-model="row.vehicleNo" size="small" /></template>
        </el-table-column>
        <el-table-column label="承运单位" min-width="140">
          <template #default="{ row }"><el-input v-model="row.carrier" size="small" /></template>
        </el-table-column>
        <el-table-column label="目的地(可选)" min-width="160">
          <template #default="{ row }"><el-input v-model="row.destinationAddress" size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ $index }">
            <el-button link type="danger" @click="splitItems.splice($index, 1)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 10px; display: flex; justify-content: space-between; align-items: center">
        <el-button @click="splitItems.push({ quantity: 1, vehicleNo: '', carrier: '', destinationAddress: '' })">
          增加一批
        </el-button>
        <span>合计：<b :class="totalMatch ? '' : 'block-tag'">{{ splitTotal }}</b> / {{ source?.quantity }}</span>
      </div>
      <template #footer>
        <el-button @click="splitDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!totalMatch" @click="submitSplit">确认拆分</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCerts, splitCert, revokeCert } from '../api'
import { CERT_STATUS_MAP, CERT_TYPE_MAP, PURPOSE_MAP, dictLabel, dictType } from '../utils/dict'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const canOperate = computed(() => userStore.isVet || userStore.isAdmin)

const rows = ref([])
const loading = ref(false)
const status = ref('')
const certNo = ref('')

const splitDialog = ref(false)
const source = ref(null)
const splitDistance = ref(300)
const splitItems = ref([])
const splitTotal = computed(() => splitItems.value.reduce((s, i) => s + (Number(i.quantity) || 0), 0))
const totalMatch = computed(() => source.value && splitTotal.value === source.value.quantity)

function fmt(t) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}
function isExpired(row) {
  return row.validUntil && new Date(row.validUntil) < new Date()
}
function canSplit(row) {
  return row.status === 'NORMAL' && !isExpired(row) && canOperate.value
}

async function load() {
  loading.value = true
  try {
    rows.value = await listCerts({ status: status.value || undefined, certNo: certNo.value || undefined })
  } finally {
    loading.value = false
  }
}

function openSplit(row) {
  source.value = row
  splitDistance.value = row.distanceKm || 300
  splitItems.value = [{ quantity: row.quantity, vehicleNo: '', carrier: '', destinationAddress: '' }]
  splitDialog.value = true
}

async function submitSplit() {
  const generated = await splitCert({
    sourceCertId: source.value.id,
    distanceKm: splitDistance.value,
    items: splitItems.value
  })
  ElMessage.success(`拆分完成，生成 ${generated.length} 张新证明，原证已置为已拆分`)
  splitDialog.value = false
  load()
}

async function doRevoke(row) {
  const { value } = await ElMessageBox.prompt('请输入作废原因', '证明作废', {
    confirmButtonText: '确认作废', cancelButtonText: '取消', inputType: 'textarea',
    inputValue: '手动作废'
  })
  await revokeCert(row.id, value)
  ElMessage.success('已作废')
  load()
}

onMounted(load)
</script>

<style scoped>
.tip { color: #909399; font-size: 13px; margin-left: 8px; }
</style>
