<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.roleName" placeholder="角色名称" clearable style="width: 200px" @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button v-permission="'system:role:add'" type="primary" plain @click="openForm()">新增角色</el-button>
    </div>

    <el-table :data="list" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="roleCode" label="角色编码" min-width="130" />
      <el-table-column prop="roleName" label="角色名称" min-width="150" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="160" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button v-permission="'system:role:edit'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-permission="'system:role:assignMenu'" link type="success" @click="openAssign(row)">分配菜单</el-button>
          <el-button v-permission="'system:role:delete'" link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.current"
      v-model:page-size="query.size"
      :total="total"
      layout="total, prev, pager, next"
      style="margin-top: 12px; justify-content: flex-end"
      @change="load"
    />

    <el-dialog v-model="formVisible" :title="form.id ? '编辑角色' : '新增角色'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色编码">
          <el-input v-model="form.roleCode" :disabled="!!form.id" placeholder="如 MONITOR" />
        </el-form-item>
        <el-form-item label="角色名称">
          <el-input v-model="form.roleName" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 分配菜单 -->
    <el-dialog v-model="assignVisible" :title="`分配菜单 - ${assignRole.roleName}`" width="520px">
      <el-tree
        ref="menuTreeRef"
        :data="menuTree"
        show-checkbox
        node-key="id"
        :props="{ label: 'menuName', children: 'children' }"
        default-expand-all
      />
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" @click="doAssign">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageRoles, createRole, updateRole, deleteRole, getMenuTree, assignRoleMenus, getRoleMenuIds } from '@/api/system'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, roleName: '' })

const formVisible = ref(false)
const form = reactive({ id: null, roleCode: '', roleName: '', status: 1, remark: '' })

const assignVisible = ref(false)
const assignRole = reactive({ id: null, roleName: '' })
const menuTree = ref([])
const menuTreeRef = ref()

async function load() {
  loading.value = true
  try {
    const { data } = await pageRoles(query)
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : { id: null, roleCode: '', roleName: '', status: 1, remark: '' })
  formVisible.value = true
}

async function saveForm() {
  if (form.id) {
    await updateRole(form)
  } else {
    await createRole(form)
  }
  ElMessage.success('保存成功')
  formVisible.value = false
  load()
}

async function openAssign(row) {
  assignRole.id = row.id
  assignRole.roleName = row.roleName
  const [{ data: tree }, { data: checked }] = await Promise.all([getMenuTree(), getRoleMenuIds(row.id)])
  menuTree.value = toTree(tree, 0)
  assignVisible.value = true
  // 等待树渲染后回填勾选
  setTimeout(() => {
    menuTreeRef.value.setCheckedKeys(checked)
  }, 100)
}

async function doAssign() {
  const checked = menuTreeRef.value.getCheckedKeys()
  const halfChecked = menuTreeRef.value.getHalfCheckedKeys()
  await assignRoleMenus(assignRole.id, [...checked, ...halfChecked])
  ElMessage.success('菜单已分配')
  assignVisible.value = false
}

function toTree(list, parentId) {
  return list
    .filter((m) => m.parentId === parentId)
    .map((m) => ({ ...m, children: toTree(list, m.id) }))
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除角色「${row.roleName}」？`, '提示', { type: 'warning' })
  await deleteRole(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
</style>
