<template>
  <el-container class="layout">
    <el-aside :width="collapsed ? '64px' : '220px'" class="aside">
      <div class="logo">
        <el-icon :size="26" color="#fff"><Stamp /></el-icon>
        <span v-show="!collapsed" class="logo-text">产地检疫出证</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="collapsed"
        :collapse-transition="false"
        router
        background-color="#16352a"
        text-color="#cfe0d6"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon><span>工作台</span></el-menu-item>

        <el-sub-menu index="biz">
          <template #title><el-icon><Document /></el-icon><span>检疫业务</span></template>
          <el-menu-item index="/applications">检疫申报与出证</el-menu-item>
          <el-menu-item index="/certificates">检疫证明管理</el-menu-item>
          <el-menu-item index="/arrivals">落地报告</el-menu-item>
          <el-menu-item index="/observations">隔离观察台账</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="base">
          <template #title><el-icon><FolderOpened /></el-icon><span>基础数据与规则</span></template>
          <el-menu-item index="/farmers">养殖户档案</el-menu-item>
          <el-menu-item index="/reports">实验室检测报告</el-menu-item>
          <el-menu-item index="/zones">疫区封锁管控</el-menu-item>
          <el-menu-item index="/access">目的地准入规则</el-menu-item>
          <el-menu-item index="/rules">检疫规则说明</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <el-button text @click="collapsed = !collapsed">
          <el-icon :size="20"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
        </el-button>
        <div class="header-title">{{ route.meta.title || '产地检疫出证系统' }}</div>
        <div class="spacer" />
        <el-tag :type="roleTagType" effect="dark" size="small" class="role-tag">{{ roleLabel }}</el-tag>
        <el-dropdown @command="onCommand">
          <span class="user-chip">
            <el-avatar :size="30" style="background: var(--qcert-primary)">{{ displayName.charAt(0) }}</el-avatar>
            <span class="user-name">{{ displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>{{ auth.user?.orgName }}</el-dropdown-item>
              <el-dropdown-item command="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import http from '../api/http'
import { auth, clearAuth, ROLE_LABELS } from '../store/auth'

const route = useRoute()
const router = useRouter()
const collapsed = ref(false)

const activeMenu = computed(() => {
  const p = route.path
  if (p.startsWith('/applications')) return '/applications'
  if (p.startsWith('/certificates')) return '/certificates'
  return p
})

const displayName = computed(() => auth.user?.realName || '用户')
const roleLabel = computed(() => ROLE_LABELS[auth.user?.role] || auth.user?.role || '')
const roleTagType = computed(() => ({
  ADMIN: 'danger', VET: 'success', FARMER: 'warning', RECEIVER: 'info'
}[auth.user?.role] || 'info'))

async function onCommand(cmd) {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' }).catch(() => null).then(async (v) => {
      if (v !== 'confirm') return
      try { await http.post('/auth/logout') } catch { /* ignore */ }
      clearAuth()
      router.push('/login')
    })
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  background: #16352a;
  transition: width 0.2s;
  overflow-x: hidden;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-weight: 800;
  font-size: 17px;
  letter-spacing: 2px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.menu {
  height: calc(100vh - 60px);
  overflow-y: auto;
}
.menu :deep(.el-menu-item.is-active) {
  background: var(--qcert-primary) !important;
}
.header {
  background: #fff;
  border-bottom: 1px solid #e5ebe7;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  height: 56px;
}
.header-title {
  font-size: 16px;
  font-weight: 700;
  color: #16352a;
}
.spacer {
  flex: 1;
}
.role-tag {
  margin-right: 6px;
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}
.user-name {
  font-size: 14px;
  color: #233;
}
.main {
  background: var(--qcert-bg);
  padding: 0;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
