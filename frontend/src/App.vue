<template>
  <div class="shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">文</span>
        <div>
          <strong>文档共享平台</strong>
          <small>Spring Boot + Vue</small>
        </div>
      </div>
      <nav>
        <button v-for="item in navItems" :key="item.key" :class="{ active: view === item.key }" @click="view = item.key">
          <span>{{ item.icon }}</span>{{ item.label }}
        </button>
      </nav>
      <section class="role-card">
        <span>当前角色</span>
        <select v-model="role">
          <option value="USER">普通用户</option>
          <option value="ADMIN">管理员</option>
        </select>
      </section>
    </aside>

    <main>
      <header class="topbar">
        <div>
          <h1>{{ currentTitle }}</h1>
          <p>文档上传后会保存到数据库，下载、评价、举报、删除和统计都会实时更新。</p>
        </div>
        <button class="primary" @click="openUpload">上传文档</button>
      </header>

      <section v-if="view === 'home'" class="dashboard">
        <article class="stat" v-for="item in statCards" :key="item.label">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
        </article>
      </section>

      <section v-if="view === 'home'" class="content-grid">
        <div class="panel large">
          <div class="panel-title">
            <h2>文档查询</h2>
            <div class="query">
              <input v-model="keyword" placeholder="按标题、摘要、格式、文件名搜索" @keyup.enter="loadDocuments">
              <select v-model="category" @change="loadDocuments">
                <option value="">全部类别</option>
                <option v-for="item in categories" :key="item.id" :value="item.name">{{ item.name }}</option>
              </select>
              <button @click="loadDocuments">查询</button>
            </div>
          </div>
          <div class="category-strip">
            <button :class="{ active: category === '' }" @click="selectCategory('')">全部</button>
            <button v-for="item in categories" :key="item.id" :class="{ active: category === item.name }" @click="selectCategory(item.name)">
              {{ item.name }} <span>{{ item.documentCount }}</span>
            </button>
          </div>
          <div class="document-list">
            <article v-for="doc in documents" :key="doc.id" class="document-card">
              <div class="file-type">{{ doc.fileType }}</div>
              <div>
                <div class="doc-head">
                  <h3>{{ doc.title }}</h3>
                  <span v-if="doc.recommended" class="badge">推荐</span>
                </div>
                <p>{{ doc.summary }}</p>
                <div class="meta">
                  <span>{{ doc.category }}</span>
                  <span>{{ doc.author }}</span>
                  <span>{{ doc.fileName }}</span>
                  <span>{{ formatSize(doc.sizeKb) }}</span>
                  <span>下载 {{ doc.downloads }}</span>
                  <span>评分 {{ doc.rating || '暂无' }}</span>
                  <span>质量 {{ doc.quality }}</span>
                </div>
              </div>
              <div class="doc-actions">
                <button @click="previewDoc(doc)">预览</button>
                <button @click="download(doc)">下载</button>
                <button @click="openReview(doc)">评价</button>
                <button class="danger" @click="openReport(doc)">举报</button>
              </div>
            </article>
          </div>
        </div>

        <aside class="stack">
          <section class="panel">
            <div class="panel-title">
              <h2>公告</h2>
              <span class="muted">{{ announcements.length }} 条</span>
            </div>
            <article v-for="notice in announcements" :key="notice.id" class="notice">
              <strong>{{ notice.title }}</strong>
              <p>{{ notice.content }}</p>
              <span>{{ notice.publishedAt }}</span>
            </article>
          </section>

          <section class="panel">
            <div class="panel-title">
              <h2>主动推荐</h2>
              <button @click="loadRecommended">刷新</button>
            </div>
            <ul class="recommend-list">
              <li v-for="doc in recommendedDocs" :key="doc.id">{{ doc.title }}<span>{{ doc.rating || '暂无评分' }}</span></li>
            </ul>
          </section>
        </aside>
      </section>

      <section v-if="view === 'admin'" class="content-grid">
        <div class="panel large">
          <div class="panel-title">
            <h2>文档管理</h2>
            <span class="badge">删除会同步清理评价和举报</span>
          </div>
          <table>
            <thead>
              <tr><th>文档</th><th>分类</th><th>作者</th><th>下载</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="doc in documents" :key="doc.id">
                <td>{{ doc.title }}</td>
                <td>{{ doc.category }}</td>
                <td>{{ doc.author }}</td>
                <td>{{ doc.downloads }}</td>
                <td><button class="danger" @click="removeDocument(doc)">删除</button></td>
              </tr>
            </tbody>
          </table>
        </div>

        <aside class="stack">
          <section class="panel">
            <h2>用户管理</h2>
            <table>
              <thead>
                <tr><th>用户</th><th>角色</th><th>状态</th><th>操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="user in users" :key="user.id">
                  <td>{{ user.username }}</td>
                  <td>{{ user.role === 'ADMIN' ? '管理员' : '普通用户' }}</td>
                  <td><span :class="['status', user.enabled ? 'ok' : 'off']">{{ user.enabled ? '启用' : '禁用' }}</span></td>
                  <td><button class="danger" @click="removeUser(user)">删除</button></td>
                </tr>
              </tbody>
            </table>
          </section>

          <section class="panel">
            <h2>文档类别管理</h2>
            <article class="category-row" v-for="item in categories" :key="item.id">
              <strong>{{ item.name }}</strong>
              <p>{{ item.description }}，当前 {{ item.documentCount }} 份文档</p>
              <button class="danger" @click="removeCategory(item)">删除空分类</button>
            </article>
          </section>

          <section class="panel">
            <h2>举报记录</h2>
            <p v-if="reports.length === 0" class="muted">暂无举报。</p>
            <article class="notice" v-for="(item, index) in reports" :key="index">
              <strong>文档 ID：{{ item.documentId }}</strong>
              <p>{{ item.reason }}</p>
            </article>
          </section>
        </aside>
      </section>

      <section v-if="view === 'stats'" class="stats-view">
        <div class="panel">
          <div class="panel-title">
            <h2>统计模块</h2>
            <button @click="loadAll">重新统计</button>
          </div>
          <div class="dashboard">
            <article class="stat" v-for="item in statCards" :key="item.label">
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
            </article>
          </div>
        </div>

        <div class="chart-grid">
          <section class="panel chart-panel">
            <div class="panel-title">
              <h2>分类占比</h2>
              <span class="muted">按文档数量</span>
            </div>
            <div class="pie-layout">
              <div class="pie-chart" :style="categoryPieStyle">
                <div class="pie-hole">
                  <strong>{{ stats.documentCount ?? 0 }}</strong>
                  <span>文档</span>
                </div>
              </div>
              <ul class="chart-legend">
                <li v-for="item in categoryChartData" :key="item.name">
                  <i :style="{ background: item.color }"></i>
                  <span>{{ item.name }}</span>
                  <strong>{{ item.value }}</strong>
                  <em>{{ item.percent }}%</em>
                </li>
              </ul>
            </div>
          </section>

          <section class="panel chart-panel">
            <div class="panel-title">
              <h2>下载排行</h2>
              <span class="muted">Top {{ downloadBars.length }}</span>
            </div>
            <div class="bar-chart">
              <div v-for="item in downloadBars" :key="item.id" class="bar-row">
                <span class="bar-label" :title="item.title">{{ item.title }}</span>
                <div class="bar-track">
                  <div class="bar-fill" :style="{ width: `${item.percent}%` }"></div>
                </div>
                <strong>{{ item.downloads }}</strong>
              </div>
            </div>
          </section>

          <section class="panel chart-panel">
            <div class="panel-title">
              <h2>评分分布</h2>
              <span class="muted">按星级区间</span>
            </div>
            <div class="rating-bars">
              <div v-for="item in ratingBuckets" :key="item.label" class="rating-row">
                <span>{{ item.label }}</span>
                <div class="bar-track">
                  <div class="rating-fill" :style="{ width: `${item.percent}%` }"></div>
                </div>
                <strong>{{ item.count }}</strong>
              </div>
            </div>
          </section>

          <section class="panel chart-panel">
            <div class="panel-title">
              <h2>质量状态</h2>
              <span class="muted">审核结果概览</span>
            </div>
            <div class="quality-list">
              <article v-for="item in qualityStats" :key="item.name">
                <span>{{ item.name }}</span>
                <strong>{{ item.count }}</strong>
                <div class="mini-track">
                  <i :style="{ width: `${item.percent}%`, background: item.color }"></i>
                </div>
              </article>
            </div>
          </section>
        </div>
      </section>
    </main>

    <div v-if="modal" class="modal-backdrop" @click.self="closeModal">
      <section class="modal">
        <button class="close" @click="closeModal">×</button>

        <template v-if="modal === 'upload'">
          <h2>上传文档</h2>
          <div class="form-grid">
            <label>标题<input v-model="uploadForm.title"></label>
            <label>类别<select v-model="uploadForm.category"><option v-for="item in categories" :key="item.id">{{ item.name }}</option></select></label>
            <label>作者<input v-model="uploadForm.author"></label>
            <label>文件<input type="file" @change="onFileChange"></label>
            <label>摘要<textarea v-model="uploadForm.summary"></textarea></label>
          </div>
          <button class="primary full" @click="submitUpload">提交上传</button>
        </template>

        <template v-if="modal === 'preview'">
          <h2>{{ selectedDoc.title }}</h2>
          <p>{{ selectedDoc.summary }}</p>
          <div class="preview-box">
            <iframe v-if="previewUrl && canInlinePreview" :src="previewUrl" title="文档预览"></iframe>
            <div v-else>
              <strong>{{ selectedDoc.fileType }} 文档</strong>
              <span>当前文件类型不适合浏览器内嵌预览，请下载后查看原始文件。</span>
            </div>
          </div>
        </template>

        <template v-if="modal === 'review'">
          <h2>评价：{{ selectedDoc.title }}</h2>
          <div class="form-grid">
            <label>评分
              <select v-model.number="reviewForm.rating">
                <option v-for="score in [5, 4, 3, 2, 1]" :key="score" :value="score">{{ score }} 分</option>
              </select>
            </label>
            <label>评价内容<textarea v-model="reviewForm.comment"></textarea></label>
          </div>
          <button class="primary full" @click="submitReview">提交评价</button>
        </template>

        <template v-if="modal === 'report'">
          <h2>举报：{{ selectedDoc.title }}</h2>
          <label>举报原因<textarea v-model="reportForm.reason"></textarea></label>
          <button class="primary full" @click="submitReport">提交举报</button>
        </template>
      </section>
    </div>

    <div class="toast" :class="{ show: toast }">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import {
  deleteAdminCategory,
  deleteAdminDocument,
  deleteAdminUser,
  downloadDocument,
  fetchAdminUsers,
  fetchAnnouncements,
  fetchCategories,
  fetchDocuments,
  fetchReports,
  fetchStats,
  previewDocument,
  reportDocument,
  reviewDocument,
  uploadDocument
} from './services/api'

