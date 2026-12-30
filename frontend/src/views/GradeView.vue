<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ store.isStudent ? '我的成绩' : '成绩分析' }}</h2>
        <div class="page-sub">
          {{ store.isStudent ? '按课程汇总的平时成绩，百分制折算' : '教学班提交率、平均分与成绩分布情况' }}
        </div>
      </div>
    </div>

    <template v-if="store.isStudent">
      <div class="grid grid-3">
        <div class="card course-card" v-for="c in transcript" :key="c.teachingClassId">
          <div class="flex-between">
            <div>
              <div class="course-name">{{ c.courseName }}</div>
              <div class="muted" style="font-size: 12px; margin-top: 4px">
                {{ c.courseCode }} · {{ c.credit }} 学分 · {{ c.teacherName }}
              </div>
            </div>
            <div class="ring" :style="{ background: ringBg(c.average) }">
              <span>{{ c.average }}</span>
            </div>
          </div>
          <div class="course-meta">
            <div><b>{{ c.submittedCount }}</b><span>已提交</span></div>
            <div><b>{{ c.assignmentCount }}</b><span>作业总数</span></div>
            <div><b>{{ c.gradedCount }}</b><span>已批阅</span></div>
          </div>
          <el-progress :percentage="Math.round((c.submittedCount / Math.max(c.assignmentCount, 1)) * 100)" :stroke-width="8" :color="c.color || '#4f7cf5'" />
        </div>
      </div>
      <div class="card mt-16" v-if="!transcript.length">
        <el-empty description="暂无成绩数据" />
      </div>
    </template>

    <template v-else>
      <div class="grid grid-4">
        <div class="stat">
          <div class="stat-label">{{ store.isTeacher ? '我的教学班' : '全校教学班' }}</div>
          <div class="stat-value">{{ classRows.length }}</div>
          <div class="stat-foot">共 {{ overview.studentCount ?? 0 }} 名学生</div>
        </div>
        <div class="stat">
          <div class="stat-label">平均成绩</div>
          <div class="stat-value">{{ Number(overview.averageScore || 0).toFixed(1) }}</div>
          <div class="stat-foot">已批阅作业加权</div>
        </div>
        <div class="stat">
          <div class="stat-label">待批阅</div>
          <div class="stat-value" style="color: #f59f00">{{ overview.pendingGrading ?? overview.pendingCount ?? 0 }}</div>
          <div class="stat-foot">请及时完成批阅</div>
        </div>
        <div class="stat">
          <div class="stat-label">提交总数</div>
          <div class="stat-value">{{ overview.submissionCount ?? 0 }}</div>
          <div class="stat-foot">含迟交记录</div>
        </div>
      </div>

      <div class="grid grid-2 grid-grade mt-16">
        <div class="card">
          <div class="card-title"><span>{{ store.isTeacher ? '教学班平均分对比' : '教学班提交率对比' }}</span></div>
          <ChartBox :option="barOption" :height="300" />
        </div>
        <div class="card">
          <div class="card-title"><span>成绩分布</span></div>
          <ChartBox :option="pieOption" :height="300" />
        </div>
      </div>

      <div class="card mt-16">
        <div class="card-title"><span>教学班明细</span></div>
        <el-table :data="classRows" size="large">
          <el-table-column prop="name" label="课程" min-width="200" />
          <el-table-column prop="clazzName" label="班级" min-width="180" />
          <el-table-column prop="studentCount" label="人数" width="90" />
          <el-table-column prop="assignmentCount" label="作业数" width="100" />
          <el-table-column label="提交率" width="180">
            <template #default="{ row }">
              <el-progress :percentage="row.submitRate" :stroke-width="8" color="#12b886" />
            </template>
          </el-table-column>
          <el-table-column prop="averageScore" label="平均分" width="110" />
          <el-table-column label="成绩单" width="140" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.id" size="small" text type="primary" @click="exportCsv(row)">导出 CSV</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import ChartBox from '../components/ChartBox.vue'
import { exportGradesUrl, statsApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const loading = ref(false)
const transcript = ref([])
const overview = reactive({})

function ringBg(score) {
  const color = score >= 85 ? '#12b886' : score >= 70 ? '#4f7cf5' : '#f59f00'
  return `conic-gradient(${color} ${Math.min(score, 100)}%, #eef2f8 0)`
}

const classRows = computed(() => {
  if (overview.classStats?.length) return overview.classStats
  return (overview.classRates || []).map((c) => ({
    id: c.id,
    name: c.courseName,
    clazzName: c.name,
    studentCount: c.studentCount,
    assignmentCount: '-',
    submitRate: c.submitRate,
    averageScore: '-'
  }))
})

function exportCsv(row) {
  window.open(exportGradesUrl(row.id), '_blank')
}

const barOption = computed(() => {
  const rows = classRows.value
  const metric = store.isTeacher ? 'averageScore' : 'submitRate'
  return {
    grid: { left: 8, right: 20, top: 30, bottom: 10, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: rows.map((c) => c.name.replace(/\(.*\)/, '')),
      axisLabel: { color: '#8a94a6', interval: 0, rotate: 22, fontSize: 11 },
      axisLine: { lineStyle: { color: '#e9edf5' } }
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f1f4fa' } }, axisLabel: { color: '#8a94a6' } },
    series: [
      {
        type: 'bar',
        barWidth: 26,
        data: rows.map((c) => (typeof c[metric] === 'number' ? c[metric] : 0)),
        itemStyle: {
          borderRadius: [7, 7, 0, 0],
          color: {
            type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [{ offset: 0, color: '#6f9bff' }, { offset: 1, color: '#4f7cf5' }]
          }
        }
      }
    ]
  }
})

const pieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, textStyle: { color: '#8a94a6', fontSize: 11 } },
  series: [
    {
      type: 'pie',
      radius: ['46%', '68%'],
      center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { formatter: '{b}\n{c}' , color: '#4b5563', fontSize: 11 },
      data: (overview.scoreBuckets || []).map((b, i) => ({
        name: b.label,
        value: b.count,
        itemStyle: { color: ['#f03e3e', '#f59f00', '#4f7cf5', '#12b886', '#7048e8'][i] }
      }))
    }
  ]
}))

onMounted(async () => {
  loading.value = true
  try {
    if (store.isStudent) {
      transcript.value = await statsApi.transcript()
    } else {
      Object.assign(overview, await statsApi.overview())
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.course-card { display: flex; flex-direction: column; gap: 14px; }
.course-name { font-size: 15px; font-weight: 650; }
.ring {
  width: 62px; height: 62px; border-radius: 50%; display: grid; place-items: center; position: relative;
}
.ring::after {
  content: ''; position: absolute; inset: 7px; background: #fff; border-radius: 50%;
}
.ring span { position: relative; z-index: 1; font-weight: 700; font-size: 15px; }
.course-meta { display: flex; justify-content: space-between; text-align: center; }
.course-meta b { display: block; font-size: 16px; }
.course-meta span { font-size: 11.5px; color: var(--text-3); }
</style>
