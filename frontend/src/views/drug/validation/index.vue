<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">冷链验证报告</div>
        <div class="page-sub">温度/设备/运输验证 · 编制 → 质量负责人审批 → 生效</div>
      </div>
      <el-button v-if="perm('drug:validation:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新建报告
      </el-button>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="报告编号 / 验证范围" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.reportType" placeholder="验证类型" clearable style="width: 150px">
        <el-option label="温度验证" value="TEMPERATURE" />
        <el-option label="设备验证" value="DEVICE" />
        <el-option label="运输验证" value="TRANSPORT" />
      </el-select>
      <el-select v-model="query.auditStatus" placeholder="审批状态" clearable style="width: 130px">
        <el-option label="待审批" :value="0" />
        <el-option label="已批准" :value="1" />
        <el-option label="已驳回" :value="2" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="reportNo" label="报告编号" min-width="150" />
        <el-table-column label="验证类型" width="110">
          <template #default="{ row }">{{ typeText(row.reportType) }}</template>
        </el-table-column>
        <el-table-column prop="scopeDesc" label="验证范围" min-width="200" show-overflow-tooltip />
        <el-table-column label="验证结论" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="conclusionType(row.conclusion)" effect="light">{{ conclusionText(row.conclusion) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审批状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="auditType(row.auditStatus)" effect="light">{{ auditText(row.auditStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="approver" label="审批人" width="100">
          <template #default="{ row }">{{ row.approver || '—' }}</template>
        </el-table-column>
        <el-table-column prop="approveTime" label="审批时间" width="170">
          <template #default="{ row }">{{ row.approveTime || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <template v-if="perm('drug:validation:approve') && row.auditStatus !== 1">
              <el-button link type="success" @click="doApprove(row, 1)">批准</el-button>
              <el-button link type="danger" @click="doApprove(row, 0)">驳回</el-button>
            </template>
            <el-button v-if="perm('drug:validation:delete')" link type="info" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 新建报告弹窗 -->
    <el-dialog v-model="formVisible" :title="'新建验证报告'" width="580px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="验证类型" prop="reportType">
          <el-select v-model="form.reportType" style="width: 100%">
            <el-option label="温度验证" value="TEMPERATURE" />
            <el-option label="设备验证" value="DEVICE" />
            <el-option label="运输验证" value="TRANSPORT" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联批次">
          <el-select v-model="form.batchId" filterable clearable placeholder="可选" style="width: 100%">
            <el-option v-for="b in batches" :key="b.id" :label="`${b.batchNo} · ${b.drugName}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="验证范围" prop="scopeDesc">
          <el-input v-model="form.scopeDesc" placeholder="如 冷库A区2~8℃温度验证" />
        </el-form-item>
        <el-form-item label="验证内容">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="验证方法、数据与结论描述" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交（待审批）</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  pageValidationReports, createValidationReport, approveValidationReport, deleteValidationReport, pageDrugBatches
} from '@/api/drug'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const batches = ref([])
const query = reactive({ current: 1, size: 10, keyword: '', reportType: null, auditStatus: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ reportType: 'TEMPERATURE', batchId: null, scopeDesc: '', content: '', remark: '' })
const rules = { scopeDesc: [{ required: true, message: '验证范围必填', trigger: 'blur' }] }

const typeText = (t) => ({ TEMPERATURE: '温度验证', DEVICE: '设备验证', TRANSPORT: '运输验证' }[t] || t)
const conclusionText = (c) => ({ PENDING: '待定', QUALIFIED: '合格', UNQUALIFIED: '不合格' }[c] ?? c)
const conclusionType = (c) => ({ PENDING: 'info', QUALIFIED: 'success', UNQUALIFIED: 'danger' }[c] ?? 'info')
const auditText = (s) => ({ 0: '待审批', 1: '已批准', 2: '已驳回' }[s] ?? s)
const auditType = (s) => ({ 0: 'warning', 1: 'success', 2: 'danger' }[s] ?? 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageValidationReports(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function loadBatches() {
  const res = await pageDrugBatches({ current: 1, size: 100, categoryCode: 'drug' })
  batches.value = res.data.records
}

function openForm() {
  Object.assign(form, { reportType: 'TEMPERATURE', batchId: null, scopeDesc: '', content: '', remark: '' })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await createValidationReport(form)
    ElMessage.success('已提交，等待审批')
    formVisible.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

async function doApprove(row, pass) {
  const action = pass === 1 ? '批准' : '驳回'
  await ElMessageBox.confirm(`确认${action}报告「${row.reportNo}」？`, '提示', { type: 'warning' })
  await approveValidationReport(row.id, { pass, remark: '' })
  ElMessage.success(`已${action}`)
  load(query.current)
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除报告「${row.reportNo}」？`, '提示', { type: 'warning' })
  await deleteValidationReport(row.id)
  ElMessage.success('已删除')
  load(1)
}

onMounted(() => {
  load(1)
  loadBatches()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
