<template>
  <div class="login-page">
    <section class="hero">
      <div class="hero-inner">
        <div class="hero-badge">计算机与信息工程学院</div>
        <h1>计算机学科<br />在线作业系统</h1>
        <p class="hero-desc">
          面向高校教学场景的一体化作业平台，覆盖作业发布、在线提交、智能批阅、
          成绩分析与教学统计全流程。
        </p>
        <div class="hero-points">
          <div class="point" v-for="p in points" :key="p.title">
            <div class="point-icon"><el-icon><component :is="p.icon" /></el-icon></div>
            <div>
              <div class="point-title">{{ p.title }}</div>
              <div class="point-desc">{{ p.desc }}</div>
            </div>
          </div>
        </div>
        <div class="hero-stats" v-if="meta.stats">
          <div><b>{{ meta.stats.studentCount }}</b><span>在校学生</span></div>
          <div><b>{{ meta.stats.courseCount }}</b><span>课程资源</span></div>
          <div><b>{{ meta.stats.assignmentCount }}</b><span>作业记录</span></div>
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="form-card">
        <div class="form-head">
          <div class="logo">CS</div>
          <div>
            <h2>欢迎登录</h2>
            <p class="muted">请使用学号 / 工号登录教学平台</p>
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="onSubmit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="学号 / 工号 / 用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="登录密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="onSubmit"
            />
          </el-form-item>
          <div class="form-row">
            <el-checkbox v-model="remember">记住账号</el-checkbox>
            <span class="muted link" @click="tip">忘记密码？</span>
          </div>
          <el-button type="primary" class="submit" :loading="loading" @click="onSubmit">登 录</el-button>
        </el-form>

        <el-divider><span class="muted" style="font-size: 12px">演示账号，点击快速填充</span></el-divider>
        <div class="demo-list">
          <div class="demo-item" v-for="acc in meta.demoAccounts" :key="acc.username" @click="fill(acc)">
            <span class="demo-role">{{ acc.role }}</span>
            <span class="demo-user">{{ acc.username }}</span>
            <el-icon class="demo-arrow"><Right /></el-icon>
          </div>
        </div>
        <p class="footer-note">© {{ new Date().getFullYear() }} 计算机学科在线作业系统 · Spring Boot 4 + Vue 3</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import { publicApi } from '../api'

const router = useRouter()
const route = useRoute()
const store = useUserStore()
const formRef = ref()
const loading = ref(false)
const remember = ref(true)
const meta = reactive({ stats: null, demoAccounts: [] })

const form = reactive({
  username: localStorage.getItem('hw_last_user') || '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const points = [
  { icon: 'Upload', title: '在线提交', desc: '支持代码与文档，自动记录提交版本' },
  { icon: 'EditPen', title: '高效批阅', desc: '评分、评语、退回修改一体化处理' },
  { icon: 'TrendCharts', title: '数据分析', desc: '提交率、成绩分布与趋势可视化' }
]

function fill(acc) {
  form.username = acc.username
  form.password = acc.password
}

function tip() {
  ElMessage.info('请联系教务管理员（admin）重置密码')
}

async function onSubmit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const user = await store.login({ ...form })
      if (remember.value) localStorage.setItem('hw_last_user', form.username)
      ElMessage.success(`欢迎回来，${user.name}`)
      router.push(route.query.redirect || '/')
    } finally {
      loading.value = false
    }
  })
}

onMounted(async () => {
  try {
    Object.assign(meta, await publicApi.meta())
  } catch (e) {
    /* 忽略元信息加载失败 */
  }
})
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: 1.05fr 1fr; background: #fff; }

.hero {
  background: radial-gradient(1200px 600px at 12% 8%, #3358c9 0%, #1b2b4a 45%, #131e33 100%);
  color: #fff; padding: 64px 60px; display: flex; align-items: center; position: relative; overflow: hidden;
}
.hero::after {
  content: ''; position: absolute; width: 460px; height: 460px; right: -140px; bottom: -160px;
  border-radius: 50%; background: radial-gradient(circle, rgba(111, 155, 255, .38), transparent 68%);
}
.hero-inner { position: relative; z-index: 1; max-width: 520px; }
.hero-badge {
  display: inline-block; padding: 6px 14px; border-radius: 20px; font-size: 12.5px;
  background: rgba(255, 255, 255, .12); border: 1px solid rgba(255, 255, 255, .2); margin-bottom: 22px;
}
.hero h1 { font-size: 40px; line-height: 1.25; margin: 0 0 16px; letter-spacing: 1px; font-weight: 750; }
.hero-desc { color: #b9c6de; line-height: 1.85; font-size: 14.5px; margin: 0 0 30px; }
.hero-points { display: grid; gap: 16px; margin-bottom: 34px; }
.point { display: flex; gap: 13px; align-items: flex-start; }
.point-icon {
  width: 38px; height: 38px; flex: 0 0 38px; border-radius: 11px; display: grid; place-items: center;
  background: rgba(255, 255, 255, .1); color: #9dbaff; font-size: 18px; border: 1px solid rgba(255, 255, 255, .12);
}
.point-title { font-size: 14px; font-weight: 600; }
.point-desc { font-size: 12.5px; color: #9aabc7; margin-top: 3px; }
.hero-stats { display: flex; gap: 34px; border-top: 1px solid rgba(255, 255, 255, .13); padding-top: 22px; }
.hero-stats b { display: block; font-size: 24px; letter-spacing: .5px; }
.hero-stats span { font-size: 12px; color: #9aabc7; }

.panel { display: grid; place-items: center; padding: 40px 28px; background: #f7f9fe; }
.form-card { width: 100%; max-width: 400px; }
.form-head { display: flex; gap: 12px; align-items: center; margin-bottom: 26px; }
.logo {
  width: 44px; height: 44px; border-radius: 13px; display: grid; place-items: center; color: #fff;
  font-weight: 800; background: linear-gradient(135deg, #6f9bff, #4f7cf5); box-shadow: 0 8px 20px rgba(79, 124, 245, .35);
}
.form-head h2 { margin: 0; font-size: 22px; }
.form-head p { margin: 4px 0 0; font-size: 13px; }
.form-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
.link { cursor: pointer; }
.link:hover { color: var(--primary); }
.submit { width: 100%; height: 44px; font-size: 15px; letter-spacing: 4px; border-radius: 10px; }
.demo-list { display: grid; gap: 8px; }
.demo-item {
  display: flex; align-items: center; gap: 10px; padding: 10px 13px; border-radius: 10px;
  border: 1px solid var(--line); background: #fff; cursor: pointer; transition: all .16s ease;
}
.demo-item:hover { border-color: var(--primary); box-shadow: 0 6px 16px rgba(79, 124, 245, .14); transform: translateY(-1px); }
.demo-role { font-size: 12px; color: var(--primary); background: #eef2ff; padding: 2px 9px; border-radius: 6px; }
.demo-user { font-size: 13px; color: var(--text-2); flex: 1; font-family: Consolas, monospace; }
.demo-arrow { color: var(--text-3); font-size: 13px; }
.footer-note { text-align: center; color: var(--text-3); font-size: 11.5px; margin-top: 24px; }

@media (max-width: 980px) {
  .login-page { grid-template-columns: 1fr; }
  .hero { display: none; }
  .panel { min-height: 100vh; }
}
</style>
