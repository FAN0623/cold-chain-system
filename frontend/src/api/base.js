import request from './request'

// ========== M1 公共底座：设备 / 监控 / 预警 / 运单 / 报表 ==========

// ---------- 设备 ----------
export const pageDevices = (params) => request.get('/base/device/page', { params })
export const createDevice = (data) => request.post('/base/device', data)
export const updateDevice = (data) => request.put('/base/device', data)
export const deleteDevice = (id) => request.delete(`/base/device/${id}`)
export const changeDeviceStatus = (id, status) => request.put(`/base/device/${id}/status`, { status })

// ---------- 实时监控 ----------
export const getLiveList = (categoryCode) => request.get('/base/monitor/live', { params: { categoryCode } })
// SSE 实时流：/base/monitor/stream?categoryCode=xxx

// ---------- 预警 ----------
export const pageWarningRules = (params) => request.get('/base/warning/rule/page', { params })
export const createWarningRule = (data) => request.post('/base/warning/rule', data)
export const updateWarningRule = (data) => request.put('/base/warning/rule', data)
export const deleteWarningRule = (id) => request.delete(`/base/warning/rule/${id}`)
export const pageWarnings = (params) => request.get('/base/warning/page', { params })
export const getWarningLogs = (id) => request.get(`/base/warning/${id}/logs`)
export const handleWarning = (id, action, remark) =>
  request.put(`/base/warning/${id}/handle`, { action, remark })

// ---------- 运单 ----------
export const pageOrders = (params) => request.get('/base/order/page', { params })
export const getOrderDetail = (id) => request.get(`/base/order/${id}`)
export const createOrder = (data) => request.post('/base/order', data)
export const updateOrder = (data) => request.put('/base/order', data)
export const deleteOrder = (id) => request.delete(`/base/order/${id}`)
export const dispatchOrder = (id, data) => request.put(`/base/order/${id}/dispatch`, data)
export const startOrder = (id) => request.put(`/base/order/${id}/start`)
export const completeOrder = (id) => request.put(`/base/order/${id}/complete`)
export const abnormalOrder = (id, remark) => request.put(`/base/order/${id}/abnormal`, { remark })
export const getOrderTrack = (id) => request.get(`/base/order/${id}/track`)

// ---------- 报表 ----------
export const getTempStatistics = (params) => request.get('/base/report/temp', { params })
