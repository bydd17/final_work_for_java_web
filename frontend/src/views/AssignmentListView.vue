<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">作业管理</h2>
        <div class="page-sub">共 {{ list.length }} 次作业，支持按课程、状态与类型筛选</div>
      </div>
      <el-button v-if="canEdit" type="primary" :icon="Plus" @click="openDialog()">发布作业</el-button>
    </div>

    <div class="card" style="padding: 14px 16px">
      <div class="flex gap-12" style="flex-wrap: wrap">
        <el-input v-model="query.keyword" placeholder="搜索作业标题" clearable style="width: 220px" :prefix-icon="Search" @change="load" />
        <el-select v-model="query.teachingClassId" placeholder="全部教学班" clearable style="width: 220px" @change="load">
          <el-option v-for="tc in teachingClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px" @change="load">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已截止" value="CLOSED" />
        </el-select>
        <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 140px" @change="load">
          <el-option label="编程题" value="CODING" />
          <el-option label="课后习题" value="EXERCISE" />
          <el-option label="实验报告" value="REPORT" />
          <el-option label="课程项目" value="PROJECT" />
        </el-select>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt-16" style="padding: 6px 4px">
      <el-table :data="list" v-loading="loading" size="large" style="width: 100%">
        <el-table-column label="作业信息" min-width="300">
          <template #default="{ row }">
            <div class="title-cell" @click="router.push(`/assignments/${row.id}`)">
              <div class="t1">{{ row.title }}</div>
              <div class="t2">{{ row.courseName }} · {{ row.teachingClassName }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }"><el-tag effect="plain" size="small">{{ row.typeLabel }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status, row.expired)" size="small" effect="light">
              {{ row.expired && row.status === 'PUBLISHED' ? '已截止' : row.statusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="170">
          <template #default="{ row }">
            <div :class="{ 'warn-text': row.expired }">{{ row.deadline }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="满分" width="90" />
        <el-table-column v-if="canEdit" label="提交/应交" width="120">
          <template #default="{ row }">{{ row.submittedCount ?? 0 }} / {{ row.studentCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="router.push(`/assignments/${row.id}`)">详情</el-button>
            <template v-if="canEdit">
              <el-button size="small" text @click="openDialog(row)">编辑</el-button>
              <el-button v-if="row.status === 'DRAFT'" size="small" text type="success" @click="publish(row)">发布</el-button>
              <el-button v-else-if="row.status === 'PUBLISHED'" size="small" text type="warning" @click="close(row)">截止</el-button>
              <el-button v-if="store.role === 'ADMIN'" size="small" text type="danger" @click="remove(row)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑作业' : '发布作业'" width="680px" top="6vh">
      <el-form :model="form" label-width="92px">
        <el-form-item label="教学班" required>
          <el-select v-model="form.teachingClassId" placeholder="选择教学班" style="width: 100%" filterable>
            <el-option v-for="tc in teachingClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="作业标题" required>
          <el-input v-model="form.title" placeholder="例如：数据结构 · 编程实现二叉树遍历" />
        </el-form-item>
        <div class="flex gap-12">
          <el-form-item label="作业类型" style="flex: 1">
            <el-select v-model="form.type" style="width: 100%">
              <el-option label="编程题" value="CODING" />
              <el-option label="课后习题" value="EXERCISE" />
              <el-option label="实验报告" value="REPORT" />
              <el-option label="课程项目" value="PROJECT" />
            </el-select>
          </el-form-item>
          <!-- 宽度必须给足：标签占 92px，数字框两侧的步进按钮还会各吃掉约 32px，
               170px 时输入区被压到 0 宽，"100" 在视觉上完全消失（本地实测 clientWidth=0） -->
          <el-form-item label="满分" style="width: 240px">
            <el-input-number v-model="form.totalScore" :min="10" :max="150" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="截止时间" required>
          <el-date-picker
            v-model="form.deadline"
            type="datetime"
            placeholder="选择截止时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="允许迟交"><el-switch v-model="form.allowLate" /></el-form-item>
        <el-form-item label="作业说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="描述作业背景与目标" />
        </el-form-item>
        <el-form-item label="提交要求">
          <el-input v-model="form.requirement" type="textarea" :rows="4" placeholder="填写提交格式、评分要点等" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { assignmentApi, teachingClassApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const router = useRouter()
const canEdit = computed(() => store.role === 'TEACHER' || store.role === 'ADMIN')
const list = ref([])
const teachingClasses = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const query = reactive({ keyword: '', teachingClassId: null, status: '', type: '' })
const form = reactive({ id: null, teachingClassId: null, title: '', type: 'CODING', totalScore: 100, deadline: '', allowLate: true, description: '', requirement: '' })

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    Object.keys(params).forEach((k) => (params[k] === '' || params[k] === null) && delete params[k])
    list.value = await assignmentApi.list(params)
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(query, { keyword: '', teachingClassId: null, status: '', type: '' })
  load()
}

function statusType(status, expired) {
  if (expired && status === 'PUBLISHED') return 'info'
  return { DRAFT: 'info', PUBLISHED: 'primary', CLOSED: 'success' }[status] || 'info'
}

function openDialog(row) {
  Object.assign(form, {
    id: null, teachingClassId: null, title: '', type: 'CODING', totalScore: 100,
    deadline: '', allowLate: true, description: '', requirement: ''
  })
  if (row) Object.assign(form, { ...row, teachingClassId: row.teachingClassId })
  dialog.value = true
}

async function save() {
  if (!form.teachingClassId || !form.title || !form.deadline) {
    ElMessage.warning('请填写教学班、标题与截止时间')
    return
  }
  saving.value = true
  try {
    await assignmentApi.save({ ...form })
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function publish(row) {
  await assignmentApi.publish(row.id)
  ElMessage.success('作业已发布')
  load()
}

async function close(row) {
  await ElMessageBox.confirm('截止后学生将无法继续提交，确认截止该作业？', '提示', { type: 'warning' })
  await assignmentApi.close(row.id)
  ElMessage.success('已截止')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除作业「${row.title}」？`, '删除确认', { type: 'warning' })
  await assignmentApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  if (canEdit.value) teachingClasses.value = await teachingClassApi.list()
})
</script>

<style scoped>
.title-cell { cursor: pointer; }
.t1 { font-size: 13.8px; font-weight: 600; }
.t1:hover { color: var(--primary); }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 3px; }
.warn-text { color: #f03e3e; }
</style>
