import request from './request'

// ========== M3 食品溯源域：产地 / 节点 / 批次追溯 / 终端 / 报表 / 扫码 ==========

// ---------- 产地 ----------
export const pageOrigins = (params) => request.get('/food/origin/page', { params })
export const createOrigin = (data) => request.post('/food/origin', data)
export const updateOrigin = (data) => request.put('/food/origin', data)
export const deleteOrigin = (id) => request.delete(`/food/origin/${id}`)

// ---------- 物流节点 ----------
export const pageNodes = (params) => request.get('/food/node/page', { params })
export const getNodeChain = () => request.get('/food/node/chain')
export const createNode = (data) => request.post('/food/node', data)
export const updateNode = (data) => request.put('/food/node', data)
export const deleteNode = (id) => request.delete(`/food/node/${id}`)

// ---------- 食品批次 / 追溯链 ----------
export const pageFoodBatches = (params) => request.get('/food/batch/page', { params })
export const getFoodBatch = (id) => request.get(`/food/batch/${id}`)
export const traceFoodChain = (batchNo) => request.get(`/food/batch/trace/${batchNo}`)
export const createFoodBatch = (data) => request.post('/food/batch', data)
export const updateFoodBatch = (data) => request.put('/food/batch', data)
export const deleteFoodBatch = (id) => request.delete(`/food/batch/${id}`)

// ---------- 零售终端 ----------
export const pageTerminals = (params) => request.get('/food/terminal/page', { params })
export const createTerminal = (data) => request.post('/food/terminal', data)
export const updateTerminal = (data) => request.put('/food/terminal', data)
export const auditTerminal = (id, data) => request.put(`/food/terminal/${id}/audit`, data)
export const deleteTerminal = (id) => request.delete(`/food/terminal/${id}`)

// ---------- 报表 ----------
export const getFoodReport = () => request.get('/food/batch/report')

// ---------- 消费者扫码（公开免登录） ----------
export const publicScanFood = (code) => request.get(`/public/scan/${code}`)
