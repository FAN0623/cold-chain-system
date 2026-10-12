<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">零售终端</div>
        <div class="page-sub">销售终端台账 · 提交接入申请 → 审批通过 → 启用</div>
      </div>
      <el-button v-if="perm('food:terminal:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新增终端
      </el-button>
    </div>

    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="终端名称 / 编码" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.auditStatus" placeholder="接入状态" clearable style="width: 140px">
        <el-option v-for="d in dict.getOptions('terminal_audit_status')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="terminalCode" label="终端编码" width="120" />
        <el-table-column prop="terminalName" label="终端名称" min-width="150" />
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column label="接入状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="auditType(row.auditStatus)" effect="light">{{ dict.getLabel('terminal_audit_status', row.auditStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="plain">
              {{ dict.getLabel('sys_normal_disable', row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <template v-if="perm('food:terminal:audit') && row.auditStatus === 0">
              <el-button link type="success" @click="doAudit(row, 1)">通过</el-button>
              <el-button link type="danger" @click="doAudit(row, 0)">驳回</el-button>
            </template>
            <el-button v-if="perm('food:terminal:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="perm('food:terminal:delete')" link type="info" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑终端' : '新增终端'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="终端编码" prop="terminalCode">
          <el-input v-model="form.terminalCode" placeholder="如 TM003" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="终端名称" prop="terminalName">
          <el-input v-model="form.terminalName" placeholder="如 盒马鲜生XX店" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contact" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="提交后将进入接入审批流程" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存并提交接入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageTerminals, createTerminal, updateTerminal, auditTerminal, deleteTerminal } from '@/api/food'
import { useUserStore } from '@/stores/user'
import { useDictStore } from '@/stores/dict'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)
const dict = useDictStore()
dict.load(['terminal_audit_status', 'sys_normal_disable'])

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, keyword: '', auditStatus: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, terminalCode: '', terminalName: '', address: '', contact: '', remark: '' })
const rules = {
  terminalCode: [{ required: true, message: '终端编码必填', trigger: 'blur' }],
  terminalName: [{ required: true, message: '终端名称必填', trigger: 'blur' }]
}

const auditType = (s) => ({ 0: 'warning', 1: 'success', 2: 'danger' }[s] ?? 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageTerminals(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : {
    id: null, terminalCode: '', terminalName: '', address: '', contact: '', remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await updateTerminal(form)
    else await createTerminal(form)
    ElMessage.success('保存成功，已提交接入申请')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function doAudit(row, pass) {
  const action = pass === 1 ? '通过' : '驳回'
  await ElMessageBox.confirm(`确认${action}终端「${row.terminalName}」的接入申请？`, '提示', { type: 'warning' })
  await auditTerminal(row.id, { pass, remark: '' })
  ElMessage.success(`已${action}`)
  load(query.current)
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除终端「${row.terminalName}」？`, '提示', { type: 'warning' })
  await deleteTerminal(row.id)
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
