<template>
  <el-row :gutter="16">
    <el-col :span="10">
      <el-card>
        <template #header>已注册规则（规则引擎自动发现，顺序执行）</template>
        <el-table :data="rules" border size="small" v-loading="loadingRules">
          <el-table-column prop="code" label="规则编码" min-width="190" />
          <el-table-column prop="name" label="规则名称" min-width="130" />
        </el-table>
        <el-alert style="margin-top: 12px" type="info" :closable="false" show-icon
                  title="规则在申报预检和正式出证时各执行一次；阻断项存在时系统拒绝出证。新增规则只需在后端实现 QuarantineRule 接口。" />
      </el-card>
    </el-col>
    <el-col :span="14">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>规则参数配置</span>
            <el-tag v-if="!userStore.isAdmin" type="warning" size="small">仅管理员可修改</el-tag>
          </div>
        </template>
        <el-table :data="configs" border size="small" v-loading="loadingConfigs">
          <el-table-column prop="configKey" label="参数键" min-width="200" />
          <el-table-column prop="configDesc" label="说明" min-width="170" />
          <el-table-column label="参数值" width="150">
            <template #default="{ row }">
              <el-input v-if="userStore.isAdmin" v-model="row.configValue" size="small" />
              <span v-else>{{ row.configValue }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="userStore.isAdmin" label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="save(row)">保存</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listRules, listConfigs, saveConfig } from '../api'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const rules = ref([])
const configs = ref([])
const loadingRules = ref(false)
const loadingConfigs = ref(false)

async function save(row) {
  await saveConfig({ configKey: row.configKey, configValue: row.configValue })
  ElMessage.success('参数已更新并即时生效')
}

onMounted(async () => {
  loadingRules.value = true
  loadingConfigs.value = true
  try {
    const [r, c] = await Promise.all([listRules(), listConfigs()])
    rules.value = r
    configs.value = c
  } finally {
    loadingRules.value = false
    loadingConfigs.value = false
  }
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
