<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">个人中心</h2>
        <div class="page-sub">查看个人档案信息并维护登录密码</div>
      </div>
    </div>

    <div class="grid grid-2 grid-profile">
      <div class="card profile">
        <div class="avatar-big">{{ profile.avatar || '?' }}</div>
        <div class="p-name">{{ profile.name }}</div>
        <div class="p-role">{{ profile.roleLabel }} · {{ profile.statusLabel }}</div>
        <div class="p-divider"></div>
        <div class="p-row"><span>登录账号</span><b>{{ profile.username }}</b></div>
        <div class="p-row" v-if="profile.studentNo"><span>学号</span><b>{{ profile.studentNo }}</b></div>
        <div class="p-row" v-if="profile.clazzName"><span>班级</span><b>{{ profile.clazzName }}</b></div>
        <div class="p-row" v-if="profile.majorName"><span>专业</span><b>{{ profile.majorName }}</b></div>
        <div class="p-row" v-if="profile.college"><span>学院</span><b>{{ profile.college }}</b></div>
        <div class="p-row" v-if="profile.title"><span>职称</span><b>{{ profile.title }}</b></div>
        <div class="p-row"><span>邮箱</span><b>{{ profile.email || '未填写' }}</b></div>
        <div class="p-row"><span>联系电话</span><b>{{ profile.phone || '未填写' }}</b></div>
        <div class="p-row"><span>注册时间</span><b>{{ profile.createdAt }}</b></div>
      </div>

      <div class="card">
        <div class="card-title"><span>修改密码</span><span class="muted" style="font-size: 12px">长度不少于 6 位</span></div>
        <el-form :model="pwd" label-width="92px">
          <el-form-item label="原密码" required>
            <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入当前密码" />
          </el-form-item>
          <el-form-item label="新密码" required>
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="请输入新密码" />
          </el-form-item>
          <el-form-item label="确认新密码" required>
            <el-input v-model="pwd.confirm" type="password" show-password placeholder="请再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="changePassword">保存新密码</el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
        <el-alert type="info" :closable="false" show-icon title="安全提示" description="请勿将账号密码告知他人，初始密码为 123456，首次登录后建议立即修改。" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const store = useUserStore()
const profile = reactive({})
const saving = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

async function load() {
  try {
    Object.assign(profile, await authApi.profile())
  } catch (e) {
    Object.assign(profile, store.user || {})
  }
}

function resetForm() {
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
}

async function changePassword() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwd.newPassword.length < 6) {
    ElMessage.warning('新密码长度不得少于 6 位')
    return
  }
  saving.value = true
  try {
    await authApi.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    resetForm()
    store.logout()
    router.push('/login')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile { text-align: center; }
.avatar-big {
  width: 76px; height: 76px; margin: 6px auto 14px; border-radius: 50%;
  display: grid; place-items: center; font-size: 30px; font-weight: 700; color: #fff;
  background: linear-gradient(135deg, #6f9bff, #4f7cf5); box-shadow: 0 10px 24px rgba(79, 124, 245, .32);
}
.p-name { font-size: 19px; font-weight: 700; }
.p-role { font-size: 12.5px; color: var(--text-3); margin-top: 5px; }
.p-divider { height: 1px; background: var(--line); margin: 18px 0 10px; }
.p-row { display: flex; justify-content: space-between; padding: 9px 2px; font-size: 13px; border-bottom: 1px dashed var(--line); text-align: left; }
.p-row:last-child { border-bottom: none; }
.p-row span { color: var(--text-3); }
</style>