const chartColors = ['#0f9f8f', '#4766d8', '#d48b2f', '#cc4f68', '#6d7f8d', '#8f64c8']

const role = ref('ADMIN')
const view = ref('home')
const keyword = ref('')
const category = ref('')
const documents = ref([])
const recommendedDocs = ref([])
const categories = ref([])
const announcements = ref([])
const users = ref([])
const reports = ref([])
const stats = ref({})
const modal = ref(null)
const selectedDoc = ref({})
const toast = ref('')
const previewUrl = ref('')

const uploadForm = reactive({
  title: '',
  category: '',
  author: '当前用户',
  summary: '',
  file: null
})

const reviewForm = reactive({
  rating: 5,
  comment: ''
})

const reportForm = reactive({
  reason: ''
})

const navItems = computed(() => {
  const base = [
    { key: 'home', label: '文档中心', icon: '查' },
    { key: 'stats', label: '统计分析', icon: '统' }
  ]
  if (role.value === 'ADMIN') base.splice(1, 0, { key: 'admin', label: '后台管理', icon: '管' })
  return base
})

const currentTitle = computed(() => ({
  home: '文档查询与操作',
  admin: '管理员控制台',
  stats: '文档统计分析'
}[view.value]))

const statCards = computed(() => [
  { label: '用户数量', value: stats.value.userCount ?? 0 },
  { label: '文档数量', value: stats.value.documentCount ?? 0 },
  { label: '分类数量', value: stats.value.categoryCount ?? 0 },
  { label: '下载总数', value: stats.value.totalDownloads ?? 0 },
  { label: '平均评分', value: stats.value.averageRating ?? 0 }
])

