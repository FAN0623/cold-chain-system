<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">运输调度</div>
        <div class="page-sub">待调度 → 待发运 → 运输中 → 完成/异常 · 司机仅见本人运单</div>
      </div>
      <el-button v-permission="'order:add'" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新建运单
      </el-button>
    </div>

    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="运单号 / 货品" clearable style="width: 200px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
        <el-option label="待调度" :value="0" />
        <el-option label="待发运" :value="1" />
        <el-option label="运输中" :value="2" />
        <el-option label="已完成" :value="3" />
        <el-option label="异常" :value="4" />
      </el-select>
      <el-switch v-if="isDriver" v-model="query.driverOnly" active-text="仅看我的运单" />
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="orderNo" label="运单号" min-width="170" />
        <el-table-column prop="goodsName" label="货品" min-width="120" show-overflow-tooltip />
        <el-table-column prop="goodsQty" label="数量" width="80" />
        <el-table-column label="温区" width="120">
          <template #default="{ row }">{{ row.minTemp ?? '—' }} ~ {{ row.maxTemp ?? '—' }} ℃</template>
        </el-table-column>
        <el-table-column prop="driverName" label="司机" width="90" show-overflow-tooltip />
        <el-table-column prop="vehicleNo" label="车辆" width="100" show-overflow-tooltip />
        <el-table-column label="温度达标" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.tempOk === 1 ? 'success' : 'danger'" effect="plain">
              {{ row.tempOk === 1 ? '达标' : row.tempOk === 0 ? '异常' : '—' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0 && perm('order:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="row.status === 0 && perm('order:dispatch')" link type="warning" @click="openDispatch(row)">调度</el-button>
            <el-button v-if="row.status === 1 && perm('order:start')" link type="success" @click="start(row)">发运</el-button>
            <el-button v-if="row.status === 2 && perm('order:complete')" link type="success" @click="complete(row)">完成</el-button>
            <el-button v-if="row.status === 2 && perm('order:complete')" link type="danger" @click="openAbnormal(row)">异常</el-button>
            <el-button v-if="row.status === 0 && perm('order:edit')" link type="danger" @click="remove(row)">删除</el-button>
            <el-button link @click="openTrack(row)">轨迹</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 新建/编辑 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑运单' : '新建运单'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="货品名称" prop="goodsName">
          <el-input v-model="form.goodsName" placeholder="如 鲜冻牛肉" />
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="form.goodsQty" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="温区下限(℃)">
          <el-input-number v-model="form.minTemp" :precision="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="温区上限(℃)">
          <el-input-number v-model="form.maxTemp" :precision="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="起点">
          <div class="coord-row">
            <el-input v-model="form.source" placeholder="起运地" />
            <el-input-number v-model="form.sourceLng" :precision="6" :step="0.01" placeholder="经度" controls-position="right" />
            <el-input-number v-model="form.sourceLat" :precision="6" :step="0.01" placeholder="纬度" controls-position="right" />
          </div>
        </el-form-item>
        <el-form-item label="终点">
          <div class="coord-row">
            <el-input v-model="form.destination" placeholder="目的地" />
            <el-input-number v-model="form.destLng" :precision="6" :step="0.01" placeholder="经度" controls-position="right" />
            <el-input-number v-model="form.destLat" :precision="6" :step="0.01" placeholder="纬度" controls-position="right" />
          </div>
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

    <!-- 调度 -->
    <el-dialog v-model="dispatchVisible" :title="`调度指派 · ${current?.orderNo}`" width="520px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="司机ID">
          <el-input-number v-model="dispatchForm.driverId" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="司机姓名">
          <el-input v-model="dispatchForm.driverName" placeholder="如 张师傅" />
        </el-form-item>
        <el-form-item label="车牌号">
          <el-input v-model="dispatchForm.vehicleNo" placeholder="如 京A12345" />
        </el-form-item>
        <el-form-item label="温控设备ID">
          <el-input-number v-model="dispatchForm.deviceId" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="计划发运">
          <el-date-picker v-model="dispatchForm.planStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="计划到达">
          <el-date-picker v-model="dispatchForm.planEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dispatchVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitDispatch">确认指派</el-button>
      </template>
    </el-dialog>

    <!-- 异常 -->
    <el-dialog v-model="abnormalVisible" :title="`标记异常 · ${current?.orderNo}`" width="460px" destroy-on-close>
      <el-input v-model="abnormalForm.remark" type="textarea" :rows="3" placeholder="异常原因（如持续超温无法处置）" />
      <template #footer>
        <el-button @click="abnormalVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="submitAbnormal">确认异常</el-button>
      </template>
    </el-dialog>

    <!-- 轨迹 -->
    <el-dialog v-model="trackVisible" :title="`运输轨迹 · ${current?.orderNo}`" width="720px">
      <div class="track-summary" v-if="trackPoints.length">
        共 {{ trackPoints.length }} 个轨迹点 · 起点 {{ current?.source || '—' }} → 终点 {{ current?.destination || '—' }}
      </div>
      <div ref="trackChart" class="track-chart" v-loading="trackLoading"></div>
      <el-empty v-if="!trackLoading && trackPoints.length === 0" description="暂无轨迹数据（发运后每 30s 生成一点）" />
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { useUserStore } from '@/stores/user'
import {
  pageOrders, createOrder, updateOrder, deleteOrder,
  dispatchOrder, startOrder, completeOrder, abnormalOrder, getOrderTrack
} from '@/api/base'

const route = useRoute()
const userStore = useUserStore()
const categoryCode = route.meta.categoryCode
const perm = (p) => userStore.perms.includes(p)
// 司机角色：仅本人运单 + 发运/完成操作
const isDriver = userStore.roles.includes('DRIVER')

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, keyword: '', status: null, categoryCode, driverOnly: isDriver })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, goodsName: '', goodsQty: 1, minTemp: undefined, maxTemp: undefined,
  source: '', sourceLng: undefined, sourceLat: undefined,
  destination: '', destLng: undefined, destLat: undefined, remark: '' })
