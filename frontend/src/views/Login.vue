<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <el-icon :size="44" color="#1f6f43"><DocumentChecked /></el-icon>
        <h1>产地检疫出证系统</h1>
        <p>县动物卫生监督所 · 申报 · 现场检疫 · 出证 · 落地监管一体化</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="onLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock"
            show-password @keyup.enter="onLogin" />
        </el-form-item>
        <el-button type="primary" class="login-btn" :loading="loading" @click="onLogin">登 录</el-button>
      </el-form>

      <div class="demo-accounts">
        <div class="demo-title">演示账号（密码均为 123456，点击填充）</div>
        <div class="demo-chips">
          <el-tag v-for="a in accounts" :key="a.u" class="demo-chip" :type="a.t" effect="plain"
            @click="fill(a.u)">{{ a.label }}：{{ a.u }}</el-tag>
        </div>
      </div>

      <div class="foot">规则依据《动物检疫管理办法》及配套检疫规程简化实现 · 演示数据日期相对今天生成</div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { setAuth } from '../store/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'vet', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const accounts = [
  { u: 'admin', label: '管理员', t: 'danger' },
  { u: 'vet', label: '官方兽医', t: 'success' },
  { u: 'farmer', label: '养殖户', t: 'warning' },
  { u: 'receiver', label: '目的地接收方', t: 'info' }
]

function fill(u) {
  form.username = u
  form.password = '123456'
}

async function onLogin() {
  await formRef.value.validate().catch(() => { throw new Error('validate') })
  loading.value = true
  try {
    const data = await http.post('/auth/login', { username: form.username.trim(), password: form.password })
    setAuth(data.token, data.user)
    ElMessage.success(`欢迎，${data.user.realName}`)
    router.push(route.query.redirect || '/dashboard')
  } catch {
    // 错误提示已由拦截器统一弹出
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background:
    radial-gradient(1200px 600px at 10% -10%, rgba(31, 111, 67, 0.25), transparent 60%),
    radial-gradient(900px 500px at 110% 110%, rgba(22, 80, 47, 0.35), transparent 55%),
    linear-gradient(135deg, #0f2e22 0%, #1d4d38 55%, #2a6b4c 100%);
}
.login-card {
  width: 420px;
  max-width: 100%;
  background: rgba(255, 255, 255, 0.97);
  border-radius: 16px;
  padding: 34px 36px 26px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.35);
}
.brand {
  text-align: center;
  margin-bottom: 22px;
}
.brand h1 {
  margin: 10px 0 6px;
  font-size: 24px;
  color: #16352a;
  letter-spacing: 3px;
}
.brand p {
  margin: 0;
  font-size: 12px;
  color: #7a8a81;
  line-height: 1.7;
}
.login-btn {
  width: 100%;
  letter-spacing: 8px;
  font-size: 16px;
  height: 44px;
}
.demo-accounts {
  margin-top: 20px;
  border-top: 1px dashed #d8e0db;
  padding-top: 14px;
}
.demo-title {
  font-size: 12px;
  color: #8a978f;
  margin-bottom: 8px;
}
.demo-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.demo-chip {
  cursor: pointer;
}
.foot {
  margin-top: 18px;
  text-align: center;
  font-size: 11px;
  color: #a3aea7;
  line-height: 1.6;
}
</style>
