<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ store.displayName }}，{{ store.role === 'STUDENT' ? '今天也要按时提交作业哦' : '欢迎回到教学管理平台' }}</h2>
        <div class="page-sub">{{ subtitle }}</div>
      </div>
      <div class="flex gap-8">
        <el-button v-if="store.role !== 'STUDENT'" type="primary" :icon="Plus" @click="router.push('/assignments')">发布作业</el-button>
        <el-button v-else type="primary" :icon="Document" @click="router.push('/assignments')">查看待办作业</el-button>
      </div>
    </div>

    <div class="grid grid-4">
      <div class="stat" v-for="card in cards" :key="card.label">
        <div class="stat-icon" :style="{ background: card.bg, color: card.color }">
          <el-icon><component :is="card.icon" /></el-icon>
        </div>
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value">{{ card.value }}</div>
        <div class="stat-foot">{{ card.foot }}</div>
      </div>
    </div>

    <div class="grid grid-2 grid-dash mt-16">
      <div class="card">
        <div class="card-title">
          <span>近 7 天提交趋势</span>
          <span class="tag-soft">实时统计</span>
        </div>
        <ChartBox :option="trendOption" :height="270" />
      </div>
      <div class="card">
        <div class="card-title">
          <span>成绩分布</span>
          <span class="muted" style="font-size: 12px">按百分制折算</span>
        </div>
        <ChartBox :option="bucketOption" :height="270" />
      </div>
    </div>

    <div class="grid grid-2 mt-16" v-if="store.role === 'STUDENT'">
      <div class="card">
        <div class="card-title"><span>即将截止</span><router-link class="muted" to="/assignments">全部作业 →</router-link></div>
        <el-empty v-if="!data.upcoming?.length" description="暂无待完成作业" :image-size="80" />
        <div v-for="item in data.upcoming" :key="item.id" class="list-row" @click="router.push(`/assignments/${item.id}`)">
          <div class="flex gap-12">
            <el-icon class="dot" :class="{ done: item.submitted }">
              <component :is="item.submitted ? 'CircleCheckFilled' : 'Clock'" />
            </el-icon>
            <div>
              <div class="row-title">{{ item.title }}</div>
              <div class="row-sub">{{ item.courseName }} · {{ item.typeLabel }}</div>
            </div>
          </div>
          <div class="row-right">
            <span :class="item.submitted ? 'muted' : 'warn-text'">{{ item.submitted ? '已提交' : '待提交' }}</span>
            <div class="row-sub">{{ item.deadline }}</div>
          </div>
        </div>
      </div>
      <div class="card">
        <div class="card-title"><span>最新成绩</span><router-link class="muted" to="/grades">成绩单 →</router-link></div>
        <el-empty v-if="!data.recentGrades?.length" description="暂无已批阅作业" :image-size="80" />
        <div v-for="g in data.recentGrades" :key="g.id" class="list-row">
          <div>
            <div class="row-title">{{ g.title }}</div>
            <div class="row-sub">{{ g.courseName }} · {{ g.gradedTime }}</div>
          </div>
          <div class="score-pill" :class="scoreClass(g.score, g.totalScore)">{{ g.score }}</div>
        </div>
      </div>
    </div>

    <template v-else>
      <div class="card mt-16" v-if="store.role === 'ADMIN'">
        <div class="card-title"><span>各专业规模</span><span class="muted" style="font-size: 12px">学生 / 班级 / 课程</span></div>
        <el-table :data="data.majorStats" size="large" style="width: 100%">
          <el-table-column prop="name" label="专业" min-width="200" />
          <el-table-column prop="studentCount" label="学生数" width="110" />
          <el-table-column prop="classCount" label="班级数" width="110" />
          <el-table-column prop="courseCount" label="课程数" width="110" />
          <el-table-column label="规模占比" min-width="200">
            <template #default="{ row }">
              <el-progress :percentage="percent(row.studentCount)" :stroke-width="9" color="#4f7cf5" />
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="grid grid-2 mt-16">
        <div class="card">
          <div class="card-title"><span>教学班提交率排行</span></div>
          <div v-for="(c, i) in data.classRates" :key="c.name" class="list-row">
            <div class="flex gap-12">
              <span class="rank" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
              <div>
                <div class="row-title">{{ c.courseName }}</div>
                <div class="row-sub">{{ c.name }} · {{ c.teacherName }} · {{ c.studentCount }} 人</div>
              </div>
            </div>
            <div class="row-right"><b>{{ c.submitRate }}%</b></div>
          </div>
        </div>
        <div class="card">
          <div class="card-title"><span>最新提交动态</span></div>
          <div v-for="(a, i) in data.recentActivities" :key="i" class="list-row">
            <div>
              <div class="row-title">{{ a.studentName }} · {{ a.assignmentTitle }}</div>
              <div class="row-sub">{{ a.clazzName }} · {{ a.courseName }}</div>
            </div>
            <div class="row-right">
              <el-tag size="small" :type="a.late ? 'danger' : 'success'" effect="light">{{ a.late ? '迟交' : a.statusLabel }}</el-tag>
              <div class="row-sub">{{ a.submitTime }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="card mt-16" v-if="store.role === 'TEACHER'">
        <div class="card-title"><span>我的教学班</span><router-link class="muted" to="/teaching-classes">查看全部 →</router-link></div>
        <div class="grid grid-3">
          <div v-for="c in data.classStats" :key="c.id" class="mini-card">
            <div class="flex-between">
              <b>{{ c.name }}</b>
              <span class="tag-soft">{{ c.studentCount }} 人</span>
            </div>
            <div class="mini-row"><span>教学班</span><span>{{ c.clazzName }}</span></div>
            <div class="mini-row"><span>作业数</span><span>{{ c.assignmentCount }}</span></div>
            <div class="mini-row"><span>提交率</span><span>{{ c.submitRate }}%</span></div>
            <div class="mini-row"><span>平均分</span><span>{{ c.averageScore }}</span></div>
            <el-button size="small" text type="primary" @click="router.push({ path: '/assignments', query: { teachingClassId: c.id } })">进入课程</el-button>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Document } from '@element-plus/icons-vue'
