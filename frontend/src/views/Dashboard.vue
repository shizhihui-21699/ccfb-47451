<template>
  <div class="page-container">
    <div class="welcome">
      <div>
        <h2>产地检疫出证工作台</h2>
        <p>{{ todayText }} · {{ auth.user?.orgName || '县动物卫生监督所' }} · 当前角色：{{ roleLabel }}</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="$router.push('/applications/new')">新建检疫申报</el-button>
    </div>

    <el-row :gutter="12" class="stat-row">
      <el-col :xs="12" :sm="6" :md="3" v-for="c in cards" :key="c.label">
        <el-card shadow="hover" class="stat-card" :body-style="{ padding: '16px' }">
          <div class="stat-icon" :style="{ background: c.bg }">
            <el-icon :size="22" color="#fff"><component :is="c.icon" /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-value">{{ c.value }}</div>
            <div class="stat-label">{{ c.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="12">
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-head">
              <span>待办事项</span>
              <el-link type="primary" @click="$router.push('/applications')">全部申报 →</el-link>
            </div>
          </template>

          <el-tabs v-model="todoTab">
            <el-tab-pane :label="`待受理 (${stats.appSubmitted || 0})`" name="submit">
              <TodoList :items="stats.pendingAccept" empty="暂无待受理申报" />
            </el-tab-pane>
            <el-tab-pane :label="`检疫中/校验未过 (${stats.appAccepted || 0})`" name="accept">
              <TodoList :items="stats.pendingInspect" empty="暂无检疫中单据" />
            </el-tab-pane>
            <el-tab-pane :label="`待出证 (${stats.appInspected || 0})`" name="inspect">
              <TodoList :items="stats.readyIssue" empty="暂无待出证单据" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="panel alert-panel">
          <template #header>
            <div class="panel-head"><span>监管预警</span></div>
          </template>
          <div class="alert-block">
            <div class="alert-title danger"><el-icon><WarningFilled /></el-icon> 疫区/受威胁区管控（{{ stats.activeZones || 0 }}）</div>
            <div v-for="z in stats.activeZoneList" :key="z.id" class="alert-line" @click="$router.push('/zones')">
              <el-tag :type="z.mode === 'LOCK_ALL' ? 'danger' : 'warning'" size="small">{{ zoneModeText(z.mode) }}</el-tag>
              <span class="alert-main">{{ z.name }}</span>
              <span class="muted">至 {{ fmtDate(z.lockEnd) }}</span>
            </div>
            <div v-if="!stats.activeZoneList?.length" class="muted">当前无生效管控区</div>
          </div>

          <div class="alert-block">
            <div class="alert-title danger"><el-icon><Clock /></el-icon> 逾期落地报告（{{ stats.overdueArrivals || 0 }}）</div>
            <div v-for="a in stats.overdueArrivalList" :key="a.id" class="alert-line clickable" @click="$router.push('/arrivals')">
              <span class="alert-main">{{ a.certNo }} · {{ a.destRegionName }}</span>
              <el-tag type="danger" size="small">逾期 {{ a.overdueHours }}h</el-tag>
            </div>
            <div v-if="!stats.overdueArrivalList?.length" class="muted">无逾期报告</div>
          </div>

          <div class="alert-block">
            <div class="alert-title warning"><el-icon><FirstAidKit /></el-icon> 隔离观察临期/进行中</div>
            <div v-for="o in stats.observationTodos" :key="o.id" class="alert-line clickable" @click="$router.push('/observations')">
              <span class="alert-main">{{ o.certNo }} · {{ o.destName }}</span>
              <el-tag :type="o.remainDays <= 3 ? 'danger' : 'warning'" size="small">剩 {{ o.remainDays }} 天</el-tag>
            </div>
            <div v-if="!stats.observationTodos?.length" class="muted">暂无隔离观察任务</div>
          </div>

          <div class="alert-block">
            <div class="alert-title warning"><el-icon><Tickets /></el-icon> 证明 3 天内到期</div>
            <div v-for="c in stats.expiringCerts" :key="c.id" class="alert-line clickable" @click="$router.push(`/certificates/${c.id}`)">
              <span class="alert-main">{{ c.certNo }} · {{ animalLabel(c.animalType) }}{{ c.animalCount }}{{ c.unit }}</span>
              <el-tag type="info" size="small">至 {{ fmtDate(c.validUntil) }}</el-tag>
            </div>
            <div v-if="!stats.expiringCerts?.length" class="muted">暂无临期证明</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, defineComponent, h, onMounted, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import http from '../api/http'
import { auth, ROLE_LABELS } from '../store/auth'
import { animalLabel, fmtDate, ZONE_MODE } from '../utils/dict'

const stats = ref({})
const todoTab = ref('submit')

const todayText = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })
const roleLabel = computed(() => ROLE_LABELS[auth.user?.role] || '')

