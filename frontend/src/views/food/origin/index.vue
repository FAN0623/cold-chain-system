<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">产地管理</div>
        <div class="page-sub">食品产地信息 · 产地停用将导致追溯链断链</div>
      </div>
      <el-button v-if="perm('food:origin:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新增产地
      </el-button>
    </div>

    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="产地名称 / 编码" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option v-for="d in dict.getOptions('sys_normal_disable')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="originCode" label="产地编码" width="130" />
        <el-table-column prop="originName" label="产地名称" min-width="140" />
        <el-table-column label="地区" min-width="150">
          <template #default="{ row }">{{ [row.province, row.city].filter(Boolean).join(' · ') || '—' }}</template>
        </el-table-column>
        <el-table-column prop="address" label="详细地址" min-width="170" show-overflow-tooltip />
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'" effect="light">
              {{ dict.getLabel('sys_normal_disable', row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('food:origin:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="perm('food:origin:delete')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑产地' : '新增产地'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="产地编码" prop="originCode">
          <el-input v-model="form.originCode" placeholder="如 OR20260901" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="产地名称" prop="originName">
          <el-input v-model="form.originName" placeholder="如 山东烟台苹果基地" />
        </el-form-item>
        <el-form-item label="省">
          <el-input v-model="form.province" />
        </el-form-item>
        <el-form-item label="市">
          <el-input v-model="form.city" />
        </el-form-item>
        <el-form-item label="详细地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contact" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageOrigins, createOrigin, updateOrigin, deleteOrigin } from '@/api/food'
import { useUserStore } from '@/stores/user'
import { useDictStore } from '@/stores/dict'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)
const dict = useDictStore()
dict.load('sys_normal_disable')

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, keyword: '', status: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, originCode: '', originName: '', province: '', city: '',
  address: '', contact: '', status: 1, remark: '' })
const rules = {
  originCode: [{ required: true, message: '产地编码必填', trigger: 'blur' }],
  originName: [{ required: true, message: '产地名称必填', trigger: 'blur' }]
}

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageOrigins(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : {
    id: null, originCode: '', originName: '', province: '', city: '',
    address: '', contact: '', status: 1, remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await updateOrigin(form)
    else await createOrigin(form)
    ElMessage.success('保存成功')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除产地「${row.originName}」？`, '提示', { type: 'warning' })
  await deleteOrigin(row.id)
  ElMessage.success('已删除')
  load(1)
}

onMounted(() => load(1))
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
