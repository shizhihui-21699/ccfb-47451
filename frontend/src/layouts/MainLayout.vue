<template>
  <el-container class="layout">
    <el-aside width="230px" class="aside">
      <div class="logo">
        <el-icon><FirstAidKit /></el-icon>
        <span>产地检疫出证系统</span>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#001529"
        text-color="#c0c4cc"
        active-text-color="#ffffff">
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>工作台</span>
        </el-menu-item>
        <el-menu-item index="/applications">
          <el-icon><Document /></el-icon><span>检疫申报</span>
        </el-menu-item>
        <el-menu-item index="/certs">
          <el-icon><Tickets /></el-icon><span>检疫证明</span>
        </el-menu-item>
        <el-menu-item index="/arrivals">
          <el-icon><Position /></el-icon><span>落地报告</span>
        </el-menu-item>
        <el-menu-item index="/isolations">
          <el-icon><Timer /></el-icon><span>隔离观察</span>
        </el-menu-item>
        <el-sub-menu index="basic">
          <template #title>
            <el-icon><Files /></el-icon><span>基础数据</span>
          </template>
          <el-menu-item index="/basic/farmers">养殖户档案</el-menu-item>
          <el-menu-item index="/basic/vets">官方兽医</el-menu-item>
          <el-menu-item index="/basic/areas">疫区管理</el-menu-item>
          <el-menu-item index="/basic/policies">准入政策</el-menu-item>
        </el-sub-menu>
        <el-menu-item v-if="userStore.isAdmin" index="/rules">
          <el-icon><SetUp /></el-icon><span>规则中心</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="title">{{ route.name || '工作台' }}</div>
        <div class="user-box">
          <el-tag :type="roleTag" effect="dark" size="small">{{ roleLabel }}</el-tag>
          <span class="real-name">{{ userStore.realName || userStore.username }}</span>
          <el-button link type="primary" @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const roleLabel = computed(() => ({
  ADMIN: '系统管理员', VET: '官方兽医', FARMER: '养殖户'
}[userStore.role] || userStore.role))
const roleTag = computed(() => ({
  ADMIN: 'danger', VET: 'warning', FARMER: 'success'
}[userStore.role] || 'info'))

function logout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside {
  background: #001529;
  overflow-x: hidden;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  padding: 0 16px;
  white-space: nowrap;
}
:deep(.el-menu) { border-right: none; }
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.header .title { font-size: 17px; font-weight: 600; }
.user-box { display: flex; align-items: center; gap: 10px; }
.real-name { color: #303133; font-size: 14px; }
.main { background: #f0f2f5; padding: 16px; }
</style>
