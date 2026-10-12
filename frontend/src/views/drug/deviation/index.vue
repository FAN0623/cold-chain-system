<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">温度偏差管理</div>
        <div class="page-sub">偏差登记 → 影响评估 → 纠正预防措施（CAPA）→ 关闭</div>
      </div>
      <el-button v-if="perm('drug:deviation:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 登记偏差
      </el-button>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
        <el-option v-for="d in dict.getOptions('deviation_status')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
      </el-select>
      <el-select v-model="query.level" placeholder="严重程度" clearable style="width: 130px">
        <el-option v-for="d in dict.getOptions('deviation_level')" :key="d.dictValue" :label="d.dictLabel" :value="d.dictValue" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="happenTime" label="发生时间" width="170" />
        <el-table-column label="关联批次" width="130">
          <template #default="{ row }">{{ row.batchId ? `#${row.batchId}` : '—' }}</template>
        </el-table-column>
        <el-table-column label="实测温度" width="140">
          <template #default="{ row }">
            <span class="temp-range">{{ fmt(row.minTemp) }} ~ {{ fmt(row.maxTemp) }} ℃</span>
          </template>
        </el-table-column>
        <el-table-column prop="durationMin" label="持续(分钟)" width="100" />
        <el-table-column label="严重程度" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="levelType(row.level)" effect="light">{{ dict.getLabel('deviation_level', row.level) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ dict.getLabel('deviation_status', row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="measure" label="纠正措施" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.measure || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('drug:deviation:evaluate') && row.status === 0" link type="primary" @click="evaluateForm(row)">评估</el-button>
            <el-button v-if="perm('drug:deviation:close') && row.status === 1" link type="success" @click="doClose(row)">关闭</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 登记偏差弹窗 -->
    <el-dialog v-model="formVisible" title="登记温度偏差" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="104px">
        <el-form-item label="发生时间" prop="happenTime">
          <el-date-picker v-model="form.happenTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="实测最低(℃)">
          <el-input-number v-model="form.minTemp" :precision="1" :step="0.5" style="width: 100%" />
        </el-form-item>
        <el-form-item label="实测最高(℃)">
          <el-input-number v-model="form.maxTemp" :precision="1" :step="0.5" style="width: 100%" />
        </el-form-item>
        <el-form-item label="持续时长(分)">
          <el-input-number v-model="form.durationMin" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="严重程度">
          <el-select v-model="form.level" style="width: 100%">
            <el-option v-for="d in dict.getOptions('deviation_level')" :key="d.dictValue" :label="d.dictLabel" :value="d.dictValue" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="偏差发生原因初步描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">登记</el-button>
      </template>
    </el-dialog>

    <!-- 评估弹窗 -->
    <el-dialog v-model="evaluateVisible" title="偏差影响评估" width="520px" destroy-on-close>
      <el-form label-width="104px">
        <el-form-item label="偏差记录">
          <span>{{ evaluateRow?.happenTime }} · {{ dict.getLabel('deviation_level', evaluateRow?.level) }}</span>
        </el-form-item>
        <el-form-item label="纠正措施">
          <el-input v-model="evaluateMeasure" type="textarea" :rows="3" placeholder="评估结论与纠正/预防措施" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="evaluateRemark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="evaluateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doEvaluate">提交评估</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageDeviations, createDeviation, evaluateDeviation, closeDeviation } from '@/api/drug'
import { useUserStore } from '@/stores/user'
import { useDictStore } from '@/stores/dict'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)
const dict = useDictStore()
dict.load(['deviation_status', 'deviation_level'])

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, status: null, level: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ happenTime: null, minTemp: undefined, maxTemp: undefined,
  durationMin: 0, level: 'MINOR', remark: '' })
const rules = { happenTime: [{ required: true, message: '发生时间必填', trigger: 'change' }] }

const evaluateVisible = ref(false)
const evaluateRow = ref(null)
const evaluateMeasure = ref('')
const evaluateRemark = ref('')

const fmt = (v) => (v == null ? '—' : Number(v).toFixed(1))
const levelType = (l) => ({ MINOR: 'info', MAJOR: 'warning', CRITICAL: 'danger' }[l] ?? 'info')
const statusType = (s) => ({ 0: 'warning', 1: 'primary', 2: 'success' }[s] ?? 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageDeviations(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openForm() {
  Object.assign(form, { happenTime: null, minTemp: undefined, maxTemp: undefined,
    durationMin: 0, level: 'MINOR', remark: '' })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await createDeviation(form)
    ElMessage.success('已登记，待评估')
    formVisible.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

function evaluateForm(row) {
  evaluateRow.value = row
  evaluateMeasure.value = ''
  evaluateRemark.value = ''
  evaluateVisible.value = true
}

async function doEvaluate() {
  saving.value = true
  try {
    await evaluateDeviation(evaluateRow.value.id, { measure: evaluateMeasure.value, remark: evaluateRemark.value })
    ElMessage.success('评估完成')
    evaluateVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function doClose(row) {
  await ElMessageBox.confirm('确认关闭该偏差记录？', '提示', { type: 'warning' })
  await closeDeviation(row.id)
  ElMessage.success('已关闭')
  load(query.current)
}

onMounted(() => load(1))
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.temp-range { color: var(--brand-primary); font-weight: 600; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
