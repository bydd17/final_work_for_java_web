<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">作业管理</h2>
        <div class="page-sub">共 {{ list.length }} 次作业，支持按教学班、状态与类型筛选</div>
      </div>
      <el-button v-if="canEdit" type="primary" :icon="Plus" @click="openDialog()">发布作业</el-button>
    </div>

    <div class="card" style="padding: 14px 16px">
      <div class="flex gap-12" style="flex-wrap: wrap">
        <el-input v-model="query.keyword" placeholder="搜索作业标题" clearable style="width: 220px" :prefix-icon="Search" @change="load" />
        <el-select v-model="query.teachingClassId" placeholder="全部教学班" clearable filterable style="width: 250px" @change="load">
          <el-option v-for="tc in teachingClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="load">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已截止" value="CLOSED" />
        </el-select>
        <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 130px" @change="load">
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
        <el-table-column label="作业信息" min-width="320">
          <template #default="{ row }">
            <div class="title-cell" @click="router.push(`/assignments/${row.id}`)">
              <div class="t1">
                <span>{{ row.title }}</span>
                <el-tag v-if="row.className" size="small" type="info" effect="plain" style="margin-left: 8px; font-weight: 500">
                  {{ row.className }}
                </el-tag>
              </div>
              <div class="t2">
                {{ row.courseName }} · {{ row.teachingClassName }}
                <span v-if="row.type === 'CODING' && row.testCaseCount"> · {{ row.testCaseCount }} 组测试点</span>
                <span v-if="row.type === 'EXERCISE' && row.questionCount"> · {{ row.questionCount }} 道客观题</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.type)" effect="plain" size="small">{{ row.typeLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="105">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status, row.expired)" size="small" effect="light">
              {{ row.expired && row.status === 'PUBLISHED' ? '已截止' : row.statusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="165">
          <template #default="{ row }">
            <div :class="{ 'warn-text': row.expired }">{{ row.deadline }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="满分" width="80" />
        <el-table-column v-if="canEdit" label="提交/应交" width="110">
          <template #default="{ row }">{{ row.submittedCount ?? 0 }} / {{ row.studentCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column v-else label="我的状态" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.myStatus === 'GRADED' ? 'success' : row.myStatus === 'RETURNED' ? 'warning' : row.myStatus === 'SUBMITTED' ? 'primary' : 'info'">
              {{ row.myScore != null ? `${row.myScore} 分` : row.myStatusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="router.push(`/assignments/${row.id}`)">
              {{ store.isStudent ? '去作答' : '详情' }}
            </el-button>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑作业' : '发布作业'" width="860px" top="4vh">
      <el-form :model="form" label-width="96px">
        <el-form-item label="教学班" required>
          <el-select v-model="form.teachingClassId" placeholder="选择教学班" style="width: 100%" filterable :disabled="!!form.id">
            <el-option v-for="tc in teachingClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="作业标题" required>
          <el-input v-model="form.title" placeholder="例如：数据结构 · 编程实践：两数之和" />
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
          <el-form-item label="满分" style="width: 220px">
            <el-input-number v-model="form.totalScore" :min="10" :max="150" style="width: 100%" />
          </el-form-item>
        </div>
        <div class="flex gap-12">
          <el-form-item label="截止时间" required style="flex: 1">
            <el-date-picker
              v-model="form.deadline"
              type="datetime"
              placeholder="选择截止时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="允许迟交" style="width: 160px">
            <el-switch v-model="form.allowLate" />
          </el-form-item>
        </div>
        <el-form-item label="作业说明">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="描述作业背景与目标" />
        </el-form-item>
        <el-form-item label="提交要求">
          <el-input v-model="form.requirement" type="textarea" :rows="2" placeholder="填写输入输出格式、提交规范等" />
        </el-form-item>

        <!-- 编程题专属配置：初始代码模板 + 测试用例 -->
        <template v-if="form.type === 'CODING'">
          <el-divider content-position="left">编程题配置</el-divider>
          <el-form-item label="默认语言">
            <el-radio-group v-model="form.defaultLanguage">
              <el-radio value="java">Java 21</el-radio>
              <el-radio value="python">Python 3</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="初始代码模板">
            <el-input
              v-model="form.starterCode"
              type="textarea"
              :rows="5"
              placeholder="给学生的初始代码骨架（如 public class Main { ... }）"
              input-style="font-family: Consolas, monospace; font-size: 12.5px"
            />
          </el-form-item>
          <el-form-item label="测试用例">
            <div style="width: 100%">
              <div v-for="(tc, idx) in form.testCases" :key="idx" class="sub-card">
                <div class="flex-between mb-8">
                  <b>测试点 #{{ idx + 1 }}</b>
                  <div class="flex gap-12" style="align-items: center">
                    <el-checkbox v-model="tc.sample">公开样例</el-checkbox>
                    <el-input-number v-model="tc.scoreWeight" :min="1" :max="100" size="small" style="width: 110px" />
                    <el-button size="small" text type="danger" @click="form.testCases.splice(idx, 1)">删除</el-button>
                  </div>
                </div>
                <div class="grid grid-2" style="gap: 10px">
                  <el-input v-model="tc.inputData" type="textarea" :rows="2" placeholder="标准输入 (stdin)" />
                  <el-input v-model="tc.expectedOutput" type="textarea" :rows="2" placeholder="期望输出 (stdout)" />
                </div>
              </div>
              <el-button size="small" plain type="primary" :icon="Plus" @click="addTestCase">新增测试用例</el-button>
            </div>
          </el-form-item>
        </template>

        <!-- 课后习题专属配置：结构化客观题 -->
        <template v-if="form.type === 'EXERCISE'">
          <el-divider content-position="left">题目配置</el-divider>
          <el-form-item label="提交后显答案">
            <el-switch v-model="form.showAnswerAfterSubmit" active-text="允许学生提交后查看标准答案与解析" />
          </el-form-item>
          <el-form-item label="题目列表">
            <div style="width: 100%">
              <div v-for="(q, idx) in form.questions" :key="idx" class="sub-card">
                <div class="flex-between mb-8">
                  <div class="flex gap-8" style="align-items: center">
                    <b>第 {{ idx + 1 }} 题</b>
                    <el-select v-model="q.type" size="small" style="width: 105px" @change="onQuestionTypeChange(q)">
                      <el-option label="单选题" value="SINGLE" />
                      <el-option label="多选题" value="MULTIPLE" />
                      <el-option label="判断题" value="JUDGE" />
                      <el-option label="填空题" value="BLANK" />
                    </el-select>
                    <el-input-number v-model="q.score" :min="1" :max="100" size="small" style="width: 105px" />
                    <span class="muted" style="font-size: 12px">分</span>
                  </div>
                  <el-button size="small" text type="danger" @click="form.questions.splice(idx, 1)">删除</el-button>
                </div>
                <el-input v-model="q.stem" type="textarea" :rows="2" placeholder="请输入题干内容" class="mb-8" />
                <div v-if="q.type === 'SINGLE' || q.type === 'MULTIPLE'" class="mb-8">
                  <div v-for="(_, oi) in q.options" :key="oi" class="flex gap-8 mb-6">
                    <el-input v-model="q.options[oi]" size="small" :placeholder="`选项 ${String.fromCharCode(65 + oi)}`" />
                    <el-button v-if="q.options.length > 2" size="small" text type="danger" @click="q.options.splice(oi, 1)">×</el-button>
                  </div>
                  <el-button size="small" text type="primary" @click="q.options.push(`${String.fromCharCode(65 + q.options.length)}. `)">+ 添加选项</el-button>
                </div>
                <div class="grid grid-2" style="gap: 10px">
                  <el-select v-if="q.type === 'JUDGE'" v-model="q.correctAnswer" size="small" placeholder="选择正确答案">
                    <el-option label="正确 (TRUE)" value="TRUE" />
                    <el-option label="错误 (FALSE)" value="FALSE" />
                  </el-select>
                  <el-input
                    v-else
                    v-model="q.correctAnswer"
                    size="small"
                    :placeholder="q.type === 'MULTIPLE' ? '正确答案如 A,C' : q.type === 'BLANK' ? '多个等价答案用 | 分隔，如 n-1|n - 1' : '正确答案如 A'"
                  />
                  <el-input v-model="q.explanation" size="small" placeholder="题目解析（选填）" />
                </div>
              </div>
              <el-button size="small" plain type="primary" :icon="Plus" @click="addQuestion">新增客观题</el-button>
            </div>
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button
          v-if="form.id && (form.type === 'EXERCISE' || form.type === 'CODING')"
          type="warning"
          plain
          :loading="saving"
          @click="save(true)"
        >
          保存并重判
        </el-button>
        <el-button type="primary" :loading="saving" @click="save(false)">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { assignmentApi, teachingClassApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const canEdit = computed(() => store.role === 'TEACHER' || store.role === 'ADMIN')
const list = ref([])
const teachingClasses = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const query = reactive({ keyword: '', teachingClassId: null, status: '', type: '' })
const form = reactive({
  id: null,
  teachingClassId: null,
  title: '',
  type: 'CODING',
  totalScore: 100,
  deadline: '',
  allowLate: true,
  description: '',
  requirement: '',
  defaultLanguage: 'java',
  starterCode: '',
  showAnswerAfterSubmit: true,
  testCases: [],
  questions: []
})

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

function typeTag(t) {
  return { CODING: 'primary', EXERCISE: 'success', REPORT: 'warning', PROJECT: 'info' }[t] || 'info'
}

function statusType(status, expired) {
  if (expired && status === 'PUBLISHED') return 'info'
  return { DRAFT: 'info', PUBLISHED: 'primary', CLOSED: 'success' }[status] || 'info'
}

function addTestCase() {
  form.testCases.push({ inputData: '', expectedOutput: '', scoreWeight: 25, sample: form.testCases.length < 2, timeLimitMs: 3000 })
}

function addQuestion() {
  form.questions.push({
    id: null,
    type: 'SINGLE',
    stem: '',
    options: ['A. ', 'B. ', 'C. ', 'D. '],
    correctAnswer: 'A',
    score: 20,
    explanation: ''
  })
}

function onQuestionTypeChange(q) {
  if (q.type === 'JUDGE') {
    q.options = ['正确', '错误']
    q.correctAnswer = 'TRUE'
  } else if (q.type === 'BLANK') {
    q.options = []
    q.correctAnswer = ''
  } else if (!q.options || q.options.length < 2) {
    q.options = ['A. ', 'B. ', 'C. ', 'D. ']
  }
}

async function openDialog(row) {
  Object.assign(form, {
    id: null, teachingClassId: query.teachingClassId || null, title: '', type: 'CODING', totalScore: 100,
    deadline: '', allowLate: true, description: '', requirement: '', defaultLanguage: 'java',
    starterCode: '', showAnswerAfterSubmit: true, testCases: [], questions: []
  })
  if (row) {
    const detail = await assignmentApi.detail(row.id)
    Object.assign(form, {
      ...detail,
      teachingClassId: detail.teachingClassId,
      testCases: (detail.testCases || []).map((c) => ({ ...c })),
      questions: (detail.questions || []).map((q) => ({ ...q, options: [...(q.options || [])] }))
    })
  }
  dialog.value = true
}

async function save(andRegrade = false) {
  if (!form.teachingClassId || !form.title || !form.deadline) {
    ElMessage.warning('请填写教学班、标题与截止时间')
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    if (form.type !== 'CODING') delete payload.testCases
    if (form.type !== 'EXERCISE') delete payload.questions
    const saved = await assignmentApi.save(payload)
    if (andRegrade && saved?.id) {
      const res = await assignmentApi.regrade(saved.id)
      ElMessage.success(`保存成功，已自动重判 ${res.updatedCount} 份提交`)
    } else {
      ElMessage.success('保存成功')
    }
    dialog.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function publish(row) {
  await ElMessageBox.confirm(`确认发布「${row.title}」？发布后将通知全班学生。`, '发布确认', { type: 'info' })
  await assignmentApi.publish(row.id)
  ElMessage.success('已发布')
  load()
}

async function close(row) {
  await ElMessageBox.confirm(`确认截止「${row.title}」？截止后学生无法再提交。`, '截止确认', { type: 'warning' })
  await assignmentApi.close(row.id)
  ElMessage.success('已截止')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除「${row.title}」及其全部提交？`, '删除确认', { type: 'error' })
  await assignmentApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  if (route.query.teachingClassId) {
    query.teachingClassId = Number(route.query.teachingClassId)
  }
  teachingClasses.value = await teachingClassApi.list()
  await load()
})
</script>

<style scoped>
.title-cell { cursor: pointer; }
.t1 { font-size: 13.8px; font-weight: 600; color: var(--text-1); display: flex; align-items: center; flex-wrap: wrap; }
.title-cell:hover .t1 { color: var(--primary); }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 3px; }
.warn-text { color: #e03131; font-weight: 500; }
.sub-card { border: 1px solid #e6ebf5; border-radius: 10px; padding: 12px; margin-bottom: 10px; background: #fafcff; }
.mb-8 { margin-bottom: 8px; }
.mb-6 { margin-bottom: 6px; }
</style>