import ChartBox from '../components/ChartBox.vue'
import { statsApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const router = useRouter()
const loading = ref(false)
const data = reactive({})

const subtitle = computed(() => {
  if (store.role === 'ADMIN') return '全站教学数据总览，掌握专业、班级、课程与作业运行情况'
  if (store.role === 'TEACHER') return `当前共 ${data.classCount ?? 0} 个教学班、${data.studentCount ?? 0} 名学生`
  return `本学期已选 ${data.courseCount ?? 0} 门课程，${data.pendingSubmit ?? 0} 份作业待提交`
})

const cards = computed(() => {
  if (store.role === 'ADMIN') {
    return [
      { label: '在校学生', value: data.studentCount ?? '-', foot: `${data.teacherCount ?? 0} 名教师 · ${data.majorCount ?? 0} 个专业`, icon: 'User', bg: '#eef2ff', color: '#4f7cf5' },
      { label: '课程 / 教学班', value: data.courseCount ?? '-', foot: `${data.teachingClassCount ?? 0} 个教学班`, icon: 'Collection', bg: '#e6fcf5', color: '#12b886' },
      { label: '作业总数', value: data.assignmentCount ?? '-', foot: `${data.publishedCount ?? 0} 次已发布`, icon: 'Document', bg: '#fff4e6', color: '#f59f00' },
      { label: '提交批阅率', value: (data.gradedRate ?? 0) + '%', foot: `共 ${data.submissionCount ?? 0} 条提交记录`, icon: 'DataLine', bg: '#f3f0ff', color: '#7048e8' }
    ]
  }
  if (store.role === 'TEACHER') {
    return [
      { label: '教学班数量', value: data.classCount ?? '-', foot: `${data.studentCount ?? 0} 名学生`, icon: 'Reading', bg: '#eef2ff', color: '#4f7cf5' },
      { label: '布置作业', value: data.assignmentCount ?? '-', foot: `${data.draftCount ?? 0} 份草稿待发布`, icon: 'Document', bg: '#e6fcf5', color: '#12b886' },
      { label: '待批阅', value: data.pendingGrading ?? '-', foot: `累计 ${data.submissionCount ?? 0} 条提交`, icon: 'EditPen', bg: '#fff4e6', color: '#f59f00' },
      { label: '平均成绩', value: (data.averageScore ? data.averageScore.toFixed(1) : 0), foot: '按已批阅作业统计', icon: 'TrendCharts', bg: '#f3f0ff', color: '#7048e8' }
    ]
  }
  return [
    { label: '修读课程', value: data.courseCount ?? '-', foot: '本学期在修', icon: 'Reading', bg: '#eef2ff', color: '#4f7cf5' },
    { label: '已提交', value: data.submittedCount ?? '-', foot: `共 ${data.assignmentCount ?? 0} 次作业`, icon: 'Upload', bg: '#e6fcf5', color: '#12b886' },
    { label: '待提交', value: data.pendingSubmit ?? '-', foot: '请留意截止时间', icon: 'Clock', bg: '#fff4e6', color: '#f59f00' },
    { label: '平均得分', value: (data.averageScore ?? 0) + '%', foot: `已批阅 ${data.gradedCount ?? 0} 次`, icon: 'TrendCharts', bg: '#f3f0ff', color: '#7048e8' }
  ]
})

const trendOption = computed(() => ({
  grid: { left: 8, right: 16, top: 24, bottom: 8, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: (data.trend || []).map((t) => t.date),
    axisLine: { lineStyle: { color: '#e9edf5' } },
    axisLabel: { color: '#8a94a6' }
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1f4fa' } }, axisLabel: { color: '#8a94a6' } },
  series: [
    {
      type: 'line',
      smooth: true,
      data: (data.trend || []).map((t) => t.count),
      symbolSize: 7,
      itemStyle: { color: '#4f7cf5' },
      lineStyle: { width: 3, color: '#4f7cf5' },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(79,124,245,.35)' }, { offset: 1, color: 'rgba(79,124,245,0)' }]
        }
      }
    }
  ]
}))

