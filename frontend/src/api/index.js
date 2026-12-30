import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({ baseURL: '/api', timeout: 20000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('hw_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      localStorage.removeItem('hw_token')
      localStorage.removeItem('hw_user')
      if (!location.hash.includes('/login')) location.hash = '#/login'
    }
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default http

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  profile: () => http.get('/users/profile'),
  changePassword: (data) => http.post('/users/password', data)
}

export const publicApi = {
  meta: () => http.get('/public/meta')
}

export const statsApi = {
  overview: () => http.get('/stats/overview'),
  transcript: () => http.get('/stats/transcript')
}

export const userApi = {
  list: (params) => http.get('/users', { params }),
  teachers: () => http.get('/users/teachers'),
  students: (clazzId) => http.get('/users/students', { params: { clazzId } }),
  create: (data) => http.post('/users', data),
  update: (id, data) => http.put(`/users/${id}`, data),
  resetPassword: (id) => http.post(`/users/${id}/reset-password`),
  updateStatus: (id, status) => http.patch(`/users/${id}/status`, { status })
}

export const orgApi = {
  majors: () => http.get('/org/majors'),
  saveMajor: (data) => (data.id ? http.put(`/org/majors/${data.id}`, data) : http.post('/org/majors', data)),
  removeMajor: (id) => http.delete(`/org/majors/${id}`),
  classes: (params) => http.get('/org/classes', { params }),
  saveClass: (data) => (data.id ? http.put(`/org/classes/${data.id}`, data) : http.post('/org/classes', data)),
  removeClass: (id) => http.delete(`/org/classes/${id}`)
}

export const courseApi = {
  list: (params) => http.get('/courses', { params }),
  save: (data) => (data.id ? http.put(`/courses/${data.id}`, data) : http.post('/courses', data)),
  remove: (id) => http.delete(`/courses/${id}`)
}

export const teachingClassApi = {
  list: (params) => http.get('/teaching-classes', { params }),
  detail: (id) => http.get(`/teaching-classes/${id}`),
  save: (data) => (data.id ? http.put(`/teaching-classes/${data.id}`, data) : http.post('/teaching-classes', data)),
  remove: (id) => http.delete(`/teaching-classes/${id}`),
  optional: () => http.get('/teaching-classes/optional'),
  enroll: (id) => http.post(`/teaching-classes/${id}/enroll`),
  drop: (id) => http.post(`/teaching-classes/${id}/drop`)
}

export const assignmentApi = {
  list: (params) => http.get('/assignments', { params }),
  detail: (id) => http.get(`/assignments/${id}`),
  save: (data) => (data.id ? http.put(`/assignments/${data.id}`, data) : http.post('/assignments', data)),
  remove: (id) => http.delete(`/assignments/${id}`),
  publish: (id) => http.post(`/assignments/${id}/publish`),
  close: (id) => http.post(`/assignments/${id}/close`),
  todo: () => http.get('/assignments/todo'),
  runCode: (id, data) => http.post(`/assignments/${id}/run`, data),
  regrade: (id) => http.post(`/assignments/${id}/regrade`),
  remindAll: (id) => http.post(`/assignments/${id}/remind-all`)
}

export const submissionApi = {
  submit: (data) => http.post('/submissions', data),
  mine: () => http.get('/submissions/mine'),
  byAssignment: (id) => http.get(`/submissions/assignment/${id}`),
  detail: (id) => http.get(`/submissions/${id}`),
  compare: (id) => http.get(`/submissions/${id}/compare`),
  grade: (id, data) => http.post(`/submissions/${id}/grade`, data),
  returnBack: (id, data) => http.post(`/submissions/${id}/return`, data)
}

export const fileApi = {
  upload: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return http.post('/files/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  downloadUrl: (filePath, fileName, inline = false) => {
    const token = localStorage.getItem('hw_token') || ''
    const params = new URLSearchParams({ token, inline: String(inline) })
    if (fileName) params.set('name', fileName)
    return `/api/files/download/${encodeURIComponent(filePath)}?${params.toString()}`
  }
}

export const exportGradesUrl = (teachingClassId) => {
  const token = localStorage.getItem('hw_token') || ''
  return `/api/stats/teaching-class/${teachingClassId}/export?token=${encodeURIComponent(token)}`
}

export const discussionApi = {
  list: (assignmentId) => http.get(`/discussions/assignment/${assignmentId}`),
  post: (data) => http.post('/discussions', data),
  remove: (id) => http.delete(`/discussions/${id}`)
}

export const announcementApi = {
  list: (all) => http.get('/announcements', { params: { all: !!all } }),
  save: (data) => (data.id ? http.put(`/announcements/${data.id}`, data) : http.post('/announcements', data)),
  remove: (id) => http.delete(`/announcements/${id}`)
}

export const notificationApi = {
  list: () => http.get('/notifications'),
  unreadCount: () => http.get('/notifications/unread-count'),
  readAll: () => http.post('/notifications/read-all'),
  read: (id) => http.post(`/notifications/${id}/read`)
}
