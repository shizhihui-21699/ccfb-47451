import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: '工作台', component: () => import('../views/Dashboard.vue') },
      { path: 'applications', name: '检疫申报', component: () => import('../views/ApplicationList.vue') },
      { path: 'applications/:id', name: '申报详情', component: () => import('../views/ApplicationDetail.vue') },
      { path: 'certs', name: '检疫证明', component: () => import('../views/CertList.vue') },
      { path: 'arrivals', name: '落地报告', component: () => import('../views/ArrivalList.vue') },
      { path: 'isolations', name: '隔离观察', component: () => import('../views/IsolationList.vue') },
      { path: 'basic/farmers', name: '养殖户档案', component: () => import('../views/basic/FarmerManage.vue') },
      { path: 'basic/vets', name: '官方兽医', component: () => import('../views/basic/VetManage.vue') },
      { path: 'basic/areas', name: '疫区管理', component: () => import('../views/basic/AreaManage.vue') },
      { path: 'basic/policies', name: '准入政策', component: () => import('../views/basic/PolicyManage.vue') },
      { path: 'rules', name: '规则中心', component: () => import('../views/RuleCenter.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('aqcs_token')
  if (!to.meta.public && !token) {
    return '/login'
  }
  if (to.path === '/login' && token) {
    return '/dashboard'
  }
  return true
})

export default router