const bucketOption = computed(() => ({
  grid: { left: 8, right: 16, top: 24, bottom: 8, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: (data.scoreBuckets || []).map((b) => b.label),
    axisLine: { lineStyle: { color: '#e9edf5' } },
    axisLabel: { color: '#8a94a6', interval: 0, fontSize: 10 }
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1f4fa' } }, axisLabel: { color: '#8a94a6' } },
  series: [
    {
      type: 'bar',
      barWidth: 22,
      data: (data.scoreBuckets || []).map((b) => b.count),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: '#6f9bff' }, { offset: 1, color: '#4f7cf5' }]
        }
      }
    }
  ]
}))

function percent(value) {
  const max = Math.max(...(data.majorStats || []).map((m) => m.studentCount), 1)
  return Math.round((value / max) * 100)
}

function scoreClass(score, total) {
  const p = (score / total) * 100
  return p >= 90 ? 'high' : p >= 75 ? 'mid' : 'low'
}

onMounted(async () => {
  loading.value = true
  try {
    Object.assign(data, await statsApi.overview())
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.list-row {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 11px 4px; border-bottom: 1px dashed var(--line); cursor: default;
}
.list-row:last-child { border-bottom: none; }
.row-title { font-size: 13.5px; font-weight: 550; }
.row-sub { font-size: 12px; color: var(--text-3); margin-top: 3px; }
.row-right { text-align: right; font-size: 13px; }
.dot { font-size: 18px; color: #f59f00; }
.dot.done { color: #12b886; }
.warn-text { color: #f59f00; }
.rank {
  width: 22px; height: 22px; border-radius: 7px; display: grid; place-items: center;
  font-size: 12px; background: #f1f4fa; color: var(--text-2); font-weight: 600;
}
.rank-1 { background: #fff4e6; color: #e8590c; }
.rank-2 { background: #eef2ff; color: #4f7cf5; }
.rank-3 { background: #e6fcf5; color: #12b886; }
.score-pill {
  min-width: 44px; text-align: center; border-radius: 9px; padding: 4px 9px; font-weight: 700; font-size: 14px;
}
.score-pill.high { background: #e6fcf5; color: #0ca678; }
.score-pill.mid { background: #eef2ff; color: #4f7cf5; }
.score-pill.low { background: #fff0f0; color: #f03e3e; }
.mini-card { border: 1px solid var(--line); border-radius: 12px; padding: 13px; background: #fbfcff; }
.mini-row { display: flex; justify-content: space-between; font-size: 12.5px; color: var(--text-3); margin-top: 7px; }
.mini-row span:last-child { color: var(--text-1); font-weight: 550; }
</style>
