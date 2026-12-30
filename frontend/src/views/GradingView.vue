<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">批阅中心</h2>
        <div class="page-sub">
          <template v-if="detail">
            当前批阅：<b>{{ detail.assignment.teachingClassName }}</b>
            <span v-if="detail.assignment.className">（{{ detail.assignment.className }}）</span>
            · {{ detail.assignment.typeLabel }}
          </template>
          <template v-else>先筛选教学班，再选择作业进行批阅与查重</template>
        </div>
      </div>

      <!-- 两级联动筛选：左侧选教学班，右侧按班级分组选作业 -->
      <div class="flex gap-8" style="flex-wrap: wrap">
        <el-select
          v-model="selectedClassId"
          placeholder="全部教学班"
          clearable
          filterable
          style="width: 240px"
          @change="onClassChange"
        >
          <el-option v-for="tc in teachingClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
        </el-select>

        <el-select
          v-model="currentId"
          placeholder="选择待批阅作业"
          filterable
          class="grading-select"
          @change="loadDetail"
        >
          <el-option-group v-for="grp in groupedAssignments" :key="grp.groupLabel" :label="grp.groupLabel">
            <el-option
              v-for="a in grp.items"
              :key="a.id"
              :label="`${a.title} [${a.className || a.teachingClassName}]（${a.ungradedCount} 待批）`"
              :value="a.id"
            >
              <div class="opt-row">
                <span class="opt-title">{{ a.title }}</span>
                <span class="opt-meta">
                  <el-tag size="small" type="info" effect="plain">{{ a.className || a.teachingClassName }}</el-tag>
                  <el-tag size="small" :type="a.ungradedCount > 0 ? 'warning' : 'success'" effect="light">
                    {{ a.ungradedCount }} 待批
                  </el-tag>
                </span>
              </div>
            </el-option>
          </el-option-group>
        </el-select>
      </div>
    </div>

    <template v-if="detail">
      <div class="grid grid-4">
        <div class="stat">
          <div class="stat-label">应交 / 已交</div>
          <div class="stat-value">{{ detail.studentCount }} / {{ detail.submittedCount }}</div>
          <div class="stat-foot">未提交 {{ detail.notSubmitted.length }} 人</div>
        </div>
        <div class="stat">
          <div class="stat-label">待批阅</div>
          <div class="stat-value" style="color: #f59f00">{{ detail.ungradedCount }}</div>
          <div class="stat-foot">已完成 {{ detail.gradedCount }} 份</div>
        </div>
        <div class="stat">
          <div class="stat-label">平均分</div>
          <div class="stat-value">{{ detail.averageScore }}</div>
          <div class="stat-foot">满分 {{ detail.assignment.totalScore }}</div>
        </div>
        <div class="stat">
          <div class="stat-label">所属班级</div>
          <div class="stat-value" style="font-size: 15px; margin-top: 12px">{{ detail.assignment.className || detail.assignment.teachingClassName }}</div>
          <div class="stat-foot">{{ detail.assignment.courseName }} · 截止 {{ detail.assignment.deadline }}</div>
        </div>
      </div>

      <div class="card mt-16">
        <el-tabs v-model="tab">
          <el-tab-pane :label="`已提交（${detail.items.length}）`" name="submitted">
            <el-table :data="detail.items" size="large">
              <el-table-column label="学生" width="200">
                <template #default="{ row }">
                  <div class="cell-strong">{{ row.studentName }}</div>
                  <div class="cell-sub">{{ row.studentNo }} · {{ row.clazzName }}</div>
                </template>
              </el-table-column>
              <el-table-column prop="submitTime" label="提交时间" width="165" />
              <el-table-column v-if="isAutoJudgeType" label="自动判题 / 批改" width="175">
                <template #default="{ row }">
                  <el-tag v-if="row.judgeStatus" size="small" :type="judgeTagType(row.judgeStatus)" effect="light">
                    {{ judgeShortLabel(row) }}
                  </el-tag>
                  <span v-else class="muted">-</span>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="105">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.status === 'GRADED' ? 'success' : row.status === 'RETURNED' ? 'warning' : 'info'">
                    {{ row.statusLabel }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="相似度" width="145">
                <template #default="{ row }">
                  <span :class="{ danger: row.similarity > 40 }">{{ row.similarity ?? 0 }}%</span>
                  <el-button
                    v-if="row.similarity > 0 && detail.assignment.type !== 'EXERCISE'"
                    size="small"
                    text
                    type="warning"
                    style="margin-left: 4px"
                    @click="openCompare(row)"
                  >
                    对比
                  </el-button>
                </template>
              </el-table-column>
              <el-table-column label="得分" width="95">
                <template #default="{ row }">
                  <b v-if="row.score != null">{{ row.score }}</b>
                  <span v-else class="muted">未评分</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="170" fixed="right">
                <template #default="{ row, $index }">
                  <el-button size="small" type="primary" text @click="openGrade(row, $index)">批阅</el-button>
                  <el-button size="small" text @click="viewContent(row)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane :label="`未提交（${detail.notSubmitted.length}）`" name="missing">
            <div class="flex-between mb-12" v-if="detail.notSubmitted.length">
              <span class="muted" style="font-size: 13px">共 {{ detail.notSubmitted.length }} 名学生尚未提交</span>
              <el-button type="warning" size="small" plain :loading="reminding" @click="remindAll">
                全部催交
              </el-button>
            </div>
            <el-table :data="detail.notSubmitted" size="large">
              <el-table-column prop="studentName" label="学生" width="200" />
              <el-table-column prop="studentNo" label="学号" width="180" />
              <el-table-column prop="clazzName" label="班级" />
              <el-table-column label="操作" width="160">
                <template #default="{ row }">
                  <el-button size="small" text type="warning" @click="remindOne(row)">提醒提交</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>
    <el-empty v-else description="请选择需要批阅的作业" />

    <!-- 批阅弹窗：宽屏分栏（左侧内容/测试点/客观题明细，右侧评分与快捷评语） -->
    <el-dialog v-model="gradeDialog" title="批阅作业" width="1020px" top="4vh">
      <div v-if="current" class="grade-head">
        <div>
          <b>{{ current.studentName }}</b>
          <span class="muted" style="margin-left: 8px">{{ current.studentNo }} · {{ current.clazzName }}</span>
          <el-tag v-if="current.late" size="small" type="danger" style="margin-left: 8px">迟交</el-tag>
          <el-tag v-if="current.similarity > 40" size="small" type="danger" effect="plain" style="margin-left: 8px">
            高相似度 {{ current.similarity }}%
          </el-tag>
        </div>
        <div class="muted" style="font-size: 12px">提交时间 {{ current.submitTime }} · 第 {{ current.submitCount }} 次提交</div>
      </div>

      <div class="grade-split mt-12">
        <!-- 左栏：提交内容 / 判题详情 / 客观题明细 -->
        <div class="grade-left">
          <!-- 编程题自动判题摘要与测试点 -->
          <template v-if="detail?.assignment.type === 'CODING'">
            <div v-if="current?.judgeStatus" class="judge-bar mb-12">
              <div class="flex-between">
                <div class="flex gap-8" style="align-items: center">
                  <el-tag :type="judgeTagType(current.judgeStatus)" effect="dark">{{ judgeShortLabel(current) }}</el-tag>
                  <span style="font-size: 13px">系统自动建议分：<b>{{ current.autoScore ?? 0 }}</b> 分</span>
                </div>
                <el-button size="small" type="primary" plain @click="gradeForm.score = current.autoScore ?? 0">
                  采纳自动分
                </el-button>
              </div>
              <div v-if="current.judgeDetail?.length" class="case-list mt-8">
                <div v-for="d in current.judgeDetail" :key="d.index" class="case-item" :class="d.passed ? 'ok' : 'bad'">
                  <span>#{{ d.index }} {{ d.sample ? '(样例)' : '(隐藏)' }}：{{ d.passed ? '通过' : d.status }}（{{ d.durationMs }}ms）</span>
                  <div v-if="!d.passed" class="case-err">
                    <template v-if="d.error">{{ d.error }}</template>
                    <template v-else>期望: {{ d.expectedOutput }} ｜ 实际: {{ d.actualOutput || '(空)' }}</template>
                  </div>
                </div>
              </div>
            </div>
            <CodeEditor :model-value="current?.content || ''" :language="current?.codeLanguage || 'java'" readonly height="320px" />
          </template>

          <!-- 课后习题逐题批改结果 -->
          <template v-else-if="detail?.assignment.type === 'EXERCISE' && current?.judgeDetail?.length">
            <div class="judge-bar mb-12 flex-between">
              <span>系统自动批改：答对 <b>{{ current.passedCases }}/{{ current.totalCases }}</b> 题，自动得分 <b>{{ current.autoScore }}</b> 分</span>
              <el-button size="small" type="primary" plain @click="gradeForm.score = current.autoScore ?? 0">采纳自动分</el-button>
            </div>
            <div class="obj-list">
              <div v-for="q in current.judgeDetail" :key="q.index" class="obj-item" :class="q.correct ? 'ok' : 'bad'">
                <div class="flex-between">
                  <b>{{ q.index }}. [{{ q.typeLabel }}] {{ q.stem }}</b>
                  <span>{{ q.correct ? `✓ +${q.score}分` : '✗ 0分' }}</span>
                </div>
                <div class="muted" style="font-size: 12px; margin-top: 4px">
                  学生作答：<b>{{ q.studentAnswer || '(未作答)' }}</b> ｜ 标准答案：<b>{{ q.correctAnswer }}</b>
                </div>
              </div>
            </div>
          </template>

          <!-- 实验报告 & 课程项目 -->
          <template v-else>
            <div v-if="current?.filePath" class="file-bar mb-12">
              <span>附件：<b>{{ current.fileName }}</b></span>
              <div class="flex gap-8">
                <a :href="fileApi.downloadUrl(current.filePath, current.fileName, true)" target="_blank">在线预览</a>
                <a :href="fileApi.downloadUrl(current.filePath, current.fileName, false)" target="_blank">下载附件</a>
              </div>
            </div>
            <pre class="code-block">{{ current?.content }}</pre>
          </template>
        </div>

        <!-- 右栏：评分、快捷评语与操作 -->
        <div class="grade-right">
          <el-form label-position="top">
            <el-form-item label="最终得分">
              <div class="flex gap-8" style="align-items: center">
                <el-input-number v-model="gradeForm.score" :min="0" :max="detail?.assignment.totalScore || 100" :step="1" />
                <span class="muted">/ {{ detail?.assignment.totalScore || 100 }} 分</span>
              </div>
            </el-form-item>
            <el-form-item label="常用快捷评语">
              <div class="quick-tags">
                <el-tag
                  v-for="tag in quickComments"
                  :key="tag"
                  size="small"
                  effect="plain"
                  class="q-tag"
                  @click="appendComment(tag)"
                >
                  + {{ tag }}
                </el-tag>
              </div>
            </el-form-item>
            <el-form-item label="评语与反馈">
              <el-input v-model="gradeForm.comment" type="textarea" :rows="5" placeholder="填写评语与改进建议" />
            </el-form-item>
          </el-form>
        </div>
      </div>

      <template #footer>
        <div class="flex-between">
          <el-button v-if="current?.similarity > 0 && detail?.assignment.type !== 'EXERCISE'" type="warning" text @click="openCompare(current)">
            查重对比 ({{ current.similarity }}%)
          </el-button>
          <span v-else></span>
          <div>
            <el-button @click="gradeDialog = false">取消</el-button>
            <el-button type="warning" plain @click="doReturn">退回修改</el-button>
            <el-button type="primary" plain :loading="saving" @click="doGrade(false)">保存评分</el-button>
            <el-button type="primary" :loading="saving" @click="doGrade(true)">保存并下一份</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 代码查重双栏对比弹窗 -->
    <el-dialog v-model="compareDialog" title="代码查重对比" width="980px" top="5vh">
      <div v-if="compareData" v-loading="compareLoading">
        <el-alert
          :type="(compareData.similarity || 0) > 40 ? 'error' : 'info'"
          :closable="false"
          show-icon
          class="mb-12"
          :title="`最高相似度：${compareData.similarity ?? 0}%`"
          :description="compareData.matched ? `对比对象：${compareData.matched.studentName}（${compareData.matched.studentNo}）` : '暂无相似对照提交'"
        />
        <div class="grid grid-2" style="gap: 12px" v-if="compareData.matched">
          <div>
            <div class="cmp-head">当前提交：{{ compareData.current.studentName }}（{{ compareData.current.submitTime }}）</div>
            <div class="diff-box">
              <div v-for="(line, i) in diffLeftLines" :key="i" class="diff-line" :class="{ same: line.same }">
                <span class="ln">{{ i + 1 }}</span><span>{{ line.text }}</span>
              </div>
            </div>
          </div>
          <div>
            <div class="cmp-head">相似来源：{{ compareData.matched.studentName }}（{{ compareData.matched.submitTime }}）</div>
            <div class="diff-box">
              <div v-for="(line, i) in diffRightLines" :key="i" class="diff-line" :class="{ same: line.same }">
                <span class="ln">{{ i + 1 }}</span><span>{{ line.text }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import CodeEditor from '../components/CodeEditor.vue'
import { assignmentApi, fileApi, submissionApi, teachingClassApi } from '../api'

const route = useRoute()
const teachingClasses = ref([])
const assignments = ref([])
const selectedClassId = ref(null)
const currentId = ref(null)
const detail = ref(null)
const tab = ref('submitted')
const gradeDialog = ref(false)
const saving = ref(false)
const reminding = ref(false)
const current = ref(null)
const currentIndex = ref(-1)
const gradeForm = reactive({ score: 90, comment: '' })

const compareDialog = ref(false)
const compareLoading = ref(false)
const compareData = ref(null)

const quickComments = [
  '测试点全部通过，代码规范清晰',
  '逻辑正确，建议补充边界处理与注释',
  '部分隐藏测试点未通过，请排查边界条件',
  '思路清晰，实验数据分析详实',
  '代码存在编译错误，请在线调试通过后重交'
]

const isAutoJudgeType = computed(() => ['CODING', 'EXERCISE'].includes(detail.value?.assignment?.type))

const filteredAssignments = computed(() => {
  if (!selectedClassId.value) return assignments.value
  return assignments.value.filter((a) => a.teachingClassId === selectedClassId.value)
})

const groupedAssignments = computed(() => {
  const map = new Map()
  for (const a of filteredAssignments.value) {
    const key = a.teachingClassName || a.courseName
    if (!map.has(key)) map.set(key, [])
    map.get(key).push(a)
  }
  return Array.from(map.entries()).map(([groupLabel, items]) => ({ groupLabel, items }))
})

function judgeTagType(status) {
  if (status === 'ACCEPTED' || status === 'AUTO_GRADED') return 'success'
  if (status === 'PARTIAL') return 'warning'
  return 'danger'
}

function judgeShortLabel(row) {
  if (row.judgeStatus === 'AUTO_GRADED') return `自动批改 ${row.passedCases}/${row.totalCases}`
  if (row.judgeStatus === 'ACCEPTED') return `AC ${row.passedCases}/${row.totalCases}`
  if (row.judgeStatus === 'PARTIAL') return `部分通过 ${row.passedCases}/${row.totalCases}`
  if (row.judgeStatus === 'COMPILE_ERROR') return '编译错误'
  if (row.judgeStatus === 'TIME_LIMIT') return '运行超时'
  return `${row.judgeStatus} ${row.passedCases ?? 0}/${row.totalCases ?? 0}`
}

async function loadList() {
  const [tcs, list] = await Promise.all([teachingClassApi.list(), assignmentApi.list()])
  teachingClasses.value = tcs
  assignments.value = list

  if (route.query.teachingClassId) {
    selectedClassId.value = Number(route.query.teachingClassId)
  }
  if (route.query.assignmentId) {
    currentId.value = Number(route.query.assignmentId)
  } else {
    const first = filteredAssignments.value.find((a) => a.ungradedCount > 0) || filteredAssignments.value[0]
    currentId.value = first?.id || null
  }
  if (currentId.value) {
    await loadDetail()
    if (route.query.submissionId && detail.value?.items) {
      const idx = detail.value.items.findIndex((i) => i.id === Number(route.query.submissionId))
      if (idx >= 0) openGrade(detail.value.items[idx], idx)
    }
  }
}

async function onClassChange() {
  const first = filteredAssignments.value.find((a) => a.ungradedCount > 0) || filteredAssignments.value[0]
  currentId.value = first?.id || null
  if (currentId.value) {
    await loadDetail()
  } else {
    detail.value = null
  }
}

async function loadDetail() {
  if (!currentId.value) return
  detail.value = await submissionApi.byAssignment(currentId.value)
}

function openGrade(row, idx) {
  current.value = row
  currentIndex.value = idx
  gradeForm.score = row.score ?? row.autoScore ?? 90
  gradeForm.comment = row.comment || ''
  gradeDialog.value = true
}

function appendComment(text) {
  gradeForm.comment = gradeForm.comment ? `${gradeForm.comment}；${text}` : text
}

function viewContent(row) {
  ElMessageBox.alert(
    `<pre style="white-space:pre-wrap;font-family:Consolas,monospace;font-size:12.5px;line-height:1.7;max-height:52vh;overflow:auto;margin:0">${escapeHtml(row.content || '')}</pre>`,
    `${row.studentName} 的提交`,
    { dangerouslyUseHTMLString: true, customStyle: { width: '740px' } }
  )
}

function escapeHtml(text) {
  return String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}

async function doGrade(nextAfterSave = false) {
  saving.value = true
  try {
    await submissionApi.grade(current.value.id, { score: gradeForm.score, comment: gradeForm.comment, status: 'GRADED' })
    ElMessage.success('评分已保存')
    await loadDetail()
    // 同步刷新顶部下拉待批数量
    assignments.value = await assignmentApi.list()
    if (nextAfterSave && detail.value?.items?.length) {
      const nextIdx = detail.value.items.findIndex((item, i) => i > currentIndex.value && item.status !== 'GRADED')
      const fallbackIdx = currentIndex.value + 1 < detail.value.items.length ? currentIndex.value + 1 : -1
      const targetIdx = nextIdx >= 0 ? nextIdx : fallbackIdx
      if (targetIdx >= 0) {
        openGrade(detail.value.items[targetIdx], targetIdx)
        return
      }
      ElMessage.info('已是最后一份提交')
    }
    gradeDialog.value = false
  } finally {
    saving.value = false
  }
}

async function doReturn() {
  await submissionApi.returnBack(current.value.id, { comment: gradeForm.comment || '请按作业要求修改后重新提交' })
  ElMessage.success('已退回给学生修改')
  gradeDialog.value = false
  await loadDetail()
}

async function remindAll() {
  reminding.value = true
  try {
    const res = await assignmentApi.remindAll(currentId.value)
    ElMessage.success(`已向 ${res.remindedCount} 名未提交学生发送站内提醒`)
  } finally {
    reminding.value = false
  }
}

function remindOne(row) {
  ElMessage.success(`已向 ${row.studentName} 发送提交提醒`)
}

async function openCompare(row) {
  compareDialog.value = true
  compareLoading.value = true
  try {
    compareData.value = await submissionApi.compare(row.id)
  } finally {
    compareLoading.value = false
  }
}

const diffLeftLines = computed(() => {
  if (!compareData.value?.matched) return []
  const rightSet = new Set(
    (compareData.value.matched.content || '').split(/\r?\n/).map((l) => l.trim()).filter((l) => l.length >= 4)
  )
  return (compareData.value.current.content || '').split(/\r?\n/).map((text) => ({
    text,
    same: rightSet.has(text.trim())
  }))
})

const diffRightLines = computed(() => {
  if (!compareData.value?.matched) return []
  const leftSet = new Set(
    (compareData.value.current.content || '').split(/\r?\n/).map((l) => l.trim()).filter((l) => l.length >= 4)
  )
  return (compareData.value.matched.content || '').split(/\r?\n/).map((text) => ({
    text,
    same: leftSet.has(text.trim())
  }))
})

onMounted(loadList)
</script>

<style scoped>
.grading-select { width: 400px; max-width: 100%; }
.opt-row { display: flex; justify-content: space-between; align-items: center; gap: 10px; width: 100%; }
.opt-title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 240px; }
.opt-meta { display: inline-flex; gap: 6px; align-items: center; flex-shrink: 0; }
.cell-strong { font-weight: 600; font-size: 13.5px; }
.cell-sub { font-size: 12px; color: var(--text-3); }
.danger { color: #e03131; font-weight: 600; }
.grade-head { display: flex; justify-content: space-between; align-items: center; padding-bottom: 10px; border-bottom: 1px solid var(--border); }
.grade-split { display: grid; grid-template-columns: 1.55fr 1fr; gap: 16px; }
@media (max-width: 900px) { .grade-split { grid-template-columns: 1fr; } }
.code-block { margin: 0; max-height: 420px; overflow: auto; background: #1e222a; color: #e6edf3; padding: 14px 16px; border-radius: 10px; font-family: Consolas, monospace; font-size: 12.8px; line-height: 1.7; white-space: pre-wrap; }
.judge-bar { background: #f5f8ff; border: 1px solid #dbe6ff; border-radius: 10px; padding: 10px 12px; }
.case-list { display: flex; flex-direction: column; gap: 6px; max-height: 160px; overflow: auto; }
.case-item { font-size: 12px; padding: 5px 8px; border-radius: 6px; }
.case-item.ok { background: #e6fcf5; color: #099268; }
.case-item.bad { background: #fff5f5; color: #c92a2a; }
.case-err { margin-top: 3px; font-family: Consolas, monospace; }
.obj-list { max-height: 360px; overflow: auto; display: flex; flex-direction: column; gap: 8px; }
.obj-item { padding: 10px 12px; border-radius: 8px; border: 1px solid #e9eef7; font-size: 13px; }
.obj-item.ok { background: #f4fcf8; border-color: #c3fae8; }
.obj-item.bad { background: #fff8f8; border-color: #ffc9c9; }
.file-bar { display: flex; justify-content: space-between; align-items: center; padding: 10px 12px; background: #f4f7fe; border-radius: 10px; font-size: 13px; }
.quick-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.q-tag { cursor: pointer; }
.q-tag:hover { background: #edf2ff; color: #4f7cf5; }
.cmp-head { font-size: 12.5px; font-weight: 600; margin-bottom: 6px; color: var(--text-2); }
.diff-box { max-height: 440px; overflow: auto; border: 1px solid #e5ebf5; border-radius: 8px; font-family: Consolas, monospace; font-size: 12px; background: #fafcff; }
.diff-line { display: flex; gap: 8px; padding: 2px 8px; white-space: pre-wrap; word-break: break-all; }
.diff-line.same { background: #fff0f0; color: #c92a2a; }
.ln { width: 28px; color: #9aa5b1; text-align: right; flex-shrink: 0; user-select: none; }
.mb-12 { margin-bottom: 12px; }
.mt-12 { margin-top: 12px; }
.mt-8 { margin-top: 8px; }
</style>
