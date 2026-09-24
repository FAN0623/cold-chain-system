<template>
  <div class="page-wrap" v-loading="loading">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">设备管理</div>
        <div class="page-sub">温控设备台账 · 温区可覆盖品类默认值 · 停用即停止采集</div>
      </div>
      <el-button v-if="perm('device:add')" type="primary" @click="openForm()">
        <el-icon><Plus /></el-icon> 新增设备
      </el-button>
    </div>

    <!-- 筛选 -->
    <el-card shadow="never" class="toolbar">
      <el-input v-model="query.keyword" placeholder="设备编号 / 名称" clearable style="width: 220px" @keyup.enter="load(1)" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
        <el-option label="启用" :value="1" />
        <el-option label="停用" :value="0" />
        <el-option label="维修" :value="2" />
      </el-select>
      <el-button type="primary" plain @click="load(1)">查询</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <el-table :data="rows" stripe>
        <el-table-column prop="deviceCode" label="设备编号" min-width="130" />
        <el-table-column prop="deviceName" label="设备名称" min-width="140" />
        <el-table-column prop="deviceType" label="类型" width="100">
          <template #default="{ row }">{{ typeText(row.deviceType) }}</template>
        </el-table-column>
        <el-table-column label="温区" width="150">
          <template #default="{ row }">
            <span class="temp-range">{{ fmt(row.minTemp) }} ~ {{ fmt(row.maxTemp) }} ℃</span>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="安装位置" min-width="130" show-overflow-tooltip />
        <el-table-column prop="vehicleNo" label="绑定车辆" width="110" show-overflow-tooltip />
        <el-table-column label="采集" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.simEnabled === 1 ? 'success' : 'info'" effect="plain">
              {{ row.simEnabled === 1 ? '开' : '关' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="perm('device:edit')" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button v-if="perm('device:edit')" link :type="row.status === 1 ? 'warning' : 'success'"
              @click="toggleStatus(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
            <el-button v-if="perm('device:delete')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="query.current" :page-size="query.size" @current-change="load" />
      </div>
    </el-card>

    <!-- 表单弹窗 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑设备' : '新增设备'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="设备编号" prop="deviceCode">
          <el-input v-model="form.deviceCode" placeholder="如 TRK-001" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="设备名称" prop="deviceName">
          <el-input v-model="form.deviceName" placeholder="如 3号冷藏车车载记录仪" />
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceType">
          <el-select v-model="form.deviceType" style="width: 100%">
            <el-option label="冷藏车" value="VEHICLE" />
            <el-option label="冷藏库" value="COLD_STORAGE" />
            <el-option label="冷藏柜" value="REFRIGERATOR" />
          </el-select>
        </el-form-item>
        <el-form-item label="温区下限(℃)">
          <el-input-number v-model="form.minTemp" :precision="1" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="温区上限(℃)">
          <el-input-number v-model="form.maxTemp" :precision="1" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="安装位置">
          <el-input v-model="form.location" placeholder="如 北京分拨中心2号库" />
        </el-form-item>
        <el-form-item label="绑定车辆">
          <el-input v-model="form.vehicleNo" placeholder="如 京A12345" />
        </el-form-item>
        <el-form-item label="模拟采集">
          <el-switch v-model="form.simEnabled" :active-value="1" :inactive-value="0" />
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
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageDevices, createDevice, updateDevice, deleteDevice, changeDeviceStatus } from '@/api/base'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()
const categoryCode = route.meta.categoryCode
const perm = (p) => userStore.perms.includes(p)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, keyword: '', status: null, categoryCode })

const formVisible = ref(false)
const formRef = ref()
const form = reactive({ id: null, deviceCode: '', deviceName: '', deviceType: 'VEHICLE',
  minTemp: undefined, maxTemp: undefined, location: '', vehicleNo: '', simEnabled: 1, remark: '' })
const rules = {
  deviceCode: [{ required: true, message: '设备编号必填', trigger: 'blur' }],
  deviceName: [{ required: true, message: '设备名称必填', trigger: 'blur' }]
}

const fmt = (v) => (v == null ? '—' : v)
const typeText = (t) => ({ VEHICLE: '冷藏车', COLD_STORAGE: '冷库', REFRIGERATOR: '冷藏柜' }[t] || t)
const statusText = (s) => ({ 1: '启用', 0: '停用', 2: '维修' }[s] || s)
const statusType = (s) => ({ 1: 'success', 0: 'info', 2: 'warning' }[s] || 'info')

async function load(page) {
  query.current = page
  loading.value = true
  try {
    const res = await pageDevices(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openForm(row) {
  Object.assign(form, row ? { ...row, simEnabled: row.simEnabled ?? 1 } : {
    id: null, deviceCode: '', deviceName: '', deviceType: 'VEHICLE',
    minTemp: undefined, maxTemp: undefined, location: '', vehicleNo: '', simEnabled: 1, remark: ''
  })
  formVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await updateDevice(form)
    else await createDevice(form)
    ElMessage.success('保存成功')
    formVisible.value = false
    load(query.current)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  await changeDeviceStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('状态已更新')
  load(query.current)
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除设备「${row.deviceName}」？`, '提示', { type: 'warning' })
  await deleteDevice(row.id)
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
.temp-range { color: var(--brand-primary); font-weight: 600; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
