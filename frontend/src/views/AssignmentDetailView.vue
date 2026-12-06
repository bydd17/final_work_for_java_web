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
      <div class="flex gap-8">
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
      </div>

      <div class="card">
        <div class="card-title"><span>作业概览</span></div>
        <div class="kv"><span>截止时间</span><b :class="{ warn: data.expired }">{{ data.deadline }}</b></div>
        <div class="kv"><span>满分</span><b>{{ data.totalScore }} 分</b></div>
        <div class="kv"><span>迟交政策</span><b>{{ data.allowLate ? '允许迟交' : '不允许迟交' }}</b></div>
        <div class="kv"><span>应交 / 已交</span><b>{{ data.studentCount }} / {{ data.submittedCount }}</b></div>
        <div class="kv"><span>已批阅</span><b>{{ data.gradedCount }} 份</b></div>
        <div class="kv"><span>平均分</span><b>{{ data.averageScore }}</b></div>
        <el-progress class="mt-16" :percentage="Math.round(data.submitRate || 0)" :stroke-width="10" color="#4f7cf5" />
        <el-button v-if="store.isStudent" type="primary" class="mt-16" style="width: 100%" :disabled="!canSubmit" @click="focusEditor">
          {{ mySub ? '更新提交' : '立即提交' }}
        </el-button>
        <el-button v-if="!store.isStudent" class="mt-16" style="width: 100%" @click="router.push('/grading')">前往批阅中心</el-button>
      </div>
    </div>

    <div class="card mt-16" v-if="store.isStudent">
      <div class="card-title">
        <span>我的提交</span>
        <span v-if="mySub" class="muted" style="font-size: 12px">
          {{ mySub.submitTime }} · 第 {{ mySub.submitCount }} 次提交
        </span>
      </div>
      <el-alert
        v-if="mySub && mySub.status === 'GRADED'"
        type="success" :closable="false" show-icon class="mb-12"
        :title="`已批阅：${mySub.score} 分`" :description="mySub.comment || '教师未填写评语'"
      />
      <el-alert
        v-else-if="mySub && mySub.status === 'RETURNED'"
        type="warning" :closable="false" show-icon class="mb-12"
        title="作业被退回" :description="mySub.comment || '请根据要求修改后重新提交'"
      />
      <div class="flex gap-12 mb-12" style="flex-wrap: wrap">
        <el-select v-model="form.codeLanguage" style="width: 160px">
          <el-option label="Java" value="java" />
          <el-option label="Python" value="python" />
          <el-option label="Markdown 文档" value="markdown" />
        </el-select>
        <el-input v-model="form.fileName" placeholder="文件名（选填）" style="width: 230px" />
        <el-button type="primary" :loading="submitting" :disabled="!canSubmit" @click="submit">提交作业</el-button>
        <span v-if="!canSubmit" class="muted" style="font-size: 12px">作业已截止，无法提交</span>
      </div>
      <el-input
        ref="editor"
        v-model="form.content"
        type="textarea"
        :rows="14"
        placeholder="在此粘贴代码或撰写实验报告内容……"
        input-style="font-family: Consolas, monospace; font-size: 13px; line-height: 1.7"
      />
    </div>

    <div class="card mt-16" v-else>
      <div class="card-title"><span>提交情况</span><span class="muted" style="font-size: 12px">共 {{ submissions.length }} 份</span></div>
      <el-table :data="submissions" size="large">
        <el-table-column prop="studentName" label="学生" width="130" />
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="clazzName" label="班级" min-width="180" />
        <el-table-column prop="submitTime" label="提交时间" width="170" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'GRADED' ? 'success' : row.status === 'RETURNED' ? 'warning' : 'info'">
              {{ row.statusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="相似度" width="100">
          <template #default="{ row }">
            <span :class="{ danger: row.similarity > 40 }">{{ row.similarity ?? 0 }}%</span>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="得分" width="90">
          <template #default="{ row }">{{ row.score ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="router.push('/grading')">批阅</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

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
import { assignmentApi, discussionApi, submissionApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const data = reactive({})
const submissions = ref([])
const discussions = ref([])
const talkContent = ref('')
const editor = ref()
const form = reactive({ content: '', codeLanguage: 'java', fileName: '' })

const mySub = computed(() => data.mySubmission || null)
const canSubmit = computed(() => data.status === 'PUBLISHED' && (!data.expired || data.allowLate))

function focusEditor() {
  editor.value?.focus?.()
  ElMessage.info('请在下方编辑区填写内容后提交')
}

async function load() {
  loading.value = true
  try {
    Object.assign(data, await assignmentApi.detail(route.params.id))
    if (mySub.value) {
      form.content = mySub.value.content
      form.codeLanguage = mySub.value.codeLanguage || 'java'
      form.fileName = mySub.value.fileName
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

async function submit() {
  if (!form.content.trim()) {
    ElMessage.warning('提交内容不能为空')
    return
  }
  submitting.value = true
  try {
    const res = await submissionApi.submit({ assignmentId: Number(route.params.id), ...form })
    ElMessage.success(res.late ? '提交成功（迟交已记录）' : '提交成功')
    await load()
  } finally {
    submitting.value = false
  }
}

async function postTalk() {
  if (!talkContent.value.trim()) return
  await discussionApi.post({ assignmentId: Number(route.params.id), content: talkContent.value })
  talkContent.value = ''
  discussions.value = await discussionApi.list(route.params.id)
}

async function removeTalk(id) {
  await ElMessageBox.confirm('确认删除该发言？', '提示', { type: 'warning' })
  await discussionApi.remove(id)
  discussions.value = await discussionApi.list(route.params.id)
}

onMounted(load)
</script>

<style scoped>
.desc { line-height: 1.9; color: var(--text-2); margin: 0 0 16px; }
.block-title { font-size: 13px; font-weight: 600; margin-bottom: 8px; }
.requirement {
  background: #f8fafc; border: 1px solid var(--line); border-radius: 10px; padding: 14px;
  font-family: inherit; font-size: 13px; line-height: 1.85; color: var(--text-2);
  white-space: pre-wrap; margin: 0;
}
.kv { display: flex; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.kv span { color: var(--text-3); }
.warn { color: #f03e3e; }
.danger { color: #f03e3e; font-weight: 600; }
.talk { display: flex; gap: 11px; padding: 12px 0; border-bottom: 1px dashed var(--line); }
.talk.reply { margin-left: 34px; }
.talk-avatar {
  width: 34px; height: 34px; flex: 0 0 34px; border-radius: 50%; display: grid; place-items: center;
  background: #eef2ff; color: #4f7cf5; font-weight: 650;
}
.talk-avatar.TEACHER { background: #e6fcf5; color: #0ca678; }
.talk-avatar.ADMIN { background: #fff4e6; color: #e8590c; }
.talk-body { flex: 1; min-width: 0; }
.talk-head { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.talk-role { font-size: 11px; color: var(--text-3); background: #f1f4fa; padding: 1px 7px; border-radius: 6px; }
.talk-text { font-size: 13px; color: var(--text-2); line-height: 1.8; margin-top: 5px; word-break: break-word; }
</style>
