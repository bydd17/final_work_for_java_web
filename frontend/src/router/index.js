import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      { path: '', name: 'dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: '工作台' } },
      { path: 'assignments', name: 'assignments', component: () => import('../views/AssignmentListView.vue'), meta: { title: '作业管理' } },
      { path: 'assignments/:id', name: 'assignment-detail', component: () => import('../views/AssignmentDetailView.vue'), meta: { title: '作业详情' } },
      { path: 'grading', name: 'grading', component: () => import('../views/GradingView.vue'), meta: { title: '批阅中心', roles: ['TEACHER', 'ADMIN'] } },
      { path: 'submissions', name: 'submissions', component: () => import('../views/MySubmissionView.vue'), meta: { title: '我的提交', roles: ['STUDENT'] } },
      { path: 'grades', name: 'grades', component: () => import('../views/GradeView.vue'), meta: { title: '成绩分析' } },
      { path: 'teaching-classes', name: 'teaching-classes', component: () => import('../views/TeachingClassView.vue'), meta: { title: '教学班' } },
      { path: 'courses', name: 'courses', component: () => import('../views/CourseView.vue'), meta: { title: '课程库', roles: ['ADMIN'] } },
      { path: 'users', name: 'users', component: () => import('../views/UserView.vue'), meta: { title: '用户管理', roles: ['ADMIN'] } },
      { path: 'organization', name: 'organization', component: () => import('../views/OrgView.vue'), meta: { title: '专业与班级', roles: ['ADMIN'] } },
      { path: 'announcements', name: 'announcements', component: () => import('../views/AnnouncementView.vue'), meta: { title: '通知公告' } },
      { path: 'notifications', name: 'notifications', component: () => import('../views/NotificationView.vue'), meta: { title: '消息中心' } },
      { path: 'profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const token = localStorage.getItem('hw_token')
  const user = JSON.parse(localStorage.getItem('hw_user') || 'null')
  if (to.meta.public) {
    return token && to.name === 'login' ? { name: 'dashboard' } : true
  }
  if (!token) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.meta.roles && user && !to.meta.roles.includes(user.role)) {
    return { name: 'dashboard' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 计算机学科在线作业系统` : '计算机学科在线作业系统'
})

export default router
