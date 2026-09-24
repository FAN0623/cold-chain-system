<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">药品批次管理</div>
        <div class="page-sub">批次台账 · 效期临期/过期标红 · 存放环境温控摘要</div>
      </div>
      <el-button v-if="perm('drug:batch:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新增批次
      </el-button>
    </div>

    <!-- 存放环境温控摘要 -->
    <div class="summary-row">
      <div class="summary-item">
        <span class="summary-label">样本数</span>
        <span class="summary-value">{{ summary.sampleCount ?? '-' }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">平均温度</span>
        <span class="summary-value">{{ fmt(summary.avgTemp) }} ℃</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">最低 / 最高</span>
        <span class="summary-value">{{ fmt(summary.minTemp) }} / {{ fmt(summary.maxTemp) }} ℃</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">超温次数</span>
        <span class="summary-value" :class="{ warn: summary.overCount > 0 }">{{ summary.overCount }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">环境判定</span>
        <el-tag size="small" :type="summary.tempOk === 1 ? 'success' : 'danger'" effect="light">
          {{ summary.tempOk === 1 ? '达标' : '超标' }}
        </el-tag>
      </div>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="批号 / 药品名称" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
        <el-option label="在库" :value="0" />
        <el-option label="已发货" :value="1" />
        <el-option label="已售罄" :value="2" />
        <el-option label="已过期" :value="3" />
        <el-option label="已销毁" :value="4" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="batchNo" label="批号" min-width="130" />
        <el-table-column prop="drugName" label="药品名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="specification" label="规格" width="120" />
        <el-table-column prop="producer" label="生产厂家" min-width="140" show-overflow-tooltip />
        <el-table-column label="效期" width="170">
          <template #default="{ row }">
            <el-tag size="small" :type="expireType(row)" effect="light">{{ expireText(row) }}</el-tag>
            <div class="expire-date">{{ fmtDate(row.expireDate) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="要求温区" width="130">
          <template #default="{ row }">
            <span class="temp-range">{{ fmt(row.minTemp) }} ~ {{ fmt(row.maxTemp) }} ℃</span>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="90">
          <template #default="{ row }">{{ row.quantity }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="storageLocation" label="存放位置" min-width="120" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('drug:batch:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="perm('drug:batch:add')" link type="success" @click="openTrace(row)">生成追溯码</el-button>
            <el-button v-if="perm('drug:batch:delete')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 批次表单弹窗 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑批次' : '新增批次'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="批号" prop="batchNo">
          <el-input v-model="form.batchNo" placeholder="如 DR20260901" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="药品名称" prop="drugName">
          <el-input v-model="form.drugName" placeholder="如 重组人胰岛素注射液" />
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="form.specification" placeholder="如 3ml:300IU" />
        </el-form-item>
        <el-form-item label="生产厂家">
          <el-input v-model="form.producer" />
        </el-form-item>
        <el-form-item label="生产日期">
          <el-date-picker v-model="form.produceDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="有效期至">
          <el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="要求温区(℃)">
          <div class="temp-inputs">
            <el-input-number v-model="form.minTemp" :precision="1" :step="1" controls-position="right" style="width: 140px" />
            <span class="tilde">~</span>
            <el-input-number v-model="form.maxTemp" :precision="1" :step="1" controls-position="right" style="width: 140px" />
          </div>
        </el-form-item>
        <el-form-item label="数量">
          <div class="temp-inputs">
            <el-input-number v-model="form.quantity" :min="0" style="width: 140px" />
            <el-input v-model="form.unit" placeholder="盒/支" style="width: 90px; margin-left: 10px" />
          </div>
        </el-form-item>
        <el-form-item label="存放位置">
          <el-input v-model="form.storageLocation" placeholder="如 冷库A-01" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="在库" :value="0" />
            <el-option label="已发货" :value="1" />
            <el-option label="已售罄" :value="2" />
            <el-option label="已过期" :value="3" />
            <el-option label="已销毁" :value="4" />
          </el-select>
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

    <!-- 生成追溯码弹窗 -->
    <el-dialog v-model="traceVisible" title="生成电子追溯码" width="420px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="批次">
          <span>{{ traceBatch?.batchNo }} · {{ traceBatch?.drugName }}</span>
        </el-form-item>
        <el-form-item label="生成数量">
          <el-input-number v-model="traceCount" :min="1" :max="200" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="traceVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="doGenerate">生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  pageDrugBatches, createDrugBatch, updateDrugBatch, deleteDrugBatch,
  getBatchTempSummary, generateTraceCodes
} from '@/api/drug'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()
const categoryCode = route.meta.categoryCode || 'drug'
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const summary = reactive({})
const query = reactive({ current: 1, size: 10, keyword: '', status: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, batchNo: '', drugName: '', specification: '', producer: '',
  produceDate: null, expireDate: null, minTemp: undefined, maxTemp: undefined,
  quantity: 0, unit: '盒', storageLocation: '', status: 0, remark: '' })
const rules = {
  batchNo: [{ required: true, message: '批号必填', trigger: 'blur' }],
  drugName: [{ required: true, message: '药品名称必填', trigger: 'blur' }]
}

const traceVisible = ref(false)
const traceBatch = ref(null)
const traceCount = ref(5)
const generating = ref(false)

const fmt = (v) => (v == null ? '—' : Number(v).toFixed(1))
const fmtDate = (d) => d || '—'
const statusText = (s) => ({ 0: '在库', 1: '已发货', 2: '已售罄', 3: '已过期', 4: '已销毁' }[s] ?? s)
const statusType = (s) => ({ 0: 'primary', 1: 'warning', 2: 'success', 3: 'danger', 4: 'info' }[s] ?? 'info')

// 效期状态：正常 / 临期(90天内) / 已过期
function expireState(row) {
  if (!row.expireDate) return 1
  const today = new Date()
  const expire = new Date(row.expireDate)
  if (expire < today) return -1
  const soon = new Date(today.getTime() + 90 * 24 * 3600 * 1000)
  return expire < soon ? 0 : 1
}
const expireType = (row) => ({ 1: 'success', 0: 'warning', '-1': 'danger' }[expireState(row)] ?? 'info')
const expireText = (row) => ({ 1: '正常', 0: '临期', '-1': '已过期' }[expireState(row)] ?? '—')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageDrugBatches({ ...query, categoryCode })
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  try {
    const res = await getBatchTempSummary(categoryCode)
    Object.assign(summary, res.data)
  } catch { /* 忽略 */ }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : {
    id: null, batchNo: '', drugName: '', specification: '', producer: '',
    produceDate: null, expireDate: null, minTemp: undefined, maxTemp: undefined,
    quantity: 0, unit: '盒', storageLocation: '', status: 0, remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await updateDrugBatch(form)
    else await createDrugBatch(form)
    ElMessage.success('保存成功')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

function openTrace(row) {
  traceBatch.value = row
  traceCount.value = 5
  traceVisible.value = true
}

async function doGenerate() {
  generating.value = true
  try {
    await generateTraceCodes(traceBatch.value.id, traceCount.value)
    ElMessage.success(`已为批次 ${traceBatch.value.batchNo} 生成 ${traceCount.value} 个追溯码`)
    traceVisible.value = false
  } finally {
    generating.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除批次「${row.batchNo}」？`, '提示', { type: 'warning' })
  await deleteDrugBatch(row.id)
  ElMessage.success('已删除')
  load(1)
}

onMounted(() => {
  load(1)
  loadSummary()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }

/* 环境温控摘要 */
.summary-row {
  display: flex;
  gap: 14px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.summary-item {
  flex: 1;
  min-width: 120px;
  padding: 14px 18px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.35);
  border: 1px solid rgba(223, 234, 243, 0.6);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.summary-label { font-size: 12px; color: var(--text-sub); }
.summary-value { font-size: 18px; font-weight: 700; color: var(--text-main); }
.summary-value.warn { color: var(--el-color-danger); }

.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.temp-range { color: var(--brand-primary); font-weight: 600; }
.expire-date { font-size: 11px; color: var(--text-faint); margin-top: 2px; }
.temp-inputs { display: flex; align-items: center; gap: 4px; }
.tilde { color: var(--text-faint); margin: 0 6px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
