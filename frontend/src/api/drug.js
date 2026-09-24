import request from './request'

// ========== M2 药品合规域：批次 / 检查 / 追溯码 / 验证报告 / 偏差 ==========

// ---------- 批次 ----------
export const pageDrugBatches = (params) => request.get('/drug/batch/page', { params })
export const getDrugBatch = (id) => request.get(`/drug/batch/${id}`)
export const getBatchTempSummary = (categoryCode) =>
  request.get('/drug/batch/temp-summary', { params: { categoryCode } })
export const createDrugBatch = (data) => request.post('/drug/batch', data)
export const updateDrugBatch = (data) => request.put('/drug/batch', data)
export const deleteDrugBatch = (id) => request.delete(`/drug/batch/${id}`)

// ---------- 合规检查 ----------
export const pageComplianceChecks = (params) => request.get('/drug/check/page', { params })
export const createComplianceCheck = (data) => request.post('/drug/check', data)
export const confirmComplianceCheck = (id, data) => request.put(`/drug/check/${id}/confirm`, data)

// ---------- 电子追溯码 ----------
export const pageTraceCodes = (params) => request.get('/drug/trace/page', { params })
export const listTraceByBatch = (batchId) => request.get(`/drug/trace/batch/${batchId}`)
export const generateTraceCodes = (batchId, count) =>
  request.post('/drug/trace/generate', null, { params: { batchId, count } })
export const scanTraceCode = (code) => request.get('/drug/trace/scan', { params: { code } })
export const consumeTraceCode = (id) => request.put(`/drug/trace/${id}/consume`)

// ---------- 验证报告 ----------
export const pageValidationReports = (params) => request.get('/drug/validation/page', { params })
export const createValidationReport = (data) => request.post('/drug/validation', data)
export const approveValidationReport = (id, data) => request.put(`/drug/validation/${id}/approve`, data)
export const deleteValidationReport = (id) => request.delete(`/drug/validation/${id}`)

// ---------- 温度偏差 ----------
export const pageDeviations = (params) => request.get('/drug/deviation/page', { params })
export const createDeviation = (data) => request.post('/drug/deviation', data)
export const evaluateDeviation = (id, data) => request.put(`/drug/deviation/${id}/evaluate`, data)
export const closeDeviation = (id) => request.put(`/drug/deviation/${id}/close`)
