<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">专业与班级</h2>
        <div class="page-sub">维护学院专业结构，班级归属到专业后即可在用户管理中指派</div>
      </div>
    </div>

    <div class="grid grid-2" style="align-items: start">
      <div class="card">
        <div class="card-title">
          <span>专业列表（{{ majors.length }}）</span>
          <el-button size="small" type="primary" plain :icon="Plus" @click="openMajor()">新增专业</el-button>
        </div>
        <el-table :data="majors" size="large">
          <el-table-column prop="code" label="代码" width="100" />
          <el-table-column label="专业名称" min-width="180">
            <template #default="{ row }">
              <div class="t1">{{ row.name }}</div>
              <div class="t2">{{ row.college || '未设置学院' }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="classCount" label="班级" width="80" />
          <el-table-column prop="courseCount" label="课程" width="80" />
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="openMajor(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeMajor(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-title">
          <span>班级列表（{{ classes.length }}）</span>
          <div class="flex gap-8">
            <el-select v-model="majorFilter" placeholder="全部专业" clearable size="small" style="width: 150px" @change="loadClasses">
              <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
            </el-select>
            <el-button size="small" type="primary" plain :icon="Plus" @click="openClazz()">新增班级</el-button>
          </div>
        </div>
        <el-table :data="classes" size="large">
          <el-table-column prop="name" label="班级名称" min-width="160" />
          <el-table-column prop="grade" label="年级" width="80" />
          <el-table-column prop="majorName" label="专业" min-width="140" />
          <el-table-column prop="studentCount" label="学生数" width="90" />
          <el-table-column prop="advisor" label="班主任" width="100" />
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="openClazz(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeClazz(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="majorDialog" :title="majorForm.id ? '编辑专业' : '新增专业'" width="520px">
      <el-form :model="majorForm" label-width="80px">
        <el-form-item label="专业代码" required><el-input v-model="majorForm.code" /></el-form-item>
        <el-form-item label="专业名称" required><el-input v-model="majorForm.name" /></el-form-item>
        <el-form-item label="所属学院"><el-input v-model="majorForm.college" /></el-form-item>
        <el-form-item label="专业简介"><el-input v-model="majorForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="majorDialog = false">取消</el-button>
        <el-button type="primary" @click="saveMajor">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="clazzDialog" :title="clazzForm.id ? '编辑班级' : '新增班级'" width="520px">
      <el-form :model="clazzForm" label-width="80px">
        <el-form-item label="班级名称" required><el-input v-model="clazzForm.name" placeholder="如 计科2301" /></el-form-item>
        <el-form-item label="所属专业" required>
          <el-select v-model="clazzForm.majorId" style="width: 100%">
            <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="年级"><el-input-number v-model="clazzForm.grade" :min="2018" :max="2035" style="width: 100%" /></el-form-item>
        <el-form-item label="班主任"><el-input v-model="clazzForm.advisor" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="clazzDialog = false">取消</el-button>
        <el-button type="primary" @click="saveClazz">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { orgApi } from '../api'

const majors = ref([])
const classes = ref([])
const majorFilter = ref(null)
const majorDialog = ref(false)
const clazzDialog = ref(false)
const majorForm = reactive({ id: null, code: '', name: '', college: '', description: '' })
const clazzForm = reactive({ id: null, name: '', majorId: null, grade: 2023, advisor: '' })

async function loadMajors() {
  majors.value = await orgApi.majors()
}

async function loadClasses() {
  classes.value = await orgApi.classes({ majorId: majorFilter.value })
}

function openMajor(row) {
  Object.assign(majorForm, { id: null, code: '', name: '', college: '', description: '' })
  if (row) Object.assign(majorForm, { ...row })
  majorDialog.value = true
}

async function saveMajor() {
  if (!majorForm.code || !majorForm.name) {
    ElMessage.warning('请填写专业代码与名称')
    return
  }
  await orgApi.saveMajor({ ...majorForm })
  ElMessage.success('保存成功')
  majorDialog.value = false
  await loadMajors()
}

async function removeMajor(row) {
  await ElMessageBox.confirm(`确认删除专业「${row.name}」？`, '删除确认', { type: 'warning' })
  await orgApi.removeMajor(row.id)
  ElMessage.success('已删除')
  await loadMajors()
}

function openClazz(row) {
  Object.assign(clazzForm, { id: null, name: '', majorId: majorFilter.value || null, grade: 2023, advisor: '' })
  if (row) Object.assign(clazzForm, { ...row })
  clazzDialog.value = true
}

async function saveClazz() {
  if (!clazzForm.name || !clazzForm.majorId) {
    ElMessage.warning('请填写班级名称与所属专业')
    return
  }
  await orgApi.saveClass({ ...clazzForm })
  ElMessage.success('保存成功')
  clazzDialog.value = false
  await loadClasses()
}

async function removeClazz(row) {
  await ElMessageBox.confirm(`确认删除班级「${row.name}」？`, '删除确认', { type: 'warning' })
  await orgApi.removeClass(row.id)
  ElMessage.success('已删除')
  await loadClasses()
}

onMounted(async () => {
  await loadMajors()
  await loadClasses()
})
</script>

<style scoped>
.t1 { font-size: 13.8px; font-weight: 600; }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 2px; }
</style>
