<template>
  <el-card>
    <div class="toolbar">
      <span class="title">跨省调运目的地准入政策（规则 R2 数据源）</span>
      <el-button v-if="userStore.isAdmin" type="success" @click="openAdd">新增政策</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column label="目的省" width="100">
        <template #default="{ row }">{{ row.destProvince }}</template>
      </el-table-column>
      <el-table-column prop="destCity" label="目的市(空=全省)" width="140" />
      <el-table-column prop="animalCategory" label="动物种类(空=全部)" min-width="130" />
      <el-table-column label="是否准入" width="100">
        <template #default="{ row }">
          <el-tag :type="row.allowed === 1 ? 'success' : 'danger'">
            {{ row.allowed === 1 ? '允许' : '禁入' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="noticeNo" label="文号" min-width="150" />
      <el-table-column prop="requirement" label="接收要求" min-width="220" />
      <el-table-column label="生效" width="80">
        <template #default="{ row }">
          <el-tag :type="row.effective === 1 ? 'success' : 'info'">
            {{ row.effective === 1 ? '生效' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="userStore.isAdmin" label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑准入政策' : '新增准入政策'" width="600px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="目的省代码" required>
          <el-input v-model="form.destProvince" placeholder="2位省级代码，如 32=江苏" />
        </el-form-item>
        <el-form-item label="目的市代码">
          <el-input v-model="form.destCity" placeholder="留空表示全省通用" />
        </el-form-item>
        <el-form-item label="动物种类">
          <el-select v-model="form.animalCategory" clearable filterable allow-create
                     placeholder="留空表示全部种类" style="width: 100%">
            <el-option v-for="c in ANIMAL_CATEGORY_OPTIONS" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="准入结论">
          <el-radio-group v-model="form.allowed">
            <el-radio :value="1">允许接收</el-radio>
            <el-radio :value="0">禁止调入</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="政策文号">
          <el-input v-model="form.noticeNo" />
        </el-form-item>
        <el-form-item label="接收要求">
          <el-input v-model="form.requirement" type="textarea" :rows="3"
                    placeholder="如：须附检疫证明、指定通道入省、提前报备等" />
        </el-form-item>
        <el-form-item label="是否生效">
          <el-switch v-model="form.effective" :active-value="1" :inactive-value="0" />
        </el-form-item>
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
import { listPolicies, savePolicy } from '../../api'
import { ANIMAL_CATEGORY_OPTIONS } from '../../utils/dict'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = reactive({})

async function load() {
  loading.value = true
  try {
    rows.value = await listPolicies()
  } finally {
    loading.value = false
  }
}
function openAdd() {
  Object.assign(form, {
    id: null, destProvince: '', destCity: '', animalCategory: '', allowed: 1,
    noticeNo: '', requirement: '', effective: 1
  })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, row)
  dialog.value = true
}
async function submit() {
  if (!form.destProvince) {
    ElMessage.warning('目的省代码不能为空')
    return
  }
  await savePolicy({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
onMounted(load)
</script>

<style scoped>
.title { font-weight: 600; }
</style>
