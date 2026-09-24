import request from './request'

// ---------- 用户 ----------
export const pageUsers = (params) => request.get('/system/user/page', { params })
export const createUser = (data, roleIds) => request.post('/system/user', data, { params: { roleIds } })
export const updateUser = (data) => request.put('/system/user', data)
export const deleteUser = (id) => request.delete(`/system/user/${id}`)
export const changeUserStatus = (id, status) => request.put(`/system/user/${id}/status`, { status })
export const resetPassword = (id, password) => request.put(`/system/user/${id}/password`, { password })
export const assignRoles = (id, roleIds) => request.put(`/system/user/${id}/roles`, roleIds)
export const getUserRoleIds = (id) => request.get(`/system/user/${id}/roles`)

// ---------- 角色 ----------
export const pageRoles = (params) => request.get('/system/role/page', { params })
export const listAllRoles = () => request.get('/system/role/all')
export const createRole = (data) => request.post('/system/role', data)
export const updateRole = (data) => request.put('/system/role', data)
export const deleteRole = (id) => request.delete(`/system/role/${id}`)
export const assignRoleMenus = (id, menuIds) => request.put(`/system/role/${id}/menus`, menuIds)
export const getRoleMenuIds = (id) => request.get(`/system/role/${id}/menus`)

// ---------- 菜单 ----------
export const getMenuTree = (categoryCode) =>
  request.get('/system/menu/tree', { params: { categoryCode } })
export const createMenu = (data) => request.post('/system/menu', data)
export const updateMenu = (data) => request.put('/system/menu', data)
export const deleteMenu = (id) => request.delete(`/system/menu/${id}`)

// ---------- 字典 ----------
export const pageDictTypes = (params) => request.get('/system/dict/type/page', { params })
export const createDictType = (data) => request.post('/system/dict/type', data)
export const updateDictType = (data) => request.put('/system/dict/type', data)
export const deleteDictType = (id) => request.delete(`/system/dict/type/${id}`)
export const pageDictData = (params) => request.get('/system/dict/data/page', { params })
export const listDictData = (dictType) => request.get(`/system/dict/data/type/${dictType}`)
export const createDictData = (data) => request.post('/system/dict/data', data)
export const updateDictData = (data) => request.put('/system/dict/data', data)
export const deleteDictData = (id) => request.delete(`/system/dict/data/${id}`)

// ---------- 品类 ----------
export const listEnabledCategories = () => request.get('/system/category/enabled')
export const listAllCategories = () => request.get('/system/category/all')
export const createCategory = (data) => request.post('/system/category', data)
export const updateCategory = (data) => request.put('/system/category', data)
export const toggleCategory = (id) => request.put(`/system/category/${id}/toggle`)
