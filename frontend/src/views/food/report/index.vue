<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">溯源报表</div>
        <div class="page-sub">产地覆盖率 / 追溯链完整率 / 终端接入 / 扫码留痕</div>
      </div>
      <el-button plain @click="load()"><el-icon><Refresh /></el-icon> 刷新</el-button>
    </div>

    <!-- 指标卡片 -->
    <el-row :gutter="14" class="metric-row">
      <el-col :span="6"><div class="metric">
        <div class="m-label">食品批次</div>
        <div class="m-value">{{ data.batchTotal ?? '—' }}</div>
      </div></el-col>
      <el-col :span="6"><div class="metric">
        <div class="m-label">产地覆盖率</div>
        <div class="m-value">{{ data.originCoverage ?? '—' }}<span class="m-unit">%</span></div>
        <div class="m-sub">{{ data.withOrigin ?? 0 }} / {{ data.batchTotal ?? 0 }} 批关联产地</div>
      </div></el-col>
      <el-col :span="6"><div class="metric">
        <div class="m-label">追溯链完整率</div>
        <div class="m-value" :class="{ warn: (data.chainRate ?? 100) < 100 }">{{ data.chainRate ?? '—' }}<span class="m-unit">%</span></div>
        <div class="m-sub">{{ data.chainComplete ?? 0 }} / {{ data.batchTotal ?? 0 }} 批链路完整</div>
      </div></el-col>
      <el-col :span="6"><div class="metric">
        <div class="m-label">物流节点</div>
        <div class="m-value">{{ data.nodeEnabled ?? '—' }}<span class="m-unit">/{{ data.nodeTotal ?? 0 }}</span></div>
        <div class="m-sub">启用 / 全部</div>
      </div></el-col>
    </el-row>

    <!-- 覆盖率圆环 + 节点状态分布 -->
    <el-row :gutter="14" class="chart-row">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>产地覆盖率</template>
          <div ref="coverageRef" style="height: 300px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>追溯链完整率</template>
          <div ref="chainRef" style="height: 300px"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="note-card">
      <div class="note-title">扫码溯源入口（消费者免登录）</div>
      <div class="note-body">
        消费者扫描食品包装上的溯源码（批次号），即进入 <span class="code">{{ scanUrl }}</span> ，
        可查看「产地 → 物流节点」全链路与断链状态；每次扫码自动留痕。
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getFoodReport } from '@/api/food'

const loading = ref(false)
const data = ref({})
const coverageRef = ref()
const chainRef = ref()
const scanUrl = `${location.origin}/scan/FB2026090101`

async function load() {
  loading.value = true
  try {
    const res = await getFoodReport()
    data.value = res.data
    renderCharts()
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (!coverageRef.value || !chainRef.value) return
  const d = data.value
  const c1 = echarts.init(coverageRef.value)
  c1.setOption({
    tooltip: { formatter: '{b}: {c}%' },
    series: [{
      type: 'pie', radius: ['62%', '82%'], center: ['50%', '52%'],
      label: { show: true, formatter: '{d}%', fontSize: 16, fontWeight: 700 },
      data: [
        { value: d.originCoverage ?? 0, name: '覆盖', itemStyle: { color: '#3f9fd6' } },
        { value: Math.max(0, 100 - (d.originCoverage ?? 0)), name: '未覆盖', itemStyle: { color: '#dbe8f2' } }
      ]
    }]
  })
  const c2 = echarts.init(chainRef.value)
  c2.setOption({
    tooltip: { formatter: '{b}: {c}%' },
    series: [{
      type: 'pie', radius: ['62%', '82%'], center: ['50%', '52%'],
      label: { show: true, formatter: '{d}%', fontSize: 16, fontWeight: 700 },
      data: [
        { value: d.chainRate ?? 0, name: '完整', itemStyle: { color: '#5ac8a6' } },
        { value: Math.max(0, 100 - (d.chainRate ?? 0)), name: '断链', itemStyle: { color: '#f3d9a4' } }
      ]
    }]
  })
}

onMounted(() => load())
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.metric-row { margin-bottom: 14px; }
.metric {
  padding: 18px 20px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.45);
  border: 1px solid rgba(223, 234, 243, 0.7);
}
.m-label { font-size: 12px; color: var(--text-sub); }
.m-value { margin-top: 6px; font-size: 30px; font-weight: 700; color: var(--text-main); }
.m-value.warn { color: var(--el-color-warning); }
.m-unit { font-size: 14px; color: var(--text-sub); font-weight: 400; margin-left: 2px; }
.m-sub { margin-top: 4px; font-size: 12px; color: var(--text-faint); }
.chart-row { margin-bottom: 14px; }
.note-card { border-radius: 12px; }
.note-title { font-size: 14px; font-weight: 600; color: var(--text-main); }
.note-body { margin-top: 8px; font-size: 13px; color: var(--text-sub); line-height: 1.8; }
.code { color: var(--brand-primary); font-weight: 600; }
</style>
