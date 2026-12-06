<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">消息中心</h2>
        <div class="page-sub">共 {{ list.length }} 条消息，未读 {{ unread }} 条</div>
      </div>
      <el-button :disabled="!unread" :icon="Check" @click="readAll">全部标为已读</el-button>
    </div>

    <div class="card" style="padding: 4px">
      <div
        v-for="n in list"
        :key="n.id"
        class="msg"
        :class="{ unread: !n.read }"
        @click="open(n)"
      >
        <div class="msg-icon" :class="n.type">{{ typeIcon(n.type) }}</div>
        <div class="msg-body">
          <div class="msg-title">
            {{ n.title }}
            <span v-if="!n.read" class="dot"></span>
          </div>
          <div class="msg-content">{{ n.content }}</div>
          <div class="msg-time">{{ n.createdAt }}</div>
        </div>
        <el-icon class="msg-arrow"><ArrowRight /></el-icon>
      </div>
      <el-empty v-if="!list.length" description="暂无消息" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Check } from '@element-plus/icons-vue'
import { notificationApi } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const store = useUserStore()
const list = ref([])
const unread = ref(0)

function typeIcon(type) {
  return { ASSIGNMENT: '文', GRADE: '评', COURSE: '课', SYSTEM: '系' }[type] || '通'
}

async function load() {
  const res = await notificationApi.list()
  list.value = res.items || []
  unread.value = res.unread || 0
  store.setUnread(res.unread || 0)
}

async function open(n) {
  if (!n.read) {
    await notificationApi.read(n.id)
    n.read = true
    unread.value = Math.max(0, unread.value - 1)
    store.setUnread(unread.value)
  }
  if (n.link) router.push(n.link)
}

async function readAll() {
  await notificationApi.readAll()
  list.value.forEach((n) => (n.read = true))
  unread.value = 0
  store.setUnread(0)
}

onMounted(load)
</script>

<style scoped>
.msg {
  display: flex; align-items: center; gap: 13px; padding: 15px 16px;
  border-bottom: 1px solid var(--line); cursor: pointer; transition: background .15s ease;
}
.msg:last-child { border-bottom: none; }
.msg:hover { background: #f8faff; }
.msg.unread { background: #fbfcff; }
.msg-icon {
  width: 36px; height: 36px; flex: 0 0 36px; border-radius: 11px; display: grid; place-items: center;
  font-size: 13px; font-weight: 600; background: #eef2ff; color: #4f7cf5;
}
.msg-icon.GRADE { background: #fff4e6; color: #e8590c; }
.msg-icon.COURSE { background: #e6fcf5; color: #0ca678; }
.msg-icon.SYSTEM { background: #f3f0ff; color: #7048e8; }
.msg-body { flex: 1; min-width: 0; }
.msg-title { font-size: 13.8px; font-weight: 600; display: flex; align-items: center; gap: 8px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: #f03e3e; }
.msg-content { font-size: 12.8px; color: var(--text-2); margin-top: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.msg-time { font-size: 11.5px; color: var(--text-3); margin-top: 4px; }
.msg-arrow { color: #cbd5e1; }
</style>