const categoryChartData = computed(() => {
  const total = categories.value.reduce((sum, item) => sum + item.documentCount, 0)
  return categories.value.map((item, index) => {
    const value = item.documentCount
    return {
      name: item.name,
      value,
      color: chartColors[index % chartColors.length],
      percent: total ? Math.round((value / total) * 100) : 0
    }
  })
})

const categoryPieStyle = computed(() => {
  const total = categoryChartData.value.reduce((sum, item) => sum + item.value, 0)
  if (!total) return { background: '#edf7f4' }
  let cursor = 0
  const stops = categoryChartData.value.map((item) => {
    const start = cursor
    cursor += (item.value / total) * 100
    return `${item.color} ${start}% ${cursor}%`
  })
  return { background: `conic-gradient(${stops.join(', ')})` }
})

const downloadBars = computed(() => {
  const sorted = [...documents.value].sort((a, b) => b.downloads - a.downloads).slice(0, 8)
  const max = Math.max(...sorted.map((item) => item.downloads), 1)
  return sorted.map((item) => ({
    ...item,
    percent: Math.max(6, Math.round((item.downloads / max) * 100))
  }))
})

const ratingBuckets = computed(() => {
  const buckets = [
    { label: '5分', min: 4.5, max: 5.1, count: 0 },
    { label: '4分', min: 3.5, max: 4.5, count: 0 },
    { label: '3分', min: 2.5, max: 3.5, count: 0 },
    { label: '2分', min: 1.5, max: 2.5, count: 0 },
    { label: '1分', min: 0.1, max: 1.5, count: 0 }
  ]
  documents.value.forEach((doc) => {
    const bucket = buckets.find((item) => doc.rating >= item.min && doc.rating < item.max)
    if (bucket) bucket.count += 1
  })
  const max = Math.max(...buckets.map((item) => item.count), 1)
  return buckets.map((item) => ({
    ...item,
    percent: item.count ? Math.max(8, Math.round((item.count / max) * 100)) : 0
  }))
})

