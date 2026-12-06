<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">课程库</h2>
        <div class="page-sub">共 {{ list.length }} 门课程，课程代码全局唯一</div>
      </div>
      <div class="flex gap-12">
        <el-input v-model="keyword" placeholder="搜索课程名称或代码" clearable :prefix-icon="Search" style="width: 220px" @change="load" />
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增课程</el-button>
      </div>
    </div>

    <div class="card" style="padding: 6px 4px">
      <el-table :data="list" v-loading="loading" size="large">
        <el-table-column prop="code" label="课程代码" width="130" />
        <el-table-column label="课程名称" min-width="220">
          <template #default="{ row }">
            <div class="flex gap-8" style="align-items: center">
              <span class="color-dot" :style="{ background: row.color }"></span>
              <div>
                <div class="t1">{{ row.name }}</div>
                <div class="t2">{{ row.description || '暂无简介' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="majorName" label="所属专业" min-width="180" />
        <el-table-column prop="credit" label="学分" width="80" />
        <el-table-column prop="semester" label="开课学期" width="150" />
        <el-table-column prop="teachingClassCount" label="教学班" width="100" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑课程' : '新增课程'" width="600px">
      <el-form :model="form" label-width="90px">
        <div class="flex gap-12">
          <el-form-item label="课程代码" required style="flex: 1">
            <el-input v-model="form.code" placeholder="如 CS101" />
          </el-form-item>
          <el-form-item label="学分" style="width: 140px">
            <el-input-number v-model="form.credit" :min="0.5" :max="10" :step="0.5" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="课程名称" required>
          <el-input v-model="form.name" placeholder="如 数据结构" />
        </el-form-item>
        <el-form-item label="所属专业" required>
          <el-select v-model="form.majorId" style="width: 100%" placeholder="选择专业">
            <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开课学期"><el-input v-model="form.semester" placeholder="如 2026-2027-1" /></el-form-item>
        <el-form-item label="主题色">
          <el-color-picker v-model="form.color" />
        </el-form-item>
        <el-form-item label="课程简介">
          <el-input v-model="form.description" type="textarea" :rows="3" />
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
import { Plus, Search } from '@element-plus/icons-vue'
import { courseApi, orgApi } from '../api'

const list = ref([])
const majors = ref([])
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const form = reactive({ id: null, code: '', name: '', credit: 3, semester: '2026-2027-1', majorId: null, color: '#4f7cf5', description: '' })

async function load() {
  loading.value = true
  try {
    list.value = await courseApi.list({ keyword: keyword.value })
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  Object.assign(form, {
    id: null, code: '', name: '', credit: 3, semester: '2026-2027-1', majorId: null,
    color: '#4f7cf5', description: ''
  })
  if (row) Object.assign(form, { ...row })
  dialog.value = true
}

async function save() {
  if (!form.code || !form.name || !form.majorId) {
    ElMessage.warning('请填写课程代码、名称与所属专业')
    return
  }
  saving.value = true
  try {
    await courseApi.save({ ...form })
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除课程「${row.name}」？`, '删除确认', { type: 'warning' })
  await courseApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  await load()
  majors.value = await orgApi.majors()
})
</script>

<style scoped>
.t1 { font-size: 13.8px; font-weight: 600; }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 2px; }
.color-dot { width: 9px; height: 9px; border-radius: 50%; flex: 0 0 9px; display: inline-block; }
</style>