const rules = { goodsName: [{ required: true, message: '货品名称必填', trigger: 'blur' }] }

const dispatchVisible = ref(false)
const dispatchForm = reactive({ driverId: undefined, driverName: '', vehicleNo: '', deviceId: undefined, planStart: '', planEnd: '' })

const abnormalVisible = ref(false)
const abnormalForm = reactive({ remark: '' })

const trackVisible = ref(false)
const trackLoading = ref(false)
const trackPoints = ref([])
const trackChart = ref()
let chart = null

const current = ref(null)

const statusText = (s) => ({ 0: '待调度', 1: '待发运', 2: '运输中', 3: '已完成', 4: '异常' }[s] || s)
const statusType = (s) => ({ 0: 'info', 1: 'warning', 2: 'primary', 3: 'success', 4: 'danger' }[s] || 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageOrders(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row } : {
    id: null, goodsName: '', goodsQty: 1, minTemp: undefined, maxTemp: undefined,
    source: '', sourceLng: undefined, sourceLat: undefined,
    destination: '', destLng: undefined, destLat: undefined, remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    form.categoryCode = categoryCode
    if (form.id) await updateOrder(form)
    else await createOrder(form)
    ElMessage.success('保存成功')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除运单「${row.orderNo}」？仅待调度可删除`, '提示', { type: 'warning' })
  await deleteOrder(row.id)
  ElMessage.success('已删除')
  load(1)
}

function openDispatch(row) {
  current.value = row
  Object.assign(dispatchForm, { driverId: undefined, driverName: '', vehicleNo: '', deviceId: undefined, planStart: '', planEnd: '' })
  dispatchVisible.value = true
}

async function submitDispatch() {
  saving.value = true
  try {
    await dispatchOrder(current.value.id, dispatchForm)
    ElMessage.success('调度完成')
    dispatchVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function start(row) {
  await ElMessageBox.confirm(`确认发运运单「${row.orderNo}」？`, '提示', { type: 'info' })
  await startOrder(row.id)
  ElMessage.success('已发运，开始轨迹模拟')
  load(query.current)
}

async function complete(row) {
  await ElMessageBox.confirm(`确认完成运单「${row.orderNo}」？系统将自动判定温度达标`, '提示', { type: 'success' })
  await completeOrder(row.id)
  ElMessage.success('运单已完成')
  load(query.current)
}

function openAbnormal(row) {
  current.value = row
  abnormalForm.remark = ''
  abnormalVisible.value = true
}

async function submitAbnormal() {
  saving.value = true
  try {
    await abnormalOrder(current.value.id, abnormalForm.remark)
    ElMessage.success('已标记异常')
    abnormalVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function openTrack(row) {
  current.value = row
  trackVisible.value = true
  trackLoading.value = true
  try {
    const res = await getOrderTrack(row.id)
    trackPoints.value = res.data
    await nextTick()
    renderTrack()
  } finally {
    trackLoading.value = false
  }
}

function renderTrack() {
  if (chart) {
    chart.dispose()
    chart = null
  }
  if (!trackChart.value || !trackPoints.value.length) return
  chart = echarts.init(trackChart.value)
  const pts = trackPoints.value
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    grid: { left: 30, right: 20, top: 30, bottom: 40 },
    xAxis: { type: 'value', name: '经度', scale: true,
      axisLabel: { formatter: (v) => v.toFixed(4) }, axisLine: { lineStyle: { color: '#7c94a8' } } },
    yAxis: { type: 'value', name: '纬度', scale: true,
      axisLabel: { formatter: (v) => v.toFixed(4) }, axisLine: { lineStyle: { color: '#7c94a8' } } },
    series: [{
      type: 'line',
      data: pts.map((p) => [p.lng, p.lat]),
      showSymbol: true,
      symbolSize: 5,
      smooth: true,
      lineStyle: { color: '#3f9fd6', width: 3 },
      itemStyle: { color: '#3f9fd6' },
      areaStyle: { color: 'rgba(63,159,214,0.10)' }
    }]
  })
}

onMounted(() => load(1))
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.toolbar { border-radius: 12px; margin-bottom: 14px; display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.coord-row { display: flex; gap: 8px; width: 100%; }
.coord-row :deep(.el-input) { flex: 1; }
.coord-row :deep(.el-input-number) { width: 120px; }
.track-summary { color: var(--text-sub); font-size: 12px; margin-bottom: 8px; }
.track-chart { height: 400px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