const qualityStats = computed(() => {
  const totals = documents.value.reduce((map, doc) => {
    const key = doc.quality || '未标记'
    map[key] = (map[key] || 0) + 1
    return map
  }, {})
  const max = Math.max(...Object.values(totals), 1)
  return Object.entries(totals).map(([name, count], index) => ({
    name,
    count,
    color: chartColors[index % chartColors.length],
    percent: Math.max(8, Math.round((count / max) * 100))
  }))
})

const canInlinePreview = computed(() => {
  const type = selectedDoc.value.contentType || ''
  return type.startsWith('text/') || type === 'application/pdf' || type.startsWith('image/')
})

function showToast(message) {
  toast.value = message
  window.clearTimeout(showToast.timer)
  showToast.timer = window.setTimeout(() => (toast.value = ''), 2200)
}

function formatSize(sizeKb) {
  return sizeKb > 1024 ? `${(sizeKb / 1024).toFixed(1)} MB` : `${sizeKb} KB`
}

async function loadDocuments() {
  documents.value = await fetchDocuments({ keyword: keyword.value, category: category.value })
}

async function loadRecommended() {
  recommendedDocs.value = await fetchDocuments({ recommended: true })
}

async function loadAll() {
  const [docData, categoryData, noticeData, userData, statData, reportData] = await Promise.all([
    fetchDocuments({ keyword: keyword.value, category: category.value }),
    fetchCategories(),
    fetchAnnouncements(),
    fetchAdminUsers(),
    fetchStats(),
    fetchReports()
  ])
  documents.value = docData
  categories.value = categoryData
  announcements.value = noticeData
  users.value = userData
  stats.value = statData
  reports.value = reportData
  if (!uploadForm.category && categoryData.length > 0) uploadForm.category = categoryData[0].name
  await loadRecommended()
}

