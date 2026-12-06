<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的提交</h2>
        <div class="page-sub">共 {{ list.length }} 条提交记录，可查看每次提交的内容与教师评语</div>
      </div>
      <el-radio-group v-model="filter" size="default">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="GRADED">已批阅</el-radio-button>
        <el-radio-button value="SUBMITTED">待批阅</el-radio-button>
        <el-radio-button value="RETURNED">已退回</el-radio-button>
      </el-radio-group>
    </div>

    <div class="card" style="padding: 6px 4px">
      <el-table :data="filtered" v-loading="loading" size="large">
        <el-table-column label="作业" min-width="280">
          <template #default="{ row }">
            <div class="t1" @click="open(row)">{{ row.assignmentTitle }}</div>
            <div class="t2">{{ row.courseName }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="170" />
        <el-table-column label="次数" width="80">
          <template #default="{ row }">第 {{ row.submitCount }} 次</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="tagType(row.status)">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="迟交" width="90">
          <template #default="{ row }"><span :class="{ danger: row.late }">{{ row.late ? '是' : '否' }}</span></template>
        </el-table-column>
        <el-table-column label="得分" width="130">
          <template #default="{ row }">
            <b v-if="row.score != null" :class="scoreClass(row.score, row.totalScore)">{{ row.score }}</b>
            <span v-else class="muted">待批阅</span>
            <span class="muted" style="font-size: 12px"> / {{ row.totalScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="open(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="detail?.assignmentTitle" width="760px" top="6vh">
      <div v-if="detail">
        <div class="flex gap-12" style="flex-wrap: wrap; margin-bottom: 12px">
          <el-tag size="small" :type="tagType(detail.status)" effect="light">{{ detail.statusLabel }}</el-tag>
          <span class="muted" style="font-size: 12.5px">提交于 {{ detail.submitTime }} · 第 {{ detail.submitCount }} 次</span>
          <span v-if="detail.score != null" class="tag-soft">得分 {{ detail.score }} / {{ detail.totalScore }}</span>
        </div>
        <el-alert
          v-if="detail.comment"
          :type="detail.status === 'RETURNED' ? 'warning' : 'success'"
          :title="detail.status === 'RETURNED' ? '退回意见' : '教师评语'"
          :description="detail.comment"
          :closable="false"
          show-icon
          class="mb-12"
        />
        <pre class="code-block">{{ detail.content }}</pre>
        <div class="muted" style="font-size: 12px; margin-top: 10px">
          文件：{{ detail.fileName || '未命名' }} · 语言：{{ detail.codeLanguage }}
          <span v-if="detail.similarity != null"> · 相似度 {{ detail.similarity }}%</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="dialog = false">关闭</el-button>
        <el-button type="primary" @click="goAssignment">查看作业</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { submissionApi } from '../api'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const filter = ref('ALL')
const dialog = ref(false)
const detail = ref(null)

const filtered = computed(() => (filter.value === 'ALL' ? list.value : list.value.filter((i) => i.status === filter.value)))

function tagType(status) {
  return { GRADED: 'success', SUBMITTED: 'info', RETURNED: 'warning' }[status] || 'info'
}

function scoreClass(score, total) {
  const p = (score / total) * 100
  return p >= 90 ? 'high' : p >= 75 ? 'mid' : 'low'
}

async function open(row) {
  detail.value = await submissionApi.detail(row.id)
  dialog.value = true
}

function goAssignment() {
  dialog.value = false
  router.push(`/assignments/${detail.value.assignmentId}`)
}

onMounted(async () => {
  loading.value = true
  try {
    list.value = await submissionApi.mine()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.t1 { font-size: 13.8px; font-weight: 600; cursor: pointer; }
.t1:hover { color: var(--primary); }
.t2 { font-size: 12px; color: var(--text-3); margin-top: 3px; }
.danger { color: #f03e3e; }
.high { color: #0ca678; }
.mid { color: #4f7cf5; }
.low { color: #f03e3e; }
</style>
