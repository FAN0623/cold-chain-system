<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">合规检查</div>
        <div class="page-sub">检查单 · 温控自动判定 + 人工确认 · 覆盖入库/出库/运输环节</div>
      </div>
      <el-button v-if="perm('drug:check:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新建检查单
      </el-button>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.batchNo" placeholder="批号" clearable style="width: 180px" @keyup.enter="load(1)" />
      <el-select v-model="query.checkType" placeholder="检查环节" clearable style="width: 130px">
        <el-option label="入库检查" value="STORAGE" />
        <el-option label="出库检查" value="OUT" />
        <el-option label="运输检查" value="TRANSPORT" />
      </el-select>
      <el-select v-model="query.result" placeholder="结果" clearable style="width: 130px">
        <el-option label="待确认" :value="0" />
        <el-option label="合规" :value="1" />
        <el-option label="不合规" :value="2" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="batchNo" label="批号" min-width="130" />
        <el-table-column label="检查环节" width="110">
          <template #default="{ row }">{{ typeText(row.checkType) }}</template>
        </el-table-column>
        <el-table-column label="温控自动判定" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="row.tempPass === 1 ? 'success' : (row.tempPass === 0 ? 'danger' : 'info')" effect="light">
              {{ row.tempPass === 1 ? '通过' : row.tempPass === 0 ? '不通过' : '未判定' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="人工确认" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="resultType(row.result)" effect="light">{{ resultText(row.result) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="items" label="检查项" min-width="200" show-overflow-tooltip />
        <el-table-column prop="checker" label="检查人" width="100" />
        <el-table-column prop="checkTime" label="检查时间" width="170" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('drug:check:confirm') && row.result === 0" link type="primary" @click="confirmForm(row)">确认</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 新建检查单弹窗 -->
    <el-dialog v-model="formVisible" title="新建检查单" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="批次" prop="batchId">
          <el-select v-model="form.batchId" filterable placeholder="选择药品批次" style="width: 100%">
            <el-option v-for="b in batches" :key="b.id" :label="`${b.batchNo} · ${b.drugName}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="检查环节">
          <el-select v-model="form.checkType" style="width: 100%">
            <el-option label="入库检查" value="STORAGE" />
            <el-option label="出库检查" value="OUT" />
            <el-option label="运输检查" value="TRANSPORT" />
          </el-select>
        </el-form-item>
        <el-form-item label="检查项">
          <el-input v-model="form.items" placeholder="如 外观完好;标识清晰;包装密封" />
        </el-form-item>
        <el-form-item label="检查人">
          <el-input v-model="form.checker" placeholder="留空默认当前用户" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交（自动判定温控）</el-button>
      </template>
    </el-dialog>

    <!-- 确认结果弹窗 -->
    <el-dialog v-model="confirmVisible" title="人工确认检查结果" width="440px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="批次">
          <span>{{ confirmRow?.batchNo }}</span>
        </el-form-item>
        <el-form-item label="温控判定">
          <el-tag size="small" :type="confirmRow?.tempPass === 1 ? 'success' : 'danger'" effect="light">
            {{ confirmRow?.tempPass === 1 ? '自动通过' : '自动不通过' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="确认结果">
          <el-radio-group v-model="confirmResult">
            <el-radio :value="1">合规</el-radio>
            <el-radio :value="2">不合规</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="confirmRemark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="confirmVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doConfirm">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageComplianceChecks, createComplianceCheck, confirmComplianceCheck, pageDrugBatches } from '@/api/drug'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const batches = ref([])
const query = reactive({ current: 1, size: 10, batchNo: '', checkType: null, result: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ batchId: null, checkType: 'STORAGE', items: '', checker: '', remark: '' })
const rules = { batchId: [{ required: true, message: '请选择批次', trigger: 'change' }] }

const confirmVisible = ref(false)
const confirmRow = ref(null)
const confirmResult = ref(1)
const confirmRemark = ref('')

const typeText = (t) => ({ STORAGE: '入库检查', OUT: '出库检查', TRANSPORT: '运输检查' }[t] || t)
const resultText = (r) => ({ 0: '待确认', 1: '合规', 2: '不合规' }[r] ?? '—')
const resultType = (r) => ({ 0: 'info', 1: 'success', 2: 'danger' }[r] ?? 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageComplianceChecks(query)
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
  Object.assign(form, { batchId: null, checkType: 'STORAGE', items: '', checker: '', remark: '' })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const res = await createComplianceCheck(form)
    ElMessage.success(`已提交，温控自动判定：${res.data.tempPass === 1 ? '通过' : '不通过'}`)
    formVisible.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

function confirmForm(row) {
  confirmRow.value = row
  confirmResult.value = row.tempPass === 0 ? 2 : 1
  confirmRemark.value = ''
  confirmVisible.value = true
}

async function doConfirm() {
  saving.value = true
  try {
    await confirmComplianceCheck(confirmRow.value.id, { result: confirmResult.value, remark: confirmRemark.value })
    ElMessage.success('确认完成')
    confirmVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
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
