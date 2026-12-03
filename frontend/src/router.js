import { createRouter, createWebHashHistory } from 'vue-router'
import { auth } from './store/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('./views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('./layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('./views/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'applications', name: 'applications', component: () => import('./views/ApplicationList.vue'), meta: { title: '检疫申报' } },
      { path: 'applications/new', name: 'application-new', component: () => import('./views/ApplicationForm.vue'), meta: { title: '新建申报' } },
      { path: 'applications/edit/:id', name: 'application-edit', component: () => import('./views/ApplicationForm.vue'), meta: { title: '编辑申报' } },
      { path: 'applications/:id', name: 'application-detail', component: () => import('./views/ApplicationDetail.vue'), meta: { title: '申报详情与检疫出证' } },
      { path: 'certificates', name: 'certificates', component: () => import('./views/CertificateList.vue'), meta: { title: '检疫证明' } },
      { path: 'certificates/:id', name: 'certificate-detail', component: () => import('./views/CertificateDetail.vue'), meta: { title: '证明详情' } },
      { path: 'arrivals', name: 'arrivals', component: () => import('./views/ArrivalList.vue'), meta: { title: '落地报告' } },
      { path: 'observations', name: 'observations', component: () => import('./views/ObservationList.vue'), meta: { title: '隔离观察' } },
      { path: 'reports', name: 'reports', component: () => import('./views/TestReportList.vue'), meta: { title: '检测报告' } },
      { path: 'farmers', name: 'farmers', component: () => import('./views/FarmerList.vue'), meta: { title: '养殖户档案' } },
      { path: 'zones', name: 'zones', component: () => import('./views/ZoneList.vue'), meta: { title: '疫区管控' } },
      { path: 'access', name: 'access', component: () => import('./views/AccessRuleList.vue'), meta: { title: '目的地准入规则' } },
      { path: 'rules', name: 'rules', component: () => import('./views/RulesView.vue'), meta: { title: '规则说明' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) return true
  if (!auth.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
