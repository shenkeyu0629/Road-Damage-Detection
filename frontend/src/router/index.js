import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/components/Layout.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页概览' }
      },
      {
        path: 'road',
        name: 'Road',
        component: () => import('@/views/road/RoadList.vue'),
        meta: { title: '道路管理' }
      },
      {
        path: 'road/section',
        name: 'RoadSection',
        component: () => import('@/views/road/SectionList.vue'),
        meta: { title: '路段管理' }
      },
      {
        path: 'detect',
        name: 'DamageDetect',
        component: () => import('@/views/damage/DamageDetect.vue'),
        meta: { title: '病害检测' }
      },
      {
        path: 'statistics',
        name: 'DamageStatistics',
        component: () => import('@/views/statistics/DamageStatistics.vue'),
        meta: { title: '历史病害统计' }
      },
      {
        path: 'record',
        name: 'InspectionRecord',
        component: () => import('@/views/inspection/RecordList.vue'),
        meta: { title: '巡检记录查询' }
      },
      {
        path: 'alarm',
        name: 'AlarmManage',
        component: () => import('@/views/alarm/AlarmManage.vue'),
        meta: { title: '告警与处置' }
      },
      {
        path: 'system/user',
        name: 'UserManage',
        component: () => import('@/views/system/UserManage.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'system/role',
        name: 'RoleManage',
        component: () => import('@/views/system/RoleManage.vue'),
        meta: { title: '角色管理' }
      },
      {
        path: 'system/audit',
        name: 'AuditManage',
        component: () => import('@/views/system/AuditManage.vue'),
        meta: { title: '审核流程' }
      },
      {
        path: 'system/log',
        name: 'LogManage',
        component: () => import('@/views/system/LogManage.vue'),
        meta: { title: '操作日志' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 道路病害检测系统` : '道路病害检测系统'
  
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
