<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">电子追溯码</div>
        <div class="page-sub">一药一码 · 批量生成 · 扫码可溯源 · 销售核销</div>
      </div>
      <div class="head-actions">
        <el-button v-if="perm('drug:trace:scan')" plain @click="scanVisible = true">
          <el-icon><Search /></el-icon> 扫码查询
        </el-button>
        <el-button v-if="perm('drug:trace:add')" type="primary" @click="openGenerate()">
          <el-icon><Plus /></el-icon> 批量生成
        </el-button>
      </div>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.batchNo" placeholder="批号" clearable style="width: 160px" @keyup.enter="load(1)" />
      <el-input v-model="query.keyword" placeholder="追溯码" clearable style="width: 200px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option v-for="d in dict.getOptions('trace_status')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="code" label="追溯码" min-width="240" show-overflow-tooltip />
        <el-table-column prop="batchNo" label="批号" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ dict.getLabel('trace_status', row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="scanCount" label="扫码次数" width="90" />
        <el-table-column prop="lastScanTime" label="最近扫码" width="170">
          <template #default="{ row }">{{ row.lastScanTime || '—' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('drug:trace:add') && row.status !== 2" link type="warning" @click="consume(row)">核销</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 批量生成弹窗 -->
    <el-dialog v-model="generateVisible" title="批量生成追溯码" width="460px" destroy-on-close>
      <el-form ref="genRef" :model="genForm" :rules="genRules" label-width="96px">
        <el-form-item label="批次" prop="batchId">
          <el-select v-model="genForm.batchId" filterable placeholder="选择药品批次" style="width: 100%">
            <el-option v-for="b in batches" :key="b.id" :label="`${b.batchNo} · ${b.drugName}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="生成数量">
          <el-input-number v-model="genForm.count" :min="1" :max="200" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doGenerate">生成</el-button>
      </template>
    </el-dialog>

    <!-- 扫码查询弹窗 -->
    <el-dialog v-model="scanVisible" title="扫码溯源查询" width="560px" destroy-on-close>
      <div class="scan-input">
        <el-input v-model="scanCode" placeholder="输入或扫描追溯码" size="large" @keyup.enter="doScan" />
        <el-button type="primary" size="large" :loading="scanning" @click="doScan">查询</el-button>
      </div>
      <div v-if="scanResult" class="scan-result">
        <div class="result-title">药品信息</div>
        <div class="result-row"><span class="k">追溯码</span><span class="v">{{ scanResult.code }}</span></div>
        <div class="result-row"><span class="k">批号</span><span class="v">{{ scanResult.batch?.batchNo }}</span></div>
        <div class="result-row"><span class="k">药品</span><span class="v">{{ scanResult.batch?.drugName }}（{{ scanResult.batch?.specification }}）</span></div>
        <div class="result-row"><span class="k">生产厂家</span><span class="v">{{ scanResult.batch?.producer }}</span></div>
        <div class="result-row"><span class="k">有效期至</span><span class="v">{{ scanResult.batch?.expireDate }}</span></div>
        <div class="result-row"><span class="k">要求温区</span><span class="v">{{ fmt(scanResult.batch?.minTemp) }} ~ {{ fmt(scanResult.batch?.maxTemp) }} ℃</span></div>
        <div class="result-row">
          <span class="k">效期状态</span>
          <el-tag size="small" :type="expireType(scanResult.expireState)" effect="light">{{ expireText(scanResult.expireState) }}</el-tag>
        </div>
        <div class="result-row">
          <span class="k">追溯码状态</span>
          <el-tag size="small" :type="statusType(scanResult.codeStatus)" effect="light">{{ dict.getLabel('trace_status', scanResult.codeStatus) }}</el-tag>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { pageTraceCodes, generateTraceCodes, consumeTraceCode, scanTraceCode, pageDrugBatches } from '@/api/drug'
import { useUserStore } from '@/stores/user'
import { useDictStore } from '@/stores/dict'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const batches = ref([])
const query = reactive({ current: 1, size: 10, batchNo: '', keyword: '', status: null })

const generateVisible = ref(false)
const genRef = ref()
const genForm = reactive({ batchId: null, count: 5 })
const genRules = { batchId: [{ required: true, message: '请选择批次', trigger: 'change' }] }

const scanVisible = ref(false)
const scanCode = ref('')
const scanning = ref(false)
const scanResult = ref(null)

const statusType = (s) => ({ 0: 'info', 1: 'success', 2: 'warning', 3: 'danger' }[s] ?? 'info')
const dict = useDictStore()
dict.load('trace_status')
const fmt = (v) => (v == null ? '—' : Number(v).toFixed(1))
const expireType = (s) => ({ 1: 'success', 0: 'warning', '-1': 'danger' }[s] ?? 'info')
const expireText = (s) => ({ 1: '正常', 0: '临期', '-1': '已过期' }[s] ?? '—')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageTraceCodes(query)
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

function openGenerate() {
  Object.assign(genForm, { batchId: null, count: 5 })
  generateVisible.value = true
}

async function doGenerate() {
  await genRef.value.validate()
  saving.value = true
  try {
    const res = await generateTraceCodes(genForm.batchId, genForm.count)
    ElMessage.success(`已生成 ${res.data} 个追溯码`)
    generateVisible.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

async function doScan() {
  if (!scanCode.value.trim()) return
  scanning.value = true
  try {
    const res = await scanTraceCode(scanCode.value.trim())
    scanResult.value = res.data
  } finally {
    scanning.value = false
  }
}

async function consume(row) {
  await ElMessageBox.confirm(`确认核销追溯码「${row.code}」？`, '提示', { type: 'warning' })
  await consumeTraceCode(row.id)
  ElMessage.success('已核销')
  load(query.current)
}

onMounted(() => {
  load(1)
  loadBatches()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.head-actions { display: flex; gap: 10px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.scan-input { display: flex; gap: 10px; margin-bottom: 18px; }
.scan-result {
  border-top: 1px dashed var(--border-soft);
  padding-top: 14px;
}
.result-title { font-size: 14px; font-weight: 600; color: var(--text-main); margin-bottom: 10px; }
.result-row { display: flex; align-items: center; padding: 6px 0; font-size: 13px; }
.k { width: 90px; color: var(--text-sub); flex-shrink: 0; }
.v { color: var(--text-main); }
</style>
