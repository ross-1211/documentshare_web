const jsonHeaders = { 'Content-Type': 'application/json' }

async function request(url, options = {}) {
  const response = await fetch(url, options)
  if (!response.ok) {
    throw new Error(`请求失败：${response.status}`)
  }
  if (response.status === 204) return null
  return response.json()
}

async function requestBlob(url) {
  const response = await fetch(url)
  if (!response.ok) {
    throw new Error(`请求失败：${response.status}`)
  }
  return {
    blob: await response.blob(),
    fileName: readFileName(response.headers.get('content-disposition'))
  }
}

function readFileName(disposition) {
  if (!disposition) return ''
  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match) return decodeURIComponent(utf8Match[1])
  const match = disposition.match(/filename="?([^"]+)"?/i)
  return match ? match[1] : ''
}

export function fetchDocuments(params = {}) {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) query.set(key, value)
  })
  const suffix = query.toString() ? `?${query}` : ''
  return request(`/api/documents${suffix}`)
}

export const fetchCategories = () => request('/api/categories')
export const fetchAdminUsers = () => request('/api/admin/users')
export const fetchAnnouncements = () => request('/api/admin/announcements')
export const fetchStats = () => request('/api/admin/stats')
export const fetchReports = () => request('/api/admin/reports')
export const deleteAdminDocument = (id) => request(`/api/admin/documents/${id}`, { method: 'DELETE' })
export const deleteAdminUser = (id) => request(`/api/admin/users/${id}`, { method: 'DELETE' })
export const deleteAdminCategory = (id) => request(`/api/admin/categories/${id}`, { method: 'DELETE' })

export function uploadDocument(form) {
  const data = new FormData()
  data.set('title', form.title)
  data.set('category', form.category)
  data.set('author', form.author)
  data.set('summary', form.summary)
  data.set('file', form.file)
  return request('/api/documents', {
    method: 'POST',
    body: data
  })
}

export const previewDocument = (id) => requestBlob(`/api/documents/${id}/preview`)
export const downloadDocument = (id) => requestBlob(`/api/documents/${id}/download`)

export function reviewDocument(payload) {
  return request('/api/reviews', {
    method: 'POST',
    headers: jsonHeaders,
    body: JSON.stringify(payload)
  })
}

export function reportDocument(payload) {
  return request('/api/reports', {
    method: 'POST',
    headers: jsonHeaders,
    body: JSON.stringify(payload)
  })
}
