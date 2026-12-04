<template>
  <el-card>
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="按名称搜索" clearable style="width: 240px" @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button v-if="userStore.isAdmin" type="success" @click="openAdd">新增养殖户</el-button>
    </div>
    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="name" label="名称" min-width="160" />
      <el-table-column prop="idCard" label="身份证/统一信用代码" min-width="180" />
      <el-table-column prop="phone" label="联系电话" width="140" />
      <el-table-column prop="address" label="地址" min-width="200" />
      <el-table-column label="所在县" min-width="160">
        <template #default="{ row }">{{ row.countyName }}（{{ row.countyCode }}）</template>
      </el-table-column>
      <el-table-column v-if="userStore.isAdmin" label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑养殖户' : '新增养殖户'" width="560px">
      <el-form :model="form" label-width="130px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="身份证/信用代码"><el-input v-model="form.idCard" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="县行政区划代码"><el-input v-model="form.countyCode" placeholder="如 340121" /></el-form-item>
        <el-form-item label="县名称"><el-input v-model="form.countyName" /></el-form-item>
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
import { listFarmers, saveFarmer, deleteFarmer } from '../../api'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const rows = ref([])
const keyword = ref('')
const loading = ref(false)
const dialog = ref(false)
const form = reactive({})

async function load() {
  loading.value = true
  try {
    rows.value = await listFarmers(keyword.value || undefined)
  } finally {
    loading.value = false
  }
}
function openAdd() {
  Object.assign(form, { id: null, name: '', idCard: '', phone: '', address: '', countyCode: '', countyName: '' })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, row)
  dialog.value = true
}
async function submit() {
  if (!form.name) {
    ElMessage.warning('名称不能为空')
    return
  }
  await saveFarmer({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除养殖户「${row.name}」？`, '提示', { type: 'warning' })
  await deleteFarmer(row.id)
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>
