import request from './request'

export const createTask = (data, idempotencyKey) =>
  request.post('/admin/crawl/tasks', data, {
    headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {}
  })
export const listTasks = (params) => request.get('/admin/crawl/tasks', { params })
export const getProgress = (id) => request.get(`/admin/crawl/tasks/${id}/progress`)
export const stopTask = (id) => request.post(`/admin/crawl/tasks/${id}/stop`)

export const listConfigs = (params) => request.get('/admin/crawl/configs', { params })
export const updateConfig = (id, data) => request.put(`/admin/crawl/configs/${id}`, data)

export const deleteJob = (id) => request.delete(`/admin/jobs/${id}`)
export const batchDeleteJobs = (ids) => request.post('/admin/jobs/batch-delete', { ids })
export const exportJobs = (params) =>
  request.get('/admin/jobs/export', { params, responseType: 'blob', timeout: 60000 })

export const getQuality = () => request.get('/admin/quality/overview')
export const listLogs = (params) => request.get('/admin/logs', { params })
