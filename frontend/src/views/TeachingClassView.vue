<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">教学班管理</h2>
        <div class="page-sub">共 {{ list.length }} 个教学班，点击卡片查看学生名单</div>
      </div>
      <el-button v-if="store.isAdmin" type="primary" :icon="Plus" @click="openDialog()">新建教学班</el-button>
    </div>

    <div v-if="store.isStudent" class="card mb-16">
      <div class="card-title">
        <span>可选教学班（{{ optional.length }}）</span>
        <el-button size="small" text :icon="Refresh" @click="loadOptional">刷新</el-button>
      </div>
      <el-table :data="optional" size="default" empty-text="暂无可选教学班">
        <el-table-column prop="courseName" label="课程" min-width="180" />
        <el-table-column prop="teacherName" label="任课教师" width="120" />
        <el-table-column prop="clazzName" label="上课班级" min-width="150" />
        <el-table-column prop="semester" label="学期" width="140" />
        <el-table-column prop="schedule" label="时间" width="140" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" plain @click="enroll(row)">选课</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="grid grid-3">
      <div class="card tc-card" v-for="tc in list" :key="tc.id" @click="openDetail(tc)">
        <div class="flex-between">
          <div class="tc-name">{{ tc.courseName }}</div>
          <el-tag size="small" effect="light">{{ tc.studentCount }} 人</el-tag>
        </div>
        <div class="tc-sub">{{ tc.name }}</div>
        <div class="tc-row"><span>任课教师</span><b>{{ tc.teacherName }}</b></div>
        <div class="tc-row"><span>上课班级</span><b>{{ tc.clazzName || '未指定' }}</b></div>
        <div class="tc-row"><span>时间地点</span><b>{{ tc.schedule }} · {{ tc.classroom }}</b></div>
        <div class="tc-row"><span>作业数量</span><b>{{ tc.assignmentCount }} 次</b></div>
        <div class="flex-between mt-16">
          <span class="muted" style="font-size: 12px">{{ tc.semester }}</span>
          <div>
            <el-button v-if="store.isAdmin" size="small" text @click.stop="openDialog(tc)">编辑</el-button>
            <el-button v-if="store.isStudent" size="small" text type="danger" @click.stop="drop(tc)">退课</el-button>
            <el-button size="small" text type="primary">学生名单</el-button>
          </div>
        </div>
      </div>
    </div>

    <el-drawer v-model="drawer" :title="current?.name + ' · 学生名单'" size="560px">
      <div class="flex-between mb-12">
        <span class="muted">共 {{ students.length }} 名学生</span>
        <el-button size="small" @click="router.push({ path: '/assignments', query: { teachingClassId: current?.id } })">查看该班作业</el-button>
      </div>
      <el-table :data="students" size="default">
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="clazzName" label="班级" />
      </el-table>
    </el-drawer>

    <el-dialog v-model="dialog" :title="form.id ? '编辑教学班' : '新建教学班'" width="640px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="课程" required>
          <el-select v-model="form.courseId" filterable style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="`${c.name}（${c.code}）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任课教师" required>
          <el-select v-model="form.teacherId" filterable style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="`${t.name}（${t.title || '教师'}）`" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="上课班级">
          <el-select v-model="form.clazzId" clearable style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学期"><el-input v-model="form.semester" /></el-form-item>
        <el-form-item label="上课时间"><el-input v-model="form.schedule" placeholder="如：周一 1-2节" /></el-form-item>
        <el-form-item label="上课地点"><el-input v-model="form.classroom" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { courseApi, orgApi, teachingClassApi, userApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const router = useRouter()
const list = ref([])
const optional = ref([])
const students = ref([])
const courses = ref([])
const classes = ref([])
const teachers = ref([])
const drawer = ref(false)
const dialog = ref(false)
const current = ref(null)
const form = reactive({ id: null, courseId: null, teacherId: null, clazzId: null, semester: '', schedule: '', classroom: '' })

async function load() {
  list.value = await teachingClassApi.list()
}

async function loadOptional() {
  if (!store.isStudent) return
  optional.value = await teachingClassApi.optional()
}

async function enroll(tc) {
  await ElMessageBox.confirm(`确认选修「${tc.courseName}」？`, '选课确认', { type: 'info' })
  await teachingClassApi.enroll(tc.id)
  ElMessage.success('选课成功')
  await load()
  await loadOptional()
}

async function drop(tc) {
  await ElMessageBox.confirm(`确认退选「${tc.courseName}」？已提交的作业记录会保留。`, '退课确认', { type: 'warning' })
  await teachingClassApi.drop(tc.id)
  ElMessage.success('已退课')
  await load()
  await loadOptional()
}

function openDialog(tc) {
  Object.assign(form, {
    id: tc?.id || null, courseId: tc?.courseId || null, teacherId: tc?.teacherId || null,
    clazzId: tc?.clazzId || null, semester: tc?.semester || list.value[0]?.semester || '',
    schedule: tc?.schedule || '周一 1-2节', classroom: tc?.classroom || ''
  })
  dialog.value = true
}

async function openDetail(tc) {
  current.value = tc
  const detail = await teachingClassApi.detail(tc.id)
  students.value = detail.students || []
  drawer.value = true
}

async function save() {
  if (!form.courseId || !form.teacherId) {
    ElMessage.warning('请选择课程与教师')
    return
  }
  await teachingClassApi.save({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}

onMounted(async () => {
  await load()
  if (store.isAdmin) {
    courses.value = await courseApi.list()
    classes.value = await orgApi.classes()
    teachers.value = await userApi.teachers()
  } else {
    await loadOptional()
  }
})
</script>

<style scoped>
.tc-card { cursor: pointer; transition: transform .18s ease, box-shadow .18s ease; }
.tc-card:hover { transform: translateY(-3px); box-shadow: var(--shadow-md); }
.tc-name { font-size: 15px; font-weight: 650; }
.tc-sub { font-size: 12px; color: var(--text-3); margin: 4px 0 12px; }
.tc-row { display: flex; justify-content: space-between; font-size: 12.8px; color: var(--text-3); padding: 5px 0; }
.tc-row b { color: var(--text-1); font-weight: 550; }
</style>
