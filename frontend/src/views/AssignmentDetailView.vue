<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.back()">返回</el-button>
        <h2 class="page-title" style="margin-top: 6px">{{ data.title }}</h2>
        <div class="page-sub">
          {{ data.courseName }} · {{ data.teachingClassName }} · 任课教师 {{ data.teacherName }}
        </div>
      </div>
      <div class="flex gap-8" style="align-items: center">
        <el-tag v-if="data.className" type="info" effect="plain">{{ data.className }}</el-tag>
        <el-tag :type="data.status === 'PUBLISHED' ? 'primary' : data.status === 'DRAFT' ? 'info' : 'success'" effect="light">
          {{ data.statusLabel }}
        </el-tag>
        <el-tag effect="plain">{{ data.typeLabel }}</el-tag>
      </div>
    </div>

    <div class="grid grid-2 grid-assign">
      <div class="card">
        <div class="card-title"><span>作业内容</span><span class="muted" style="font-size: 12px">发布时间 {{ data.publishTime }}</span></div>
        <p class="desc">{{ data.description || '暂无描述' }}</p>
        <div class="block-title">提交要求</div>
        <pre class="requirement">{{ data.requirement || '无' }}</pre>

        <!-- 编程题公开样例 -->
        <template v-if="data.type === 'CODING' && data.testCases?.length">
          <div class="block-title">公开测试样例</div>
          <div class="sample-grid">
            <div v-for="(tc, idx) in data.testCases" :key="tc.id || idx" class="sample-box">
              <div class="sample-head">
                <b>样例 #{{ idx + 1 }}</b>
                <el-tag v-if="!tc.sample" size="small" type="warning" effect="plain">隐藏测试点</el-tag>
                <span class="muted" style="font-size: 11px">权重 {{ tc.scoreWeight }}</span>
              </div>
              <div class="sample-io">
                <div><span>输入：</span><pre>{{ tc.inputData }}</pre></div>
                <div><span>期望输出：</span><pre>{{ tc.expectedOutput }}</pre></div>
              </div>
            </div>
          </div>
        </template>
      </div>

      <div class="card">
        <div class="card-title"><span>作业概览</span></div>
        <div class="kv"><span>所属班级</span><b>{{ data.className || data.teachingClassName }}</b></div>
        <div class="kv"><span>截止时间</span><b :class="{ warn: data.expired }">{{ data.deadline }}</b></div>
        <div class="kv"><span>满分</span><b>{{ data.totalScore }} 分</b></div>
        <div class="kv"><span>迟交政策</span><b>{{ data.allowLate ? '允许迟交' : '不允许迟交' }}</b></div>
        <div class="kv"><span>应交 / 已交</span><b>{{ data.studentCount }} / {{ data.submittedCount }}</b></div>
        <div class="kv"><span>已批阅</span><b>{{ data.gradedCount }} 份</b></div>
        <div class="kv"><span>平均分</span><b>{{ data.averageScore }}</b></div>
        <el-progress class="mt-16" :percentage="Math.round(data.submitRate || 0)" :stroke-width="10" color="#4f7cf5" />
        <el-button
          v-if="!store.isStudent"
          type="primary"
          class="mt-16"
          style="width: 100%"
          @click="router.push({ path: '/grading', query: { assignmentId: data.id, teachingClassId: data.teachingClassId } })"
        >
          前往批阅中心
        </el-button>
        <el-button
          v-if="!store.isStudent && (data.type === 'EXERCISE' || data.type === 'CODING')"
          class="mt-8"
          style="width: 100%; margin-left: 0"
          :loading="regrading"
          @click="doRegrade"
        >
          重新判分
        </el-button>
      </div>
    </div>

    <!-- ==================== 学生作答区 ==================== -->
    <div class="card mt-16" v-if="store.isStudent">
      <div class="card-title">
        <span>{{ data.type === 'CODING' ? '在线编程与调试' : data.type === 'EXERCISE' ? '在线客观题作答' : '我的提交' }}</span>
        <span v-if="mySub" class="muted" style="font-size: 12px">
          {{ mySub.submitTime }} · 第 {{ mySub.submitCount }} 次提交
        </span>
      </div>

      <el-alert
        v-if="mySub && mySub.status === 'GRADED'"
        type="success" :closable="false" show-icon class="mb-12"
        :title="`已批阅：${mySub.score} / ${data.totalScore} 分`"
        :description="mySub.comment || '系统/教师已完成批阅'"
      />
      <el-alert
        v-else-if="mySub && mySub.status === 'RETURNED'"
        type="warning" :closable="false" show-icon class="mb-12"
        title="作业被退回" :description="mySub.comment || '请根据要求修改后重新提交'"
      />

      <!-- 1) 编程题模式：CodeMirror + 运行调试 + 判题结果 -->
      <template v-if="data.type === 'CODING'">
        <div class="flex-between mb-12" style="flex-wrap: wrap; gap: 10px">
          <div class="flex gap-8" style="align-items: center; flex-wrap: wrap">
            <el-select v-model="form.codeLanguage" style="width: 140px">
              <el-option label="Java 21" value="java" />
              <el-option label="Python 3" value="python" />
            </el-select>
            <el-button size="default" plain @click="resetStarter">恢复模板</el-button>
            <el-button size="default" type="success" plain :loading="running" @click="runCode(true)">
              运行样例
            </el-button>
            <el-button size="default" plain :loading="running" @click="runCode(false)">
              调试运行
            </el-button>
          </div>
          <div class="flex gap-8" style="align-items: center">
            <el-button type="primary" :loading="submitting" :disabled="!canSubmit || isGraded" @click="submitCoding">
              {{ mySub ? '重新提交' : '提交代码' }}
            </el-button>
          </div>
        </div>

        <CodeEditor v-model="form.content" :language="form.codeLanguage" :readonly="!canSubmit || isGraded" height="360px" />

        <!-- 调试输入与控制台输出 -->
        <div class="debug-panel mt-12">
          <div class="grid grid-2" style="gap: 12px">
            <div>
              <div class="debug-title">自定义测试输入 (stdin)</div>
              <el-input
                v-model="customStdin"
                type="textarea"
                :rows="4"
                placeholder="输入调试数据，点击「自定义输入调试」即可查看程序输出"
                input-style="font-family: Consolas, monospace; font-size: 12.5px"
              />
            </div>
            <div>
              <div class="debug-title">
                <span>运行 / 判题控制台</span>
                <el-tag v-if="runOutput" size="small" :type="judgeTagType(runOutput.status)" effect="light">
                  {{ judgeStatusLabel(runOutput.status) }}
                  <span v-if="runOutput.durationMs != null"> · {{ runOutput.durationMs }}ms</span>
                </el-tag>
              </div>
              <div class="console-box">
                <template v-if="!runOutput">
                  <span class="muted">点击上方「运行公开样例」或「自定义输入调试」查看执行结果…</span>
                </template>
                <template v-else-if="runOutput.mode === 'CUSTOM'">
                  <div v-if="runOutput.stdout"><b>标准输出：</b><pre>{{ runOutput.stdout }}</pre></div>
                  <div v-if="runOutput.stderr" class="err-text"><b>错误信息：</b><pre>{{ runOutput.stderr }}</pre></div>
                  <div v-if="!runOutput.stdout && !runOutput.stderr" class="muted">（程序无输出）</div>
                </template>
                <template v-else>
                  <div class="mb-8">
                    <b>通过 {{ runOutput.passedCases }} / {{ runOutput.totalCases }} 组样例</b>
                  </div>
                  <div v-for="d in runOutput.details" :key="d.index" class="case-row" :class="d.passed ? 'pass' : 'fail'">
                    <span>样例 #{{ d.index }}：{{ d.passed ? '通过' : d.status }}（{{ d.durationMs }}ms）</span>
                    <div v-if="!d.passed" class="case-diff">
                      <div v-if="d.error" class="err-text">{{ d.error }}</div>
                      <template v-else>
                        <div>期望：<code>{{ d.expectedOutput }}</code></div>
                        <div>实际：<code>{{ d.actualOutput || '(空)' }}</code></div>
                      </template>
                    </div>
                  </div>
                </template>
              </div>
            </div>
          </div>
        </div>

        <!-- 已提交的自动判题结果 -->
        <div v-if="mySub && mySub.judgeStatus" class="judge-summary mt-12">
          <div class="flex-between">
            <div class="flex gap-8" style="align-items: center">
              <b>最近一次提交自动判题结果：</b>
              <el-tag :type="judgeTagType(mySub.judgeStatus)" effect="dark">{{ judgeStatusLabel(mySub.judgeStatus) }}</el-tag>
              <span>测试点通过：<b>{{ mySub.passedCases ?? 0 }} / {{ mySub.totalCases ?? 0 }}</b></span>
              <span>自动参考分：<b>{{ mySub.autoScore ?? 0 }}</b> 分</span>
            </div>
            <span class="muted" style="font-size: 12px">最终成绩以教师复核为准</span>
          </div>
        </div>
      </template>

      <!-- 2) 课后习题模式：学习通风格客观题作答 + 自动批改解析 -->
      <template v-else-if="data.type === 'EXERCISE' && data.questions?.length">
        <div v-for="(q, idx) in data.questions" :key="q.id" class="q-card">
          <div class="flex-between mb-8">
            <div class="flex gap-8" style="align-items: center">
              <span class="q-no">{{ idx + 1 }}</span>
              <el-tag size="small" effect="plain">{{ q.typeLabel }}</el-tag>
              <span class="muted" style="font-size: 12px">{{ q.score }} 分</span>
            </div>
            <el-tag
              v-if="questionResultMap[q.id]"
              size="small"
              :type="questionResultMap[q.id].correct ? 'success' : 'danger'"
              effect="light"
            >
              {{ questionResultMap[q.id].correct ? `✓ 正确 (+${questionResultMap[q.id].score}分)` : '✗ 错误 (0分)' }}
            </el-tag>
          </div>
          <div class="q-stem">{{ q.stem }}</div>

          <el-radio-group
            v-if="q.type === 'SINGLE'"
            v-model="objectiveAnswers[q.id]"
            :disabled="!canSubmit || isGraded"
            class="q-options"
          >
            <el-radio v-for="(opt, oi) in q.options" :key="oi" :value="choiceKey(opt, oi)" class="q-opt-item">
              {{ opt }}
            </el-radio>
          </el-radio-group>

          <el-checkbox-group
            v-else-if="q.type === 'MULTIPLE'"
            v-model="multiAnswers[q.id]"
            :disabled="!canSubmit || isGraded"
            class="q-options"
          >
            <el-checkbox v-for="(opt, oi) in q.options" :key="oi" :value="choiceKey(opt, oi)" class="q-opt-item">
              {{ opt }}
            </el-checkbox>
          </el-checkbox-group>

          <el-radio-group
            v-else-if="q.type === 'JUDGE'"
            v-model="objectiveAnswers[q.id]"
            :disabled="!canSubmit || isGraded"
            class="q-options"
          >
            <el-radio value="TRUE" class="q-opt-item">正确</el-radio>
            <el-radio value="FALSE" class="q-opt-item">错误</el-radio>
          </el-radio-group>

          <el-input
            v-else
            v-model="objectiveAnswers[q.id]"
            :disabled="!canSubmit || isGraded"
            placeholder="请填写答案"
            style="max-width: 420px"
          />

          <div v-if="q.correctAnswer" class="q-explain">
            <div><b>标准答案：</b>{{ formatCorrectAnswer(q) }}</div>
            <div v-if="q.explanation" style="margin-top: 4px"><b>解析：</b>{{ q.explanation }}</div>
          </div>
        </div>

        <div class="flex gap-12 mt-16" style="align-items: center">
          <el-button type="primary" size="large" :loading="submitting" :disabled="!canSubmit || isGraded" @click="submitObjective">
            提交答卷
          </el-button>
          <span v-if="isGraded" class="muted" style="font-size: 12.5px">系统已自动批改完成；如需重做请联系教师退回</span>
          <span v-else-if="!canSubmit" class="muted" style="font-size: 12.5px">作业已截止，无法提交</span>
        </div>
      </template>

      <!-- 3) 实验报告 & 课程项目：保留原文本区 + 升级真实附件上传 -->
      <template v-else>
        <div class="flex gap-12 mb-12" style="flex-wrap: wrap; align-items: center">
          <el-select v-model="form.codeLanguage" style="width: 150px">
            <el-option label="Markdown 文档" value="markdown" />
            <el-option label="纯文本" value="text" />
          </el-select>
          <el-upload
            :show-file-list="false"
            :http-request="handleUpload"
            :disabled="!canSubmit || isGraded"
          >
            <el-button plain :loading="uploading" :disabled="!canSubmit || isGraded">上传附件</el-button>
          </el-upload>
          <div v-if="form.fileName" class="file-chip">
            <span>{{ form.fileName }}</span>
            <a v-if="form.filePath" :href="fileApi.downloadUrl(form.filePath, form.fileName)" target="_blank">下载</a>
          </div>
          <el-button type="primary" :loading="submitting" :disabled="!canSubmit || isGraded" @click="submitText">提交作业</el-button>
          <span v-if="!canSubmit" class="muted" style="font-size: 12px">作业已截止，无法提交</span>
        </div>
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="14"
          :disabled="isGraded"
          placeholder="在此撰写实验报告或项目说明（支持 Markdown 格式），并可上传附件……"
          input-style="font-family: Consolas, monospace; font-size: 13px; line-height: 1.7"
        />
      </template>
    </div>

    <!-- ==================== 教师视角：题库预览 + 提交列表 ==================== -->
    <template v-else>
      <div class="card mt-16" v-if="data.type === 'EXERCISE' && data.questions?.length">
        <div class="card-title">
          <span>客观题清单（共 {{ data.questions.length }} 题）</span>
          <span class="muted" style="font-size: 12px">可在「作业管理 → 编辑」中修改正确答案并一键重判</span>
        </div>
        <div v-for="(q, idx) in data.questions" :key="q.id" class="q-card">
          <div class="flex-between mb-6">
            <div><b>{{ idx + 1 }}. [{{ q.typeLabel }}]</b> {{ q.stem }}</div>
            <span class="muted" style="font-size: 12px">{{ q.score }} 分</span>
          </div>
          <div v-if="q.options?.length" class="muted" style="font-size: 12.5px; margin-bottom: 6px">{{ q.options.join(' ｜ ') }}</div>
          <div class="q-explain"><b>标准答案：</b>{{ formatCorrectAnswer(q) }} <span v-if="q.explanation"> · {{ q.explanation }}</span></div>
        </div>
      </div>

      <div class="card mt-16">
        <div class="card-title"><span>提交情况</span><span class="muted" style="font-size: 12px">共 {{ submissions.length }} 份</span></div>
        <el-table :data="submissions" size="large">
          <el-table-column prop="studentName" label="学生" width="120" />
          <el-table-column prop="studentNo" label="学号" width="135" />
          <el-table-column prop="clazzName" label="班级" min-width="170" />
          <el-table-column prop="submitTime" label="提交时间" width="165" />
          <el-table-column v-if="data.type === 'CODING' || data.type === 'EXERCISE'" label="自动判题" width="140">
            <template #default="{ row }">
              <el-tag v-if="row.judgeStatus" size="small" :type="judgeTagType(row.judgeStatus)" effect="light">
                {{ row.passedCases ?? 0 }}/{{ row.totalCases ?? 0 }} · {{ row.autoScore ?? '-' }}分
              </el-tag>
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 'GRADED' ? 'success' : row.status === 'RETURNED' ? 'warning' : 'info'">
                {{ row.statusLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="相似度" width="95">
            <template #default="{ row }">
              <span :class="{ danger: row.similarity > 40 }">{{ row.similarity ?? 0 }}%</span>
            </template>
          </el-table-column>
          <el-table-column prop="score" label="得分" width="85">
            <template #default="{ row }">{{ row.score ?? '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-button
                size="small"
                text
                type="primary"
                @click="router.push({ path: '/grading', query: { assignmentId: data.id, teachingClassId: data.teachingClassId, submissionId: row.id } })"
              >
                批阅
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>

    <!-- 作业讨论区 -->
    <div class="card mt-16">
      <div class="card-title"><span>作业讨论区</span><span class="muted" style="font-size: 12px">{{ discussions.length }} 条发言</span></div>
      <div v-for="d in discussions" :key="d.id" class="talk" :class="{ reply: d.parentId }">
        <div class="talk-avatar" :class="d.role">{{ d.avatar }}</div>
        <div class="talk-body">
          <div class="talk-head">
            <b>{{ d.userName }}</b>
            <span class="talk-role">{{ d.roleLabel }}</span>
            <span class="muted" style="font-size: 12px">{{ d.createdAt }}</span>
            <el-button v-if="d.mine" text size="small" type="danger" @click="removeTalk(d.id)">删除</el-button>
          </div>
          <div class="talk-text">{{ d.content }}</div>
        </div>
      </div>
      <el-empty v-if="!discussions.length" description="还没有讨论，来说点什么吧" :image-size="70" />
      <div class="flex gap-12 mt-16">
        <el-input v-model="talkContent" placeholder="提出疑问或参与讨论……" @keyup.enter="postTalk" />
        <el-button type="primary" @click="postTalk">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import CodeEditor from '../components/CodeEditor.vue'
import { assignmentApi, discussionApi, fileApi, submissionApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const running = ref(false)
const uploading = ref(false)
const regrading = ref(false)
const data = reactive({})
const submissions = ref([])
const discussions = ref([])
const talkContent = ref('')
const customStdin = ref('')
const runOutput = ref(null)

const form = reactive({ content: '', codeLanguage: 'java', fileName: '', filePath: '' })
const objectiveAnswers = reactive({})
const multiAnswers = reactive({})

const mySub = computed(() => data.mySubmission || null)
const canSubmit = computed(() => data.status === 'PUBLISHED' && (!data.expired || data.allowLate))
const isGraded = computed(() => mySub.value?.status === 'GRADED')

const questionResultMap = computed(() => {
  const map = {}
  for (const item of mySub.value?.judgeDetail || []) {
    if (item.questionId) map[item.questionId] = item
  }
  return map
})

function choiceKey(opt, idx) {
  const m = String(opt || '').trim().match(/^([A-Za-z])[.、\s]/)
  return m ? m[1].toUpperCase() : String.fromCharCode(65 + idx)
}

function formatCorrectAnswer(q) {
  if (q.type === 'JUDGE') return q.correctAnswer === 'TRUE' ? '正确' : '错误'
  return q.correctAnswer
}

function judgeTagType(status) {
  if (status === 'ACCEPTED' || status === 'OK' || status === 'AUTO_GRADED') return 'success'
  if (status === 'PARTIAL') return 'warning'
  return 'danger'
}

function judgeStatusLabel(status) {
  return {
    ACCEPTED: '全部通过 (AC)',
    PARTIAL: '部分通过',
    WRONG_ANSWER: '答案错误 (WA)',
    COMPILE_ERROR: '编译错误 (CE)',
    RUNTIME_ERROR: '运行错误 (RE)',
    TIME_LIMIT: '运行超时 (TLE)',
    OK: '运行成功',
    AUTO_GRADED: '自动批改完成'
  }[status] || status
}

function resetStarter() {
  form.content = data.starterCode || ''
  ElMessage.info('已恢复初始代码模板')
}

async function load() {
  loading.value = true
  try {
    Object.assign(data, await assignmentApi.detail(route.params.id))
    if (data.testCases?.length && !customStdin.value) {
      customStdin.value = data.testCases[0].inputData || ''
    }
    if (mySub.value) {
      form.content = mySub.value.content || ''
      form.codeLanguage = mySub.value.codeLanguage || data.defaultLanguage || 'java'
      form.fileName = mySub.value.fileName || ''
      form.filePath = mySub.value.filePath || ''
      if (data.type === 'EXERCISE' && form.content.trim().startsWith('{')) {
        try {
          const parsed = JSON.parse(form.content)
          for (const q of data.questions || []) {
            const val = parsed[String(q.id)] || ''
            if (q.type === 'MULTIPLE') {
              multiAnswers[q.id] = val ? String(val).split(',').map((s) => s.trim()).filter(Boolean) : []
            } else {
              objectiveAnswers[q.id] = String(val)
            }
          }
        } catch {}
      }
    } else {
      form.codeLanguage = data.type === 'CODING' ? (data.defaultLanguage || 'java') : 'markdown'
      form.content = data.type === 'CODING' ? (data.starterCode || '') : ''
      form.fileName = ''
      form.filePath = ''
      for (const q of data.questions || []) {
        if (q.type === 'MULTIPLE') multiAnswers[q.id] = []
        else objectiveAnswers[q.id] = ''
      }
    }
    discussions.value = await discussionApi.list(route.params.id)
    if (!store.isStudent) {
      const res = await submissionApi.byAssignment(route.params.id)
      submissions.value = res.items
    }
  } finally {
    loading.value = false
  }
}

async function runCode(useSamples) {
  if (!form.content.trim()) {
    ElMessage.warning('请先编写代码')
    return
  }
  running.value = true
  try {
    runOutput.value = await assignmentApi.runCode(route.params.id, {
      code: form.content,
      language: form.codeLanguage,
      stdin: customStdin.value,
      useSamples
    })
  } finally {
    running.value = false
  }
}

async function submitCoding() {
  if (!form.content.trim()) {
    ElMessage.warning('代码不能为空')
    return
  }
  submitting.value = true
  try {
    const res = await submissionApi.submit({
      assignmentId: Number(route.params.id),
      content: form.content,
      codeLanguage: form.codeLanguage,
      fileName: form.codeLanguage === 'python' ? 'main.py' : 'Main.java'
    })
    ElMessage.success(res.totalCases
      ? `提交成功！自动判题通过 ${res.passedCases}/${res.totalCases} 个测试点（建议分 ${res.autoScore}）`
      : '提交成功')
    await load()
  } finally {
    submitting.value = false
  }
}

async function submitObjective() {
  const payload = {}
  for (const q of data.questions || []) {
    if (q.type === 'MULTIPLE') {
      payload[String(q.id)] = (multiAnswers[q.id] || []).slice().sort().join(',')
    } else {
      payload[String(q.id)] = (objectiveAnswers[q.id] || '').trim()
    }
  }
  submitting.value = true
  try {
    const res = await submissionApi.submit({
      assignmentId: Number(route.params.id),
      content: JSON.stringify(payload),
      codeLanguage: 'json'
    })
    ElMessage.success(`自动批改完成：答对 ${res.passedCases}/${res.totalCases} 题，得分 ${res.score} 分`)
    await load()
  } finally {
    submitting.value = false
  }
}

async function handleUpload({ file }) {
  uploading.value = true
  try {
    const res = await fileApi.upload(file)
    form.fileName = res.fileName
    form.filePath = res.filePath
    ElMessage.success(`附件「${res.fileName}」上传成功`)
  } finally {
    uploading.value = false
  }
}

async function submitText() {
  if (!form.content.trim() && !form.filePath) {
    ElMessage.warning('请填写内容或上传附件后再提交')
    return
  }
  submitting.value = true
  try {
    await submissionApi.submit({
      assignmentId: Number(route.params.id),
      content: form.content,
      codeLanguage: form.codeLanguage,
      fileName: form.fileName,
      filePath: form.filePath
    })
    ElMessage.success('作业提交成功')
    await load()
  } finally {
    submitting.value = false
  }
}

async function doRegrade() {
  regrading.value = true
  try {
    const res = await assignmentApi.regrade(route.params.id)
    ElMessage.success(`已完成重判，共更新 ${res.updatedCount} 份提交`)
    await load()
  } finally {
    regrading.value = false
  }
}

async function postTalk() {
  if (!talkContent.value.trim()) return
  await discussionApi.post({ assignmentId: Number(route.params.id), content: talkContent.value })
  talkContent.value = ''
  discussions.value = await discussionApi.list(route.params.id)
}

async function removeTalk(id) {
  await ElMessageBox.confirm('确认删除这条发言？', '删除确认', { type: 'warning' })
  await discussionApi.remove(id)
  discussions.value = await discussionApi.list(route.params.id)
}

onMounted(load)
</script>

<style scoped>
.grid-assign { grid-template-columns: 1.55fr 1fr; }
@media (max-width: 960px) { .grid-assign { grid-template-columns: 1fr; } }
.desc { margin: 0; line-height: 1.8; color: var(--text-2); }
.block-title { font-size: 13px; font-weight: 600; margin: 16px 0 8px; }
.requirement { margin: 0; padding: 12px 14px; background: #f7f9fc; border-radius: 10px; font-family: inherit; white-space: pre-wrap; line-height: 1.8; color: var(--text-2); font-size: 13px; }
.kv { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed var(--border); font-size: 13.5px; }
.kv span { color: var(--text-3); }
.warn { color: #e03131; }
.danger { color: #e03131; font-weight: 600; }
.sample-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 10px; }
.sample-box { border: 1px solid #e6ebf5; border-radius: 10px; padding: 10px 12px; background: #fafcff; }
.sample-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; font-size: 12.5px; }
.sample-io pre { margin: 3px 0 6px; padding: 6px 8px; background: #fff; border: 1px solid #edf1f8; border-radius: 6px; font-family: Consolas, monospace; font-size: 12px; white-space: pre-wrap; }
.sample-io span { font-size: 12px; color: var(--text-3); }
.debug-panel { background: #f8faff; border: 1px solid #e5ebf7; border-radius: 12px; padding: 12px 14px; }
.debug-title { font-size: 12.5px; font-weight: 600; color: var(--text-2); margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; }
.console-box { min-height: 98px; max-height: 220px; overflow: auto; background: #1e222a; color: #e6edf3; border-radius: 8px; padding: 10px 12px; font-family: Consolas, monospace; font-size: 12.5px; line-height: 1.6; }
.console-box pre { margin: 4px 0 0; white-space: pre-wrap; }
.err-text { color: #ff8787; }
.case-row { padding: 6px 8px; border-radius: 6px; margin-bottom: 6px; }
.case-row.pass { background: rgba(18, 184, 134, 0.16); color: #63e6be; }
.case-row.fail { background: rgba(240, 62, 62, 0.16); color: #ffa8a8; }
.case-diff { margin-top: 4px; font-size: 12px; color: #e6edf3; }
.judge-summary { padding: 12px 14px; background: #f4f8ff; border: 1px solid #d9e6ff; border-radius: 10px; font-size: 13.5px; }
.q-card { border: 1px solid #e8edf6; border-radius: 12px; padding: 14px 16px; margin-bottom: 12px; background: #fff; }
.q-no { width: 24px; height: 24px; border-radius: 6px; background: #edf2ff; color: #4f7cf5; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; font-size: 12.5px; }
.q-stem { font-size: 14px; font-weight: 500; line-height: 1.7; margin-bottom: 10px; color: var(--text-1); }
.q-options { display: flex; flex-direction: column; align-items: flex-start; gap: 6px; }
.q-opt-item { margin-right: 0 !important; height: auto; padding: 4px 0; white-space: normal; }
.q-explain { margin-top: 10px; padding: 8px 12px; background: #f7f9fc; border-radius: 8px; font-size: 12.5px; color: var(--text-2); line-height: 1.6; }
.file-chip { display: inline-flex; gap: 8px; align-items: center; padding: 4px 10px; background: #f1f5fe; border-radius: 8px; font-size: 12.5px; color: #3b5bdb; }
.talk { display: flex; gap: 12px; padding: 12px 0; border-bottom: 1px solid #f2f4fa; }
.talk.reply { margin-left: 36px; }
.talk-avatar { width: 34px; height: 34px; border-radius: 10px; display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 13px; color: #fff; background: #4f7cf5; flex: 0 0 34px; }
.talk-avatar.TEACHER { background: #12b886; }
.talk-avatar.ADMIN { background: #7048e8; }
.talk-body { flex: 1; }
.talk-head { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.talk-role { font-size: 11px; padding: 1px 7px; border-radius: 99px; background: #eef2ff; color: #4f7cf5; }
.talk-text { font-size: 13.5px; line-height: 1.7; color: var(--text-2); }
.mb-12 { margin-bottom: 12px; }
.mb-8 { margin-bottom: 8px; }
.mb-6 { margin-bottom: 6px; }
.mt-12 { margin-top: 12px; }
.mt-8 { margin-top: 8px; }
</style>