function selectCategory(value) {
  category.value = value
  loadDocuments()
}

function openUpload() {
  resetPreviewUrl()
  modal.value = 'upload'
}

function onFileChange(event) {
  uploadForm.file = event.target.files?.[0] ?? null
  if (uploadForm.file && !uploadForm.title) {
    uploadForm.title = uploadForm.file.name.replace(/\.[^.]+$/, '')
  }
}

async function submitUpload() {
  if (!uploadForm.title || !uploadForm.category || !uploadForm.author || !uploadForm.summary || !uploadForm.file) {
    showToast('请填写完整信息并选择文件')
    return
  }
  await uploadDocument(uploadForm)
  modal.value = null
  uploadForm.title = ''
  uploadForm.summary = ''
  uploadForm.file = null
  await loadAll()
  showToast('文档已保存到数据库')
}

async function previewDoc(doc) {
  resetPreviewUrl()
  selectedDoc.value = doc
  const { blob } = await previewDocument(doc.id)
  previewUrl.value = URL.createObjectURL(blob)
  modal.value = 'preview'
}

async function download(doc) {
  const { blob, fileName } = await downloadDocument(doc.id)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName || doc.fileName || doc.title
  link.click()
  URL.revokeObjectURL(url)
  await loadAll()
  showToast(`已下载：${doc.title}`)
}

function openReview(doc) {
  selectedDoc.value = doc
  reviewForm.rating = 5
  reviewForm.comment = ''
  modal.value = 'review'
}

async function submitReview() {
  if (!reviewForm.comment.trim()) {
    showToast('请填写评价内容')
    return
  }
  await reviewDocument({ documentId: selectedDoc.value.id, rating: reviewForm.rating, comment: reviewForm.comment })
  modal.value = null
  await loadAll()
  showToast('评价已写入数据库')
}

function openReport(doc) {
  selectedDoc.value = doc
  reportForm.reason = ''
  modal.value = 'report'
}

async function submitReport() {
  if (!reportForm.reason.trim()) {
    showToast('请填写举报原因')
    return
  }
  await reportDocument({ documentId: selectedDoc.value.id, reason: reportForm.reason })
  modal.value = null
  await loadAll()
  showToast('举报已提交给管理员')
}

async function removeDocument(doc) {
  if (!window.confirm(`确定删除文档“${doc.title}”吗？相关评价和举报也会一起删除。`)) return
  await deleteAdminDocument(doc.id)
  await loadAll()
  showToast('文档已删除')
}

async function removeUser(user) {
  if (!window.confirm(`确定删除用户“${user.username}”吗？`)) return
  await deleteAdminUser(user.id)
  await loadAll()
  showToast('用户已删除')
}

async function removeCategory(item) {
  if (item.documentCount > 0) {
    showToast('该分类下还有文档，不能删除')
    return
  }
  if (!window.confirm(`确定删除分类“${item.name}”吗？`)) return
  await deleteAdminCategory(item.id)
  await loadAll()
  showToast('分类已删除')
}

function closeModal() {
  modal.value = null
  resetPreviewUrl()
}

function resetPreviewUrl() {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
}

onMounted(loadAll)
onBeforeUnmount(resetPreviewUrl)
</script>
