<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">批阅中心</h2>
        <div class="page-sub">选择作业后即可查看全部提交、评分与退回修改</div>
      </div>
      <el-select v-model="currentId" placeholder="选择待批阅作业" filterable class="grading-select" @change="loadDetail">
        <el-option v-for="a in assignments" :key="a.id" :label="`${a.title}（${a.ungradedCount} 待批）`" :value="a.id" />
      </el-select>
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
          <div class="stat-label">截止时间</div>
          <div class="stat-value" style="font-size: 16px; margin-top: 14px">{{ detail.assignment.deadline }}</div>
          <div class="stat-foot">{{ detail.assignment.courseName }}</div>
        </div>
      </div>

      <div class="card mt-16">
        <el-tabs v-model="tab">
          <el-tab-pane label="已提交" name="submitted">
            <el-table :data="detail.items" size="large">
              <el-table-column label="学生" width="200">
                <template #default="{ row }">
                  <div class="cell-strong">{{ row.studentName }}</div>
                  <div class="cell-sub">{{ row.studentNo }} · {{ row.clazzName }}</div>
                </template>
              </el-table-column>
              <el-table-column prop="submitTime" label="提交时间" width="170" />
              <el-table-column label="状态" width="120">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.status === 'GRADED' ? 'success' : row.status === 'RETURNED' ? 'warning' : 'info'">
                    {{ row.statusLabel }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="相似度" width="110">
                <template #default="{ row }">
                  <span :class="{ danger: row.similarity > 40 }">{{ row.similarity ?? 0 }}%</span>
                </template>
              </el-table-column>
              <el-table-column label="得分" width="110">
                <template #default="{ row }">
                  <b v-if="row.score != null">{{ row.score }}</b>
                  <span v-else class="muted">未评分</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <el-button size="small" type="primary" text @click="openGrade(row)">批阅</el-button>
                  <el-button size="small" text @click="viewContent(row)">查看内容</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`未提交（${detail.notSubmitted.length}）`" name="missing">
            <el-table :data="detail.notSubmitted" size="large">
              <el-table-column prop="studentName" label="学生" width="200" />
              <el-table-column prop="studentNo" label="学号" width="180" />
              <el-table-column prop="clazzName" label="班级" />
              <el-table-column label="操作" width="160">
                <template #default="{ row }">
                  <el-button size="small" text type="warning" @click="remind(row)">提醒提交</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>
    <el-empty v-else description="请选择需要批阅的作业" />

    <el-dialog v-model="gradeDialog" title="批阅作业" width="760px" top="5vh">
      <div v-if="current" class="grade-head">
        <div>
          <b>{{ current.studentName }}</b>
          <span class="muted" style="margin-left: 8px">{{ current.studentNo }} · {{ current.clazzName }}</span>
        </div>
        <div class="muted" style="font-size: 12px">提交时间 {{ current.submitTime }}</div>
      </div>
      <pre class="code-block">{{ current?.content }}</pre>
      <el-form label-width="80px" class="mt-16">
        <el-form-item :label="`得分`">
          <el-input-number v-model="gradeForm.score" :min="0" :max="detail?.assignment.totalScore || 100" :step="1" />
          <span class="muted" style="margin-left: 10px">满分 {{ detail?.assignment.totalScore || 100 }}</span>
        </el-form-item>
        <el-form-item label="评语">
          <el-input v-model="gradeForm.comment" type="textarea" :rows="3" placeholder="填写评语与改进建议" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="gradeDialog = false">取消</el-button>
        <el-button type="warning" plain @click="doReturn">退回修改</el-button>
        <el-button type="primary" :loading="saving" @click="doGrade">保存评分</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { assignmentApi, submissionApi } from '../api'

const assignments = ref([])
const currentId = ref(null)
const detail = ref(null)
const tab = ref('submitted')
const gradeDialog = ref(false)
const saving = ref(false)
const current = ref(null)
const gradeForm = reactive({ score: 90, comment: '' })

async function loadList() {
  assignments.value = await assignmentApi.list()
  const first = assignments.value.find((a) => a.ungradedCount > 0) || assignments.value[0]
  if (first) {
    currentId.value = first.id
    await loadDetail()
  }
}

async function loadDetail() {
  if (!currentId.value) return
  detail.value = await submissionApi.byAssignment(currentId.value)
}

function openGrade(row) {
  current.value = row
  gradeForm.score = row.score ?? 90
  gradeForm.comment = row.comment || ''
  gradeDialog.value = true
}

function viewContent(row) {
  ElMessageBox.alert(`<pre style="white-space:pre-wrap;font-family:Consolas,monospace;font-size:12.5px;line-height:1.7;max-height:52vh;overflow:auto;margin:0">${escapeHtml(row.content || '')}</pre>`, `${row.studentName} 的提交`, {
    dangerouslyUseHTMLString: true,
    customStyle: { width: '720px' }
  })
}

function escapeHtml(text) {
  return String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}

async function doGrade() {
  saving.value = true
  try {
    await submissionApi.grade(current.value.id, { score: gradeForm.score, comment: gradeForm.comment, status: 'GRADED' })
    ElMessage.success('评分已保存')
    gradeDialog.value = false
    await loadDetail()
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

function remind(row) {
  ElMessage.success(`已向 ${row.studentName} 发送提交提醒`)
}

onMounted(loadList)
</script>

<style scoped>
.cell-strong { font-weight: 600; font-size: 13.5px; }
.cell-sub { font-size: 12px; color: var(--text-3); margin-top: 2px; }
.danger { color: #f03e3e; font-weight: 600; }
.grade-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.grading-select { width: 360px; max-width: 100%; }

@media (max-width: 720px) {
  .grade-head { flex-direction: column; align-items: flex-start; gap: 8px; }
  .grading-select { width: 100%; }
}
</style>
