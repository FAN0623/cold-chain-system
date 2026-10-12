<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">超温预警</div>
        <div class="page-sub">规则引擎自动判定 · 超温持续达阈值生成预警 · 处置全留痕</div>
      </div>
      <div class="head-actions">
        <el-radio-group v-model="tab" size="default">
          <el-radio-button value="list">预警记录</el-radio-button>
          <el-radio-button value="rules">预警规则</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- ========== 预警记录 ========== -->
    <template v-if="tab === 'list'">
      <el-card shadow="never" class="toolbar">
        <el-select v-model="query.status" placeholder="处置状态" clearable style="width: 140px">
          <el-option v-for="d in dict.getOptions('warning_status')" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <span class="toolbar-tip">预警由引擎自动生成，平均每 20s 判定一轮</span>
      </el-card>

      <el-card shadow="never">
        <el-table :data="rows" stripe>
          <el-table-column prop="deviceCode" label="设备" min-width="120" />
          <el-table-column label="温度" width="100">
            <template #default="{ row }">
              <span :class="{ 'over-text': row.status === 0 }">{{ row.tempValue ?? '—' }} ℃</span>
            </template>
          </el-table-column>
          <el-table-column label="等级" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="levelType(row.level)" effect="dark">{{ dict.getLabel('warning_level', row.level) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="持续时长" width="110">
            <template #default="{ row }">{{ row.durationSec ?? '—' }} s</template>
          </el-table-column>
          <el-table-column prop="startTime" label="开始时间" min-width="160">
            <template #default="{ row }">{{ fmtTime(row.startTime) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="warnStatusType(row.status)" effect="light">
                {{ dict.getLabel('warning_status', row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="handleName" label="处置人" width="90" show-overflow-tooltip />
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 0 || row.status === 1" v-permission="'warning:handle'"
                link type="primary" @click="openHandle(row)">处置</el-button>
              <el-button link @click="openLogs(row)">日志</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="pager">
          <el-pagination background layout="total, prev, pager, next" :total="total"
            :current-page="query.current" :page-size="query.size" @current-change="load" />
        </div>
      </el-card>

      <!-- 处置弹窗 -->
      <el-dialog v-model="handleVisible" :title="`处置预警 #${current?.id}`" width="480px" destroy-on-close>
        <el-form label-width="80px">
          <el-form-item label="处置动作">
            <el-radio-group v-model="handleForm.action">
              <el-radio value="CLOSE">关闭（已处理）</el-radio>
              <el-radio value="MARK_FALSE">误报</el-radio>
              <el-radio value="ESCALATE">升级</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="处置说明">
            <el-input v-model="handleForm.remark" type="textarea" :rows="3"
              placeholder="如：已通知随车司机调整温控档位并复核" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="handleVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submitHandle">提交</el-button>
        </template>
      </el-dialog>

      <!-- 日志弹窗 -->
      <el-dialog v-model="logVisible" title="处置日志" width="520px">
        <el-timeline>
          <el-timeline-item v-for="(log, i) in logs" :key="i" :timestamp="fmtTime(log.createTime)">
            <b>{{ actionText(log.action) }}</b> · {{ log.handlerName }}
            <div v-if="log.remark" class="log-remark">{{ log.remark }}</div>
          </el-timeline-item>
        </el-timeline>
      </el-dialog>
    </template>

    <!-- ========== 预警规则 ========== -->
    <template v-else>
      <el-card shadow="never" class="toolbar">
        <span class="toolbar-tip">解析优先级：设备级规则 &gt; 品类全局规则 &gt; 品类默认（温区 + durationSec/level）</span>
        <el-button v-permission="'warning:rule'" type="primary" @click="openRule()">新增规则</el-button>
      </el-card>
      <el-card shadow="never">
        <el-table :data="rules" stripe>
          <el-table-column prop="deviceId" label="适用范围" width="150">
            <template #default="{ row }">
              {{ row.deviceId ? `设备 #${row.deviceId}` : '品类全局' }}
            </template>
          </el-table-column>
          <el-table-column label="温区" width="160">
            <template #default="{ row }">{{ row.minTemp ?? '—' }} ~ {{ row.maxTemp ?? '—' }} ℃</template>
          </el-table-column>
          <el-table-column prop="durationSec" label="持续阈值(s)" width="110" />
          <el-table-column label="等级" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="levelType(row.level)" effect="dark">{{ dict.getLabel('warning_level', row.level) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="notifyChannels" label="通知渠道" min-width="140" show-overflow-tooltip />
          <el-table-column label="启用" width="80">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                {{ row.status === 1 ? '是' : '否' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button v-permission="'warning:rule'" link type="primary" @click="openRule(row)">编辑</el-button>
              <el-button v-permission="'warning:rule'" link type="danger" @click="removeRule(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-dialog v-model="ruleVisible" :title="ruleForm.id ? '编辑规则' : '新增规则'" width="500px" destroy-on-close>
        <el-form label-width="100px">
          <el-form-item label="设备范围">
            <el-input-number v-model="ruleForm.deviceId" :min="0" :precision="0" placeholder="留空 = 品类全局" style="width: 100%" />
          </el-form-item>
          <el-form-item label="温区下限(℃)">
            <el-input-number v-model="ruleForm.minTemp" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="温区上限(℃)">
            <el-input-number v-model="ruleForm.maxTemp" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="持续阈值(s)">
            <el-input-number v-model="ruleForm.durationSec" :min="10" :step="10" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预警等级">
            <el-select v-model="ruleForm.level" style="width: 100%">
              <el-option v-for="d in dict.getOptions('warning_level')" :key="d.dictValue" :label="`${d.dictValue} ${d.dictLabel}`" :value="d.dictValue" />
            </el-select>
          </el-form-item>
          <el-form-item label="通知渠道">
            <el-input v-model="ruleForm.notifyChannels" placeholder="SMS,APP,EMAIL 逗号分隔" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="ruleVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="saveRule">保存</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageWarnings, getWarningLogs, handleWarning,
  pageWarningRules, createWarningRule, updateWarningRule, deleteWarningRule
} from '@/api/base'
import { useDictStore } from '@/stores/dict'

const route = useRoute()
const categoryCode = route.meta.categoryCode
const dict = useDictStore()
dict.load(['warning_status', 'warning_level'])

const tab = ref('list')
const loading = ref(false)
const saving = ref(false)

// 预警记录
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, categoryCode, status: null })

// 处置
const handleVisible = ref(false)
const current = ref(null)
const handleForm = reactive({ action: 'CLOSE', remark: '' })
const logVisible = ref(false)
const logs = ref([])

// 规则
const rules = ref([])
const ruleVisible = ref(false)
const ruleForm = reactive({ id: null, deviceId: undefined, minTemp: undefined, maxTemp: undefined,
  durationSec: 60, level: 'HIGH', notifyChannels: 'APP', status: 1 })

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 19) : '—')
const levelType = (l) => ({ CRITICAL: 'danger', HIGH: 'warning', WARNING: 'primary' }[l] || 'info')
const warnStatusType = (s) => ({ 0: 'danger', 1: 'warning', 2: 'success', 3: 'info' }[s] || 'info')
const actionText = (a) => ({ CLOSE: '关闭', MARK_FALSE: '误报', ESCALATE: '升级', RECOVER: '自动恢复' }[a] || a)

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageWarnings(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openHandle(row) {
  current.value = row
  handleForm.action = 'CLOSE'
  handleForm.remark = ''
  handleVisible.value = true
}

async function submitHandle() {
  saving.value = true
  try {
    await handleWarning(current.value.id, handleForm.action, handleForm.remark)
    ElMessage.success('处置已提交')
    handleVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function openLogs(row) {
  const res = await getWarningLogs(row.id)
  logs.value = res.data
  logVisible.value = true
}

async function loadRules() {
  const res = await pageWarningRules({ current: 1, size: 100, categoryCode })
  rules.value = res.data.records
}

function openRule(row) {
  Object.assign(ruleForm, row ? { ...row } : {
    id: null, deviceId: undefined, minTemp: undefined, maxTemp: undefined,
    durationSec: 60, level: 'HIGH', notifyChannels: 'APP', status: 1
  })
  ruleVisible.value = true
}

async function saveRule() {
  saving.value = true
  try {
    ruleForm.categoryCode = categoryCode
    if (ruleForm.id) await updateWarningRule(ruleForm)
    else await createWarningRule(ruleForm)
    ElMessage.success('保存成功')
    ruleVisible.value = false
    loadRules()
  } finally {
    saving.value = false
  }
}

async function removeRule(row) {
  await ElMessageBox.confirm(`确认删除规则 #${row.id}？`, '提示', { type: 'warning' })
  await deleteWarningRule(row.id)
  ElMessage.success('已删除')
  loadRules()
}

onMounted(() => {
  load(1)
  loadRules()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.toolbar-tip { color: var(--text-sub); font-size: 12px; margin-right: auto; }
.over-text { color: #e06c75; font-weight: 700; }
.log-remark { color: var(--text-sub); font-size: 12px; margin-top: 2px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
