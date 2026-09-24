<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-button v-permission="'system:category:add'" type="primary" plain @click="openForm()">新增品类</el-button>
      <span class="tip">新增品类 = 注册配置 + 品类模块 + 菜单，零改动公共代码（扩容 7 步）</span>
    </div>

    <el-table :data="list" border stripe v-loading="loading">
      <el-table-column prop="categoryCode" label="品类编码" min-width="120" />
      <el-table-column prop="categoryName" label="品类名称" min-width="130" />
      <el-table-column label="默认温区" min-width="160">
        <template #default="{ row }">
          {{ formatTemp(row.defaultMinTemp) }} ~ {{ formatTemp(row.defaultMaxTemp) }} ℃
        </template>
      </el-table-column>
      <el-table-column prop="frontRoute" label="前端路由" min-width="100" />
      <el-table-column prop="sort" label="排序" width="70" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-switch
            :model-value="row.enabled === 1"
            @change="(v) => handleToggle(row, v)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="140" />
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button v-permission="'system:category:edit'" link type="primary" @click="openForm(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑品类' : '新增品类'" width="520px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="品类编码">
          <el-input v-model="form.categoryCode" :disabled="!!form.id" placeholder="如 vaccine" />
        </el-form-item>
        <el-form-item label="品类名称">
          <el-input v-model="form.categoryName" placeholder="如 疫苗冷链" />
        </el-form-item>
        <el-form-item label="默认最低温度">
          <el-input-number v-model="form.defaultMinTemp" :precision="1" :step="1" />
        </el-form-item>
        <el-form-item label="默认最高温度">
          <el-input-number v-model="form.defaultMaxTemp" :precision="1" :step="1" />
        </el-form-item>
        <el-form-item label="前端路由根">
          <el-input v-model="form.frontRoute" placeholder="如 /vaccine" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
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
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listAllCategories, createCategory, updateCategory, toggleCategory } from '@/api/system'

const loading = ref(false)
const list = ref([])
const formVisible = ref(false)
const form = reactive({
  id: null, categoryCode: '', categoryName: '', enabled: 1,
  defaultMinTemp: null, defaultMaxTemp: null, frontRoute: '', sort: 0, remark: ''
})

function formatTemp(t) {
  return t == null ? '-' : Number(t).toFixed(1)
}

async function load() {
  loading.value = true
  try {
    const { data } = await listAllCategories()
    list.value = data
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row
    ? { ...row }
    : { id: null, categoryCode: '', categoryName: '', enabled: 1, defaultMinTemp: null, defaultMaxTemp: null, frontRoute: '', sort: 0, remark: '' })
  formVisible.value = true
}

async function saveForm() {
  if (form.id) {
    await updateCategory(form)
  } else {
    await createCategory(form)
  }
  ElMessage.success('保存成功')
  formVisible.value = false
  load()
}

async function handleToggle(row, val) {
  await toggleCategory(row.id)
  row.enabled = val ? 1 : 0
  ElMessage.success(`品类「${row.categoryName}」${val ? '已启用' : '已停用'}`)
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.tip {
  font-size: 12px;
  color: var(--text-sub);
}
</style>
