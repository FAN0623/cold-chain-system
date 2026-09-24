<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-select v-model="query.categoryCode" placeholder="品类" clearable style="width: 160px">
        <el-option v-for="c in categories" :key="c.categoryCode" :label="c.categoryName" :value="c.categoryCode" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button v-permission="'system:menu:add'" type="primary" plain @click="openForm()">新增菜单</el-button>
    </div>

    <el-table :data="tree" row-key="id" border default-expand-all v-loading="loading">
      <el-table-column prop="menuName" label="菜单名称" min-width="180" />
      <el-table-column prop="icon" label="图标" width="70" />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag size="small" :type="row.menuType === 1 ? 'warning' : row.menuType === 2 ? 'primary' : 'info'">
            {{ { 1: '目录', 2: '菜单', 3: '按钮' }[row.menuType] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="path" label="路由" min-width="150" />
      <el-table-column prop="component" label="组件" min-width="160" />
      <el-table-column prop="perms" label="权限标识" min-width="160" />
      <el-table-column prop="categoryCode" label="品类" width="100" />
      <el-table-column prop="sort" label="排序" width="70" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-permission="'system:menu:edit'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-permission="'system:menu:delete'" link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="上级菜单">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ label: 'menuName', children: 'children' }"
            check-strictly
            clearable
            placeholder="不选则为顶级"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="菜单名称">
          <el-input v-model="form.menuName" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.menuType">
            <el-radio-button :value="1">目录</el-radio-button>
            <el-radio-button :value="2">菜单</el-radio-button>
            <el-radio-button :value="3">按钮</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.menuType !== 3" label="路由路径">
          <el-input v-model="form.path" placeholder="/system/user" />
        </el-form-item>
        <el-form-item v-if="form.menuType === 2" label="组件路径">
          <el-input v-model="form.component" placeholder="system/user/index" />
        </el-form-item>
        <el-form-item v-if="form.menuType === 3" label="权限标识">
          <el-input v-model="form.perms" placeholder="system:user:add" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="Element Plus 图标名，如 User" />
        </el-form-item>
        <el-form-item label="品类归属">
          <el-select v-model="form.categoryCode" clearable placeholder="公共菜单留空" style="width: 100%">
            <el-option v-for="c in categories" :key="c.categoryCode" :label="c.categoryName" :value="c.categoryCode" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMenuTree, createMenu, updateMenu, deleteMenu, listEnabledCategories } from '@/api/system'

const loading = ref(false)
const tree = ref([])
const parentOptions = ref([])
const categories = ref([])
const query = reactive({ categoryCode: '' })

const formVisible = ref(false)
const form = reactive({ id: null, parentId: null, menuName: '', menuType: 2, path: '', component: '', perms: '', icon: '', categoryCode: null, sort: 0 })

async function load() {
  loading.value = true
  try {
    const { data } = await getMenuTree(query.categoryCode || undefined)
    tree.value = toTree(data, 0)
    parentOptions.value = tree.value
  } finally {
    loading.value = false
  }
}

function toTree(list, parentId) {
  return list
    .filter((m) => m.parentId === parentId)
    .map((m) => ({ ...m, children: toTree(list, m.id) }))
}

function openForm(row) {
  Object.assign(form, row
    ? { ...row, parentId: row.parentId || null }
    : { id: null, parentId: null, menuName: '', menuType: 2, path: '', component: '', perms: '', icon: '', categoryCode: null, sort: 0 })
  formVisible.value = true
}

async function saveForm() {
  if (form.id) {
    await updateMenu(form)
  } else {
    await createMenu(form)
  }
  ElMessage.success('保存成功')
  formVisible.value = false
  load()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除「${row.menuName}」？`, '提示', { type: 'warning' })
  await deleteMenu(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  const { data } = await listEnabledCategories()
  categories.value = data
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
