<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">通知公告</h2>
        <div class="page-sub">教务与课程通知集中发布，置顶公告优先展示</div>
      </div>
      <div class="flex gap-12">
        <el-switch v-if="canManage" v-model="showAll" active-text="含定向公告" @change="load" />
        <el-button v-if="canManage" type="primary" :icon="Plus" @click="openDialog()">发布公告</el-button>
      </div>
    </div>

    <div class="grid" style="gap: 14px">
      <div class="card notice" v-for="a in list" :key="a.id" :class="{ pinned: a.pinned }">
        <div class="flex-between" style="align-items: flex-start">
          <div class="flex gap-12" style="align-items: flex-start">
            <div class="notice-icon" :class="{ hot: a.pinned }">
              <el-icon><component :is="a.pinned ? 'StarFilled' : 'BellFilled'" /></el-icon>
            </div>
            <div>
              <div class="notice-title">
                {{ a.title }}
                <el-tag v-if="a.pinned" size="small" type="danger" effect="light">置顶</el-tag>
                <el-tag size="small" effect="plain">{{ a.targetLabel }}</el-tag>
              </div>
              <div class="notice-meta">{{ a.publisherName }} · {{ a.createdAt }}</div>
            </div>
          </div>
          <div v-if="canManage" class="flex gap-8">
            <el-button size="small" text type="primary" @click="openDialog(a)">编辑</el-button>
            <el-button size="small" text type="danger" @click="remove(a)">删除</el-button>
          </div>
        </div>
        <p class="notice-content">{{ a.content }}</p>
      </div>
      <el-empty v-if="!list.length" description="暂无公告" />
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑公告' : '发布公告'" width="640px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="填写公告正文" />
        </el-form-item>
        <div class="flex gap-12">
          <el-form-item label="可见范围" style="flex: 1">
            <el-select v-model="form.targetRole" style="width: 100%">
              <el-option label="全站可见" value="ALL" />
              <el-option label="仅学生" value="STUDENT" />
              <el-option label="仅教师" value="TEACHER" />
            </el-select>
          </el-form-item>
          <el-form-item label="置顶" style="width: 140px"><el-switch v-model="form.pinned" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { announcementApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const list = ref([])
const showAll = ref(false)
const dialog = ref(false)
const canManage = computed(() => store.role === 'ADMIN' || store.role === 'TEACHER')
const form = reactive({ id: null, title: '', content: '', targetRole: 'ALL', pinned: false })

async function load() {
  list.value = await announcementApi.list(showAll.value)
}

function openDialog(a) {
  Object.assign(form, { id: null, title: '', content: '', targetRole: 'ALL', pinned: false })
  if (a) Object.assign(form, { ...a })
  dialog.value = true
}

async function save() {
  if (!form.title || !form.content) {
    ElMessage.warning('请填写标题与内容')
    return
  }
  await announcementApi.save({ ...form })
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}

async function remove(a) {
  await ElMessageBox.confirm(`确认删除公告「${a.title}」？`, '删除确认', { type: 'warning' })
  await announcementApi.remove(a.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.notice { padding: 18px 20px; border-left: 3px solid transparent; }
.notice.pinned { border-left-color: #f03e3e; background: linear-gradient(90deg, #fff8f8, #fff 40%); }
.notice-icon {
  width: 34px; height: 34px; flex: 0 0 34px; border-radius: 10px; display: grid; place-items: center;
  background: #eef2ff; color: #4f7cf5; font-size: 16px;
}
.notice-icon.hot { background: #fff0f0; color: #f03e3e; }
.notice-title { font-size: 15px; font-weight: 650; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.notice-meta { font-size: 12px; color: var(--text-3); margin-top: 5px; }
.notice-content { font-size: 13.5px; line-height: 1.9; color: var(--text-2); margin: 12px 0 0; white-space: pre-wrap; }
</style>
