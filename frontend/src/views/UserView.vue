<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">用户管理</h2>
        <div class="page-sub">共 {{ total }} 个账号，支持按角色、班级与状态筛选</div>
      </div>
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增用户</el-button>
    </div>

    <div class="card" style="padding: 14px 16px">
      <div class="flex gap-12" style="flex-wrap: wrap">
        <el-input v-model="query.keyword" placeholder="姓名 / 账号 / 学号" clearable :prefix-icon="Search" style="width: 220px" @change="search" />
        <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 140px" @change="search">
          <el-option label="管理员" value="ADMIN" />
          <el-option label="教师" value="TEACHER" />
          <el-option label="学生" value="STUDENT" />
        </el-select>
        <el-select v-model="query.clazzId" placeholder="全部班级" clearable filterable style="width: 180px" @change="search">
          <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
          <el-option label="正常" value="ACTIVE" />
          <el-option label="停用" value="DISABLED" />
        </el-select>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt-16" style="padding: 6px 4px">
      <el-table :data="list" v-loading="loading" size="large">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="flex gap-12" style="align-items: center">
              <div class="avatar">{{ row.avatar }}</div>
              <div>
                <div class="t1">{{ row.name }}</div>
                <div class="t2">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.role === 'ADMIN' ? 'danger' : row.role === 'TEACHER' ? 'warning' : 'primary'" effect="light">
              {{ row.roleLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="clazzName" label="班级" min-width="160" />
        <el-table-column prop="title" label="职称" width="120" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" text @click="toggleStatus(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
            <el-button size="small" text type="warning" @click="resetPwd(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="flex" style="justify-content: flex-end; padding: 12px 12px 4px">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑用户' : '新增用户'" width="640px">
      <el-form :model="form" label-width="80px">
        <div class="flex gap-12">
          <el-form-item label="账号" required style="flex: 1">
            <el-input v-model="form.username" :disabled="!!form.id" placeholder="学号 / 工号" />
          </el-form-item>
          <el-form-item label="姓名" required style="flex: 1">
            <el-input v-model="form.name" />
          </el-form-item>
        </div>
        <div class="flex gap-12">
          <el-form-item label="角色" style="flex: 1">
            <el-select v-model="form.role" style="width: 100%">
              <el-option label="管理员" value="ADMIN" />
              <el-option label="教师" value="TEACHER" />
              <el-option label="学生" value="STUDENT" />
            </el-select>
          </el-form-item>
          <el-form-item label="学号" style="flex: 1">
            <el-input v-model="form.studentNo" />
          </el-form-item>
        </div>
        <div class="flex gap-12">
          <el-form-item label="班级" style="flex: 1">
            <el-select v-model="form.clazzId" clearable filterable style="width: 100%">
              <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="职称" style="flex: 1">
            <el-input v-model="form.title" placeholder="教师职称" />
          </el-form-item>
        </div>
        <div class="flex gap-12">
          <el-form-item label="邮箱" style="flex: 1"><el-input v-model="form.email" /></el-form-item>
          <el-form-item label="电话" style="flex: 1"><el-input v-model="form.phone" /></el-form-item>
        </div>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { orgApi, userApi } from '../api'

const list = ref([])
const total = ref(0)
const classes = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const query = reactive({ keyword: '', role: '', clazzId: null, status: '', page: 1, size: 10 })
const form = reactive({ id: null, username: '', name: '', role: 'STUDENT', studentNo: '', clazzId: null, title: '', email: '', phone: '', password: '' })

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    Object.keys(params).forEach((k) => (params[k] === '' || params[k] === null) && delete params[k])
    const res = await userApi.list(params)
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  Object.assign(query, { keyword: '', role: '', clazzId: null, status: '', page: 1 })
  load()
}

function openDialog(row) {
  Object.assign(form, {
    id: null, username: '', name: '', role: 'STUDENT', studentNo: '', clazzId: null,
    title: '', email: '', phone: '', password: ''
  })
  if (row) Object.assign(form, { ...row })
  dialog.value = true
}

async function save() {
  if (!form.username || !form.name) {
    ElMessage.warning('请填写账号与姓名')
    return
  }
  saving.value = true
  try {
    if (form.id) await userApi.update(form.id, { ...form })
    else await userApi.create({ ...form })
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await userApi.updateStatus(row.id, next)
  ElMessage.success('状态已更新')
  load()
}

async function resetPwd(row) {
  await ElMessageBox.confirm(`将 ${row.name} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  await userApi.resetPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}

onMounted(async () => {
  await load()
  classes.value = await orgApi.classes()
})
</script>

<style scoped>
.avatar {
  width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center;
  background: #eef2ff; color: #4f7cf5; font-weight: 650; font-size: 13px;
}
.t1 { font-size: 13.5px; font-weight: 600; }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 2px; }
</style>
