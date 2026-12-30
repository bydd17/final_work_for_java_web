<template>
  <div class="layout">
    <aside v-if="!isMobile" class="sidebar" :class="{ collapsed }">
      <div class="brand">
        <div class="logo">CS</div>
        <div v-show="!collapsed" class="brand-text">
          <div class="brand-name">在线作业系统</div>
          <div class="brand-sub">计算机学科教学平台</div>
        </div>
      </div>

      <nav class="menu">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="menu-item"
          :class="{ active: isActive(item.path) }"
        >
          <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
          <span v-show="!collapsed" class="menu-label">{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <el-icon class="collapse-btn" @click="collapsed = !collapsed">
          <component :is="collapsed ? 'Expand' : 'Fold'" />
        </el-icon>
      </div>
    </aside>

    <el-drawer v-model="drawer" direction="ltr" size="240px" :with-header="false" class="mobile-drawer">
      <div class="brand" style="padding: 8px 10px 18px">
        <div class="logo">CS</div>
        <div class="brand-text">
          <div class="brand-name">在线作业系统</div>
          <div class="brand-sub">计算机学科教学平台</div>
        </div>
      </div>
      <nav class="menu">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="menu-item"
          :class="{ active: isActive(item.path) }"
          @click="drawer = false"
        >
          <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
          <span class="menu-label">{{ item.label }}</span>
        </router-link>
      </nav>
    </el-drawer>

    <div class="main">
      <header class="topbar">
        <div class="flex gap-12">
          <el-icon v-if="isMobile" class="icon-btn" @click="drawer = true"><Menu /></el-icon>
          <div>
            <div class="topbar-title">{{ route.meta.title || '工作台' }}</div>
            <div class="topbar-sub">{{ today }} · {{ greeting }}</div>
          </div>
        </div>

        <div class="flex gap-12">
          <el-badge :value="store.unread" :hidden="!store.unread" class="bell">
            <el-icon class="icon-btn" @click="router.push('/notifications')"><Bell /></el-icon>
          </el-badge>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar">{{ store.displayName.slice(0, 1) }}</div>
              <div v-if="!isMobile" class="user-meta">
                <div class="user-name">{{ store.displayName }}</div>
                <div class="user-role">{{ roleLabel }}</div>
              </div>
              <el-icon v-if="!isMobile"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="notifications">消息中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { notificationApi } from '../api'

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const collapsed = ref(false)
const drawer = ref(false)
const isMobile = ref(window.innerWidth < 900)

const allMenus = [
  { label: '工作台', path: '/', icon: 'Odometer', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '作业管理', path: '/assignments', icon: 'Document', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '批阅中心', path: '/grading', icon: 'EditPen', roles: ['ADMIN', 'TEACHER'] },
  { label: '我的提交', path: '/submissions', icon: 'Tickets', roles: ['STUDENT'] },
  { label: '成绩分析', path: '/grades', icon: 'TrendCharts', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '我的课程', path: '/teaching-classes', icon: 'Reading', roles: ['STUDENT'] },
  { label: '教学班', path: '/teaching-classes', icon: 'Reading', roles: ['ADMIN', 'TEACHER'] },
  { label: '课程库', path: '/courses', icon: 'Collection', roles: ['ADMIN'] },
  { label: '专业与班级', path: '/organization', icon: 'School', roles: ['ADMIN'] },
  { label: '用户管理', path: '/users', icon: 'UserFilled', roles: ['ADMIN'] },
  { label: '通知公告', path: '/announcements', icon: 'ChatDotSquare', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '消息中心', path: '/notifications', icon: 'Bell', roles: ['ADMIN', 'TEACHER', 'STUDENT'] }
]

const menus = computed(() => allMenus.filter((m) => m.roles.includes(store.role)))
const roleLabel = computed(() => ({ ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }[store.role] || '访客'))
const today = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })
const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了，注意休息'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

function isActive(path) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}

async function loadUnread() {
  try {
    store.setUnread(await notificationApi.unreadCount())
  } catch (e) {
    store.setUnread(0)
  }
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/login')
  } else if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'notifications') {
    router.push('/notifications')
  }
}

