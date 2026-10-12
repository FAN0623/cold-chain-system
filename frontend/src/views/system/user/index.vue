<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.username" placeholder="用户名" clearable style="width: 200px" @keyup.enter="load" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option v-for="d in dict.getOptions('sys_normal_disable')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button v-permission="'system:user:add'" type="primary" plain @click="openForm()">新增用户</el-button>
    </div>

    <el-table :data="list" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="realName" label="姓名" min-width="120" />
      <el-table-column prop="phone" label="手机号" min-width="130" />
      <el-table-column prop="deptId" label="部门ID" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            @change="(v) => changeStatus(row, v)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" min-width="160" />
      <el-table-column label="操作" width="300" fixed="right">
        <template #default="{ row }">
          <el-button v-permission="'system:user:edit'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-permission="'system:user:resetPwd'" link type="warning" @click="openReset(row)">重置密码</el-button>
          <el-button v-permission="'system:user:assignRole'" link type="success" @click="openAssign(row)">分配角色</el-button>
          <el-button v-permission="'system:user:delete'" link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.current"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 12px; justify-content: flex-end"
      @change="load"
    />

    <!-- 新增/编辑 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑用户' : '新增用户'" width="480px">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" prop="password">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="部门ID">
          <el-input-number v-model="form.deptId" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码 -->
    <el-dialog v-model="resetVisible" title="重置密码" width="420px">
      <el-form label-width="90px">
        <el-form-item label="新密码">
          <el-input v-model="resetForm.password" type="password" show-password placeholder="输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" @click="doReset">确认</el-button>
      </template>
    </el-dialog>

    <!-- 分配角色 -->
    <el-dialog v-model="assignVisible" title="分配角色" width="420px">
      <el-checkbox-group v-model="assignForm.roleIds">
        <el-checkbox v-for="role in roles" :key="role.id" :label="role.id" :value="role.id">
          {{ role.roleName }}（{{ role.roleCode }}）
        </el-checkbox>
      </el-checkbox-group>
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
import {
  pageUsers, createUser, updateUser, deleteUser, changeUserStatus,
  resetPassword, assignRoles, getUserRoleIds, listAllRoles
} from '@/api/system'
import { useDictStore } from '@/stores/dict'

const dict = useDictStore()
dict.load('sys_normal_disable')

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, username: '', status: null })
const roles = ref([])

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, username: '', password: '', realName: '', phone: '', email: '', deptId: null, status: 1 })
const formRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const resetVisible = ref(false)
const resetForm = reactive({ userId: null, password: '' })
const assignVisible = ref(false)
const assignForm = reactive({ userId: null, roleIds: [] })

async function load() {
  loading.value = true
  try {
    const { data } = await pageUsers(query)
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : { id: null, username: '', password: '', realName: '', phone: '', email: '', deptId: null, status: 1 })
  formVisible.value = true
}

async function saveForm() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) {
      await updateUser(form)
    } else {
      await createUser(form)
    }
    ElMessage.success('保存成功')
    formVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function changeStatus(row, val) {
  await changeUserStatus(row.id, val ? 1 : 0)
  row.status = val ? 1 : 0
  ElMessage.success('状态已更新')
}

function openReset(row) {
  resetForm.userId = row.id
  resetForm.password = ''
  resetVisible.value = true
}

async function doReset() {
  if (!resetForm.password) {
    ElMessage.warning('请输入新密码')
    return
  }
  await resetPassword(resetForm.userId, resetForm.password)
  ElMessage.success('密码已重置')
  resetVisible.value = false
}

async function openAssign(row) {
  assignForm.userId = row.id
  const { data } = await getUserRoleIds(row.id)
  assignForm.roleIds = data
  assignVisible.value = true
}

async function doAssign() {
  await assignRoles(assignForm.userId, assignForm.roleIds)
  ElMessage.success('角色已分配')
  assignVisible.value = false
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除用户「${row.username}」？`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  const { data } = await listAllRoles()
  roles.value = data
})
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
</style>
