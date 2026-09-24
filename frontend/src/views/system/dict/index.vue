<template>
  <el-row :gutter="12">
    <!-- 字典类型 -->
    <el-col :span="10">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>字典类型</span>
            <el-button v-permission="'system:dict:add'" type="primary" size="small" @click="openTypeForm()">新增</el-button>
          </div>
        </template>
        <el-table :data="types" border stripe v-loading="typeLoading" highlight-current-row @current-change="handleTypeChange">
          <el-table-column prop="dictName" label="名称" min-width="120" />
          <el-table-column prop="dictType" label="类型编码" min-width="130" />
          <el-table-column label="状态" width="70">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button v-permission="'system:dict:edit'" link type="primary" @click="openTypeForm(row)">编辑</el-button>
              <el-button v-permission="'system:dict:delete'" link type="danger" @click="deleteType(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          v-model:current-page="typeQuery.current"
          :total="typeTotal"
          layout="total, prev, pager, next"
          style="margin-top: 10px; justify-content: flex-end"
          @change="loadTypes"
        />
      </el-card>
    </el-col>

    <!-- 字典数据项 -->
    <el-col :span="14">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>字典数据项：{{ currentType?.dictType || '未选择' }}</span>
            <el-button v-permission="'system:dict:add'" type="primary" size="small" :disabled="!currentType" @click="openDataForm()">新增</el-button>
          </div>
        </template>
        <el-table :data="datas" border stripe v-loading="dataLoading">
          <el-table-column prop="dictLabel" label="标签" min-width="120" />
          <el-table-column prop="dictValue" label="值" min-width="120" />
          <el-table-column prop="sort" label="排序" width="70" />
          <el-table-column label="状态" width="70">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button v-permission="'system:dict:edit'" link type="primary" @click="openDataForm(row)">编辑</el-button>
              <el-button v-permission="'system:dict:delete'" link type="danger" @click="deleteData(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          v-model:current-page="dataQuery.current"
          :total="dataTotal"
          layout="total, prev, pager, next"
          style="margin-top: 10px; justify-content: flex-end"
          @change="loadDatas"
        />
      </el-card>
    </el-col>
  </el-row>

  <!-- 类型表单 -->
  <el-dialog v-model="typeFormVisible" :title="typeForm.id ? '编辑字典类型' : '新增字典类型'" width="440px">
    <el-form :model="typeForm" label-width="90px">
      <el-form-item label="名称">
        <el-input v-model="typeForm.dictName" />
      </el-form-item>
      <el-form-item label="类型编码">
        <el-input v-model="typeForm.dictType" :disabled="!!typeForm.id" placeholder="如 sys_normal_disable" />
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="typeForm.status" :active-value="1" :inactive-value="0" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="typeForm.remark" type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="typeFormVisible = false">取消</el-button>
      <el-button type="primary" @click="saveType">保存</el-button>
    </template>
  </el-dialog>

  <!-- 数据项表单 -->
  <el-dialog v-model="dataFormVisible" :title="dataForm.id ? '编辑数据项' : '新增数据项'" width="440px">
    <el-form :model="dataForm" label-width="90px">
      <el-form-item label="标签">
        <el-input v-model="dataForm.dictLabel" />
      </el-form-item>
      <el-form-item label="值">
        <el-input v-model="dataForm.dictValue" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="dataForm.sort" :min="0" />
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="dataForm.status" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dataFormVisible = false">取消</el-button>
      <el-button type="primary" @click="saveData">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageDictTypes, createDictType, updateDictType, deleteDictType,
  pageDictData, createDictData, updateDictData, deleteDictData
} from '@/api/system'

const typeLoading = ref(false)
const types = ref([])
const typeTotal = ref(0)
const typeQuery = reactive({ current: 1, size: 10, dictName: '' })
const currentType = ref(null)

const dataLoading = ref(false)
const datas = ref([])
const dataTotal = ref(0)
const dataQuery = reactive({ current: 1, size: 10, dictType: '' })

const typeFormVisible = ref(false)
const typeForm = reactive({ id: null, dictName: '', dictType: '', status: 1, remark: '' })
const dataFormVisible = ref(false)
const dataForm = reactive({ id: null, dictLabel: '', dictValue: '', sort: 0, status: 1 })

async function loadTypes() {
  typeLoading.value = true
  try {
    const { data } = await pageDictTypes(typeQuery)
    types.value = data.records
    typeTotal.value = data.total
    if (!currentType.value && data.records.length) {
      currentType.value = data.records[0]
      loadDatas()
    }
  } finally {
    typeLoading.value = false
  }
}

function handleTypeChange(row) {
  currentType.value = row
  dataQuery.current = 1
  loadDatas()
}

async function loadDatas() {
  if (!currentType.value) return
  dataLoading.value = true
  try {
    dataQuery.dictType = currentType.value.dictType
    const { data } = await pageDictData(dataQuery)
    datas.value = data.records
    dataTotal.value = data.total
  } finally {
    dataLoading.value = false
  }
}

function openTypeForm(row) {
  Object.assign(typeForm, row ? { ...row } : { id: null, dictName: '', dictType: '', status: 1, remark: '' })
  typeFormVisible.value = true
}

async function saveType() {
  if (typeForm.id) {
    await updateDictType(typeForm)
  } else {
    await createDictType(typeForm)
  }
  ElMessage.success('保存成功')
  typeFormVisible.value = false
  loadTypes()
}

async function deleteType(row) {
  await ElMessageBox.confirm(`确认删除字典类型「${row.dictName}」？其数据项将一并失效`, '提示', { type: 'warning' })
  await deleteDictType(row.id)
  if (currentType.value?.id === row.id) currentType.value = null
  loadTypes()
}

function openDataForm(row) {
  Object.assign(dataForm, row
    ? { ...row }
    : { id: null, dictLabel: '', dictValue: '', sort: 0, status: 1 })
  dataFormVisible.value = true
}

async function saveData() {
  const payload = { ...dataForm, dictType: currentType.value.dictType }
  if (payload.id) {
    await updateDictData(payload)
  } else {
    await createDictData(payload)
  }
  ElMessage.success('保存成功')
  dataFormVisible.value = false
  loadDatas()
}

async function deleteData(row) {
  await ElMessageBox.confirm(`确认删除数据项「${row.dictLabel}」？`, '提示', { type: 'warning' })
  await deleteDictData(row.id)
  loadDatas()
}

onMounted(loadTypes)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
