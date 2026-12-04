<template>
  <el-card>
    <div class="toolbar">
      <el-radio-group v-model="statusFilter" @change="load">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button label="ACTIVE">封锁中</el-radio-button>
        <el-radio-button label="LIFTED">已解除</el-radio-button>
      </el-radio-group>
      <el-button v-if="userStore.isAdmin" type="success" @click="openAdd">登记疫区/受威胁区</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column label="县" min-width="170">
        <template #default="{ row }">{{ row.countyName }}（{{ row.countyCode }}）</template>
      </el-table-column>
      <el-table-column label="等级" width="140">
        <template #default="{ row }">
          <el-tag :type="dictType(AREA_LEVEL_MAP, row.level)">{{ dictLabel(AREA_LEVEL_MAP, row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="diseaseName" label="疫病名称" width="120" />
      <el-table-column prop="blockScope" label="封锁范围" min-width="150" />
      <el-table-column label="封锁开始" min-width="150">
        <template #default="{ row }">{{ fmt(row.blockStartTime) }}</template>
      </el-table-column>
      <el-table-column label="预计解除" min-width="150">
        <template #default="{ row }">{{ fmt(row.expectedLiftTime) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="dictType(AREA_STATUS_MAP, row.status)">{{ dictLabel(AREA_STATUS_MAP, row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="userStore.isAdmin" label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="row.status === 'ACTIVE'" link type="success" @click="lift(row)">登记解除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑封锁记录' : '登记疫区/受威胁区'" width="600px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="县代码"><el-input v-model="form.countyCode" /></el-form-item>
        <el-form-item label="县名称"><el-input v-model="form.countyName" /></el-form-item>
        <el-form-item label="等级">
          <el-radio-group v-model="form.level">
            <el-radio value="EPIDEMIC">疫区(封锁区)</el-radio>
            <el-radio value="THREATENED">受威胁区</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="疫病名称"><el-input v-model="form.diseaseName" /></el-form-item>
        <el-form-item label="封锁范围"><el-input v-model="form.blockScope" /></el-form-item>
        <el-form-item label="封锁开始时间">
          <el-date-picker v-model="form.blockStartTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          style="width: 100%" />
        </el-form-item>
        <el-form-item label="预计解除时间">
          <el-date-picker v-model="form.expectedLiftTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ACTIVE">封锁中</el-radio>
            <el-radio value="LIFTED">已解除</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAreas, saveArea } from '../../api'
import { AREA_LEVEL_MAP, AREA_STATUS_MAP, dictLabel, dictType } from '../../utils/dict'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const rows = ref([])
const loading = ref(false)
const statusFilter = ref('ACTIVE')
const dialog = ref(false)
const form = reactive({})

function fmt(t) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}

async function load() {
  loading.value = true
  try {
    rows.value = await listAreas(statusFilter.value || undefined)
  } finally {
    loading.value = false
  }
}
function openAdd() {
  Object.assign(form, {
    id: null, countyCode: '', countyName: '', level: 'EPIDEMIC', diseaseName: '',
    blockScope: '全县范围', blockStartTime: '', expectedLiftTime: '', status: 'ACTIVE', remark: ''
  })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, row)
  dialog.value = true
}
async function lift(row) {
  await ElMessageBox.confirm(`确认「${row.countyName}」封锁已解除？解除后规则 R1 不再阻断调出`, '登记解除', {
    type: 'warning'
  })
  await saveArea({ ...row, status: 'LIFTED', actualLiftTime: new Date().toISOString().substring(0, 19) })
  ElMessage.success('已登记解除')
  load()
}
async function submit() {
  if (!form.countyCode) {
    ElMessage.warning('县代码不能为空')
    return
  }
  await saveArea({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
onMounted(load)
</script>
