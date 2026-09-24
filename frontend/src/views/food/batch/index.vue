<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">食品批次与追溯链</div>
        <div class="page-sub">批次台账 · 追溯链组装（产地→节点）· 断链自动检查</div>
      </div>
      <el-button v-if="perm('food:batch:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新增批次
      </el-button>
    </div>

    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="批次号 / 食品名称" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option label="待流通" :value="0" />
        <el-option label="流通中" :value="1" />
        <el-option label="已售罄" :value="2" />
        <el-option label="已下架" :value="3" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="batchNo" label="批次号/溯源码" min-width="150" />
        <el-table-column prop="foodName" label="食品名称" min-width="140" />
        <el-table-column prop="specification" label="规格" width="110" />
        <el-table-column prop="producer" label="生产商" min-width="130" show-overflow-tooltip />
        <el-table-column label="生产日期" width="110">
          <template #default="{ row }">{{ row.produceDate || '—' }}</template>
        </el-table-column>
        <el-table-column label="有效期至" width="110">
          <template #default="{ row }">{{ row.expireDate || '—' }}</template>
        </el-table-column>
        <el-table-column label="数量" width="100">
          <template #default="{ row }">{{ row.quantity }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('food:batch:list')" link type="success" @click="openTrace(row)">追溯链</el-button>
            <el-button v-if="perm('food:batch:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="perm('food:batch:delete')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 批次表单 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑批次' : '新增批次'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="批次号" prop="batchNo">
          <el-input v-model="form.batchNo" placeholder="如 FB2026090101（消费者扫码用）" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="食品名称" prop="foodName">
          <el-input v-model="form.foodName" />
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="form.specification" />
        </el-form-item>
        <el-form-item label="生产商">
          <el-input v-model="form.producer" />
        </el-form-item>
        <el-form-item label="关联产地">
          <el-select v-model="form.originId" clearable placeholder="选择产地（追溯链起点）" style="width: 100%">
            <el-option v-for="o in origins" :key="o.id" :label="`${o.originName}（${o.originCode}）`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="生产日期">
          <el-date-picker v-model="form.produceDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="有效期至">
          <el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="数量">
          <div style="display:flex;gap:8px">
            <el-input-number v-model="form.quantity" :min="0" style="flex:1" />
            <el-input v-model="form.unit" placeholder="箱/盒" style="width: 100px" />
          </div>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="待流通" :value="0" />
            <el-option label="流通中" :value="1" />
            <el-option label="已售罄" :value="2" />
            <el-option label="已下架" :value="3" />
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

    <!-- 追溯链弹窗 -->
    <el-dialog v-model="traceVisible" title="食品追溯链" width="640px" destroy-on-close>
      <div v-if="traceData" class="trace-body">
        <div class="trace-food">
          <div class="tf-name">{{ traceData.batch?.foodName }}</div>
          <div class="tf-meta">批次号 {{ traceData.batch?.batchNo }} · {{ traceData.batch?.producer }} · 效期至 {{ traceData.batch?.expireDate }}</div>
        </div>
        <el-alert v-if="traceData.broken" type="warning" :closable="false" show-icon
          :title="`追溯链断链：${traceData.broken}`" class="broken-alert" />
        <el-alert v-else type="success" :closable="false" show-icon title="追溯链完整：产地 → 全链路节点可追溯" class="broken-alert" />
        <!-- 步骤条：产地 + 节点 -->
        <el-steps direction="vertical" :active="traceData.nodes?.length + (traceData.origin ? 1 : 0)" class="trace-steps">
          <el-step v-if="traceData.origin" title="产地" :description="`${traceData.origin.originName} · ${traceData.origin.province}${traceData.origin.city || ''}`" status="success" />
          <el-step v-for="(n, i) in traceData.nodes" :key="n.id" :title="n.nodeName"
            :description="`${typeText(n.nodeType)} · ${n.address || ''}${n.status === 0 ? '（已停用）' : ''}`"
            :status="n.status === 1 ? 'success' : 'error'" />
        </el-steps>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageFoodBatches, createFoodBatch, updateFoodBatch, deleteFoodBatch, traceFoodChain, pageOrigins } from '@/api/food'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const origins = ref([])
const query = reactive({ current: 1, size: 10, keyword: '', status: null })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, batchNo: '', foodName: '', specification: '', producer: '',
  originId: null, produceDate: null, expireDate: null, quantity: 0, unit: '箱', status: 1, remark: '' })
const rules = {
  batchNo: [{ required: true, message: '批次号必填', trigger: 'blur' }],
  foodName: [{ required: true, message: '食品名称必填', trigger: 'blur' }]
}

const traceVisible = ref(false)
const traceData = ref(null)

const statusText = (s) => ({ 0: '待流通', 1: '流通中', 2: '已售罄', 3: '已下架' }[s] ?? s)
const statusType = (s) => ({ 0: 'info', 1: 'success', 2: 'warning', 3: 'danger' }[s] ?? 'info')
const typeText = (t) => ({ ORIGIN: '产地', COLD_STORAGE: '冷库', TRANSIT: '中转', TERMINAL: '终端' }[t] || t)

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageFoodBatches(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function loadOrigins() {
  const res = await pageOrigins({ current: 1, size: 100 })
  origins.value = res.data.records
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : {
    id: null, batchNo: '', foodName: '', specification: '', producer: '',
    originId: null, produceDate: null, expireDate: null, quantity: 0, unit: '箱', status: 1, remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await updateFoodBatch(form)
    else await createFoodBatch(form)
    ElMessage.success('保存成功')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function openTrace(row) {
  const res = await traceFoodChain(row.batchNo)
  traceData.value = res.data
  traceVisible.value = true
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除批次「${row.batchNo}」？`, '提示', { type: 'warning' })
  await deleteFoodBatch(row.id)
  ElMessage.success('已删除')
  load(1)
}

onMounted(() => {
  load(1)
  loadOrigins()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.trace-food { margin-bottom: 14px; }
.tf-name { font-size: 17px; font-weight: 700; color: var(--text-main); }
.tf-meta { margin-top: 4px; font-size: 12px; color: var(--text-sub); }
.broken-alert { margin-bottom: 14px; }
.trace-steps { margin-top: 4px; }
</style>