const cards = computed(() => [
  { label: '待受理申报', value: stats.value.appSubmitted ?? '-', icon: 'Bell', bg: 'linear-gradient(135deg,#e6a23c,#f0c070)' },
  { label: '检疫中/待处理', value: stats.value.appAccepted ?? '-', icon: 'Search', bg: 'linear-gradient(135deg,#409eff,#79bbff)' },
  { label: '待出证', value: stats.value.appInspected ?? '-', icon: 'Stamp', bg: 'linear-gradient(135deg,#1f6f43,#3aa76d)' },
  { label: '累计已出证', value: stats.value.appIssued ?? '-', icon: 'Tickets', bg: 'linear-gradient(135deg,#c0392b,#e06b5e)' },
  { label: '有效证明', value: stats.value.certValid ?? '-', icon: 'DocumentChecked', bg: 'linear-gradient(135deg,#2b6cb0,#5b9bd5)' },
  { label: '生效管控区', value: stats.value.activeZones ?? '-', icon: 'Warning', bg: 'linear-gradient(135deg,#b42318,#e06666)' },
  { label: '逾期落地报告', value: stats.value.overdueArrivals ?? '-', icon: 'Clock', bg: 'linear-gradient(135deg,#909399,#b1b3b8)' },
  { label: '隔离观察中', value: stats.value.observing ?? '-', icon: 'FirstAidKit', bg: 'linear-gradient(135deg,#8e44ad,#b07cc6)' }
])

function zoneModeText(m) {
  return ZONE_MODE[m]?.label || m
}

onMounted(async () => {
  stats.value = await http.get('/dashboard/stats')
})

// 待办列表组件（内联，避免重复模板）
const TodoList = defineComponent({
  name: 'TodoList',
  props: {
    items: { type: Array, default: () => [] },
    empty: { type: String, default: '暂无数据' }
  },
  setup(props) {
    return () => {
      if (!props.items.length) {
        return h('div', { class: 'muted', style: 'padding:18px;text-align:center' }, props.empty)
      }
      return h('div', null, props.items.map((a) => h('div', {
        class: 'todo-line',
        onClick: () => { location.hash = `#/applications/${a.id}` }
      }, [
        h('div', { class: 'todo-main' }, [
          h('span', { class: 'todo-no' }, a.applyNo),
          h('span', { class: 'todo-desc' }, `${a.farmerName} · ${animalLabel(a.animalType)}${a.animalCount}${a.unit} · ${a.destProvinceName}${a.destRegionName}`)
        ]),
        h('span', { class: 'muted' }, fmtDate(a.createdAt))
      ])))
    }
  }
})
</script>

<style scoped>
.welcome {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  flex-wrap: wrap;
  gap: 10px;
}
.welcome h2 {
  margin: 0 0 4px;
  font-size: 20px;
  color: #16352a;
}
.welcome p {
  margin: 0;
  font-size: 13px;
  color: #7a8a81;
}
.stat-row {
  margin-bottom: 4px;
}
.stat-card {
  margin-bottom: 12px;
}
.stat-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 12px;
}
.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.stat-value {
  font-size: 24px;
  font-weight: 800;
  color: #16352a;
  line-height: 1.1;
}
.stat-label {
  font-size: 12px;
  color: #8a978f;
  margin-top: 2px;
}
.panel {
  margin-bottom: 12px;
}
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 700;
}
.alert-block {
  margin-bottom: 16px;
}
.alert-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 8px;
}
.alert-title.danger { color: #b42318; }
.alert-title.warning { color: #b26a00; }
.alert-line {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 8px;
  border-radius: 8px;
  font-size: 13px;
}
.alert-line.clickable { cursor: pointer; }
.alert-line.clickable:hover { background: #f2f6f4; }
.alert-main {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
:global(.todo-line) {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  border-bottom: 1px solid #f0f3f1;
  cursor: pointer;
  border-radius: 8px;
}
:global(.todo-line:hover) { background: #f2f6f4; }
:global(.todo-main) { min-width: 0; display: flex; flex-direction: column; gap: 2px; }
:global(.todo-no) { font-weight: 700; font-size: 13px; color: #1f6f43; }
:global(.todo-desc) { font-size: 12px; color: #5c6b63; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
