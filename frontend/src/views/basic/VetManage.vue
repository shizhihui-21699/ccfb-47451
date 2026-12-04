<template>
  <el-card>
    <div class="toolbar">
      <span class="title">官方兽医名册</span>
      <el-button v-if="userStore.isAdmin" type="success" @click="openAdd">新增兽医</el-button>
    </div>
    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="name" label="姓名" width="120" />
      <el-table-column prop="certNo" label="官方兽医证号" min-width="170" />
      <el-table-column prop="orgName" label="所在机构" min-width="180" />
      <el-table-column prop="phone" label="联系电话" width="140" />
      <el-table-column v-if="userStore.isAdmin" label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialog" :title="form.id ? '编辑兽医' : '新增兽医'" width="520px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="兽医证号"><el-input v-model="form.certNo" /></el-form-item>
        <el-form-item label="所在机构"><el-input v-model="form.orgName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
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
import { ElMessage } from 'element-plus'
import { listVets, saveVet } from '../../api'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = reactive({})

async function load() {
  loading.value = true
  try {
    rows.value = await listVets()
  } finally {
    loading.value = false
  }
}
function openAdd() {
  Object.assign(form, { id: null, name: '', certNo: '', orgName: '县动物卫生监督所', phone: '' })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, row)
  dialog.value = true
}
async function submit() {
  if (!form.name) {
    ElMessage.warning('姓名不能为空')
    return
  }
  await saveVet({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
onMounted(load)
</script>

<style scoped>
.title { font-weight: 600; }
</style>
