import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  { path: '/', name: 'dashboard', component: () => import('@/views/Dashboard.vue') },
  { path: '/jobs', name: 'jobs', component: () => import('@/views/JobSearch.vue') },
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },
  { path: '/403', name: 'forbidden', component: () => import('@/views/Forbidden.vue') },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('@/views/admin/AdminHome.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/tasks',
    name: 'admin-tasks',
    component: () => import('@/views/admin/TaskManage.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/jobs',
    name: 'admin-jobs',
    component: () => import('@/views/admin/JobManage.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/configs',
    name: 'admin-configs',
    component: () => import('@/views/admin/SourceConfig.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/quality',
    name: 'admin-quality',
    component: () => import('@/views/admin/DataQuality.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/logs',
    name: 'admin-logs',
    component: () => import('@/views/admin/OperationLog.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFound.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  if (!userStore.isLoggedIn) {
    userStore.hydrate()
  }
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.role && to.meta.role !== userStore.role) {
    return '/403'
  }
  return true
})

export default router