let timer = null
function onResize() {
  isMobile.value = window.innerWidth < 900
  if (!isMobile.value) drawer.value = false
}

onMounted(() => {
  loadUnread()
  timer = setInterval(loadUnread, 60000)
  window.addEventListener('resize', onResize)
})
onUnmounted(() => {
  clearInterval(timer)
  window.removeEventListener('resize', onResize)
})
</script>

<style scoped>
.layout { display: flex; min-height: 100vh; background: var(--bg); }

.sidebar {
  width: 232px;
  flex: 0 0 232px;
  background: linear-gradient(180deg, #17233d 0%, #1b2b4a 55%, #16233c 100%);
  color: #cbd5e1;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  transition: width .22s ease, flex-basis .22s ease;
}
.sidebar.collapsed { width: 74px; flex-basis: 74px; }

.brand { display: flex; align-items: center; gap: 10px; padding: 20px 18px 22px; }
.logo {
  width: 38px; height: 38px; border-radius: 11px; flex: 0 0 38px;
  background: linear-gradient(135deg, #6f9bff, #4f7cf5);
  display: grid; place-items: center; color: #fff; font-weight: 800; letter-spacing: .5px;
  box-shadow: 0 6px 16px rgba(79, 124, 245, .45);
}
.brand-name { color: #fff; font-size: 15px; font-weight: 650; letter-spacing: .3px; }
.brand-sub { color: #7d8aa5; font-size: 11px; margin-top: 3px; }

.menu { flex: 1; padding: 6px 12px; overflow-y: auto; }
.menu-item {
  display: flex; align-items: center; gap: 11px; padding: 10px 12px; margin-bottom: 4px;
  border-radius: 10px; color: #aebbd2; font-size: 13.5px; cursor: pointer;
  transition: background .16s ease, color .16s ease;
  white-space: nowrap;
}
.menu-item:hover { background: rgba(255, 255, 255, .07); color: #fff; }
.menu-item.active { background: linear-gradient(90deg, rgba(79, 124, 245, .95), rgba(79, 124, 245, .55)); color: #fff; box-shadow: 0 6px 18px rgba(79, 124, 245, .3); }
.menu-icon { font-size: 17px; }
.collapsed .menu-item { justify-content: center; padding: 11px 0; }

.sidebar-foot { padding: 12px; display: flex; justify-content: flex-end; }
.collapse-btn { cursor: pointer; color: #7d8aa5; font-size: 17px; padding: 6px; border-radius: 8px; }
.collapse-btn:hover { background: rgba(255, 255, 255, .08); color: #fff; }

.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }

.topbar {
  height: 68px; background: rgba(255, 255, 255, .85); backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line); display: flex; align-items: center;
  justify-content: space-between; padding: 0 22px; position: sticky; top: 0; z-index: 20;
}
.topbar-title { font-size: 15.5px; font-weight: 650; }
.topbar-sub { font-size: 12px; color: var(--text-3); margin-top: 3px; }

.icon-btn { width: 36px; height: 36px; display: inline-flex; align-items: center; justify-content: center; font-size: 20px; color: var(--text-2); cursor: pointer; padding: 0; border-radius: 10px; flex-shrink: 0; }
.icon-btn:hover { background: #eef2fb; color: var(--primary); }

.user-chip { display: flex; align-items: center; gap: 9px; cursor: pointer; padding: 5px 9px; border-radius: 11px; }
.user-chip:hover { background: #eef2fb; }
.avatar {
  width: 34px; height: 34px; border-radius: 50%; background: linear-gradient(135deg, #6f9bff, #4f7cf5);
  color: #fff; display: grid; place-items: center; font-weight: 650;
}
.user-name { font-size: 13px; font-weight: 600; }
.user-role { font-size: 11px; color: var(--text-3); }

.content { padding: 22px; flex: 1; min-width: 0; }

@media (max-width: 900px) {
  .topbar { height: 62px; padding: 0 14px; }
  .content { padding: 14px; }
}
</style>

<style>
.mobile-drawer .el-drawer__body { padding: 12px; background: #17233d; }
</style>
