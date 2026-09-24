<template>
  <div class="page-wrap" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="page-title">温度报表</div>
        <div class="page-sub">按天 × 设备聚合 · 超温统计与合格率 · 支持导出（接口预留）</div>
      </div>
      <div class="range">
        <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
          :clearable="false" :default-value="defaultRange" @change="load" />
      </div>
    </div>

    <!-- 概览指标 -->
    <div class="metrics">
      <el-card shadow="never" class="metric">
        <div class="m-label">设备数</div>
        <div class="m-value">{{ data.deviceCount ?? '—' }}</div>
        <div class="m-sub">启用设备</div>
      </el-card>
      <el-card shadow="never" class="metric">
        <div class="m-label">温度记录</div>
        <div class="m-value">{{ fmtCount(data.totalCount) }}</div>
        <div class="m-sub">统计周期内</div>
      </el-card>
      <el-card shadow="never" class="metric">
        <div class="m-label">超温记录</div>
        <div class="m-value over">{{ fmtCount(data.overCount) }}</div>
        <div class="m-sub">超出合规区间</div>
      </el-card>
      <el-card shadow="never" class="metric">
        <div class="m-label">合格率</div>
        <div class="m-value ok">{{ data.passRate ?? '—' }}<small>%</small></div>
        <div class="m-sub">合规占比</div>
      </el-card>
      <el-card shadow="never" class="metric">
        <div class="m-label">活动预警</div>
        <div class="m-value warn">{{ data.activeWarn ?? 0 }}</div>
        <div class="m-sub">待处置/升级中</div>
      </el-card>
    </div>

    <!-- 趋势图 -->
    <el-card shadow="never" class="chart-card">
      <template #header>
        <div class="chart-head">
          <span>每日温度记录与超温趋势</span>
          <span class="chart-note">合规区间 {{ data.minTemp ?? '—' }} ~ {{ data.maxTemp ?? '—' }} ℃</span>
        </div>
      </template>
      <div ref="chartEl" class="chart" v-loading="loading"></div>
    </el-card>

    <!-- 明细 -->
    <el-card shadow="never">
      <template #header>按设备聚合明细</template>
      <el-table :data="data.rows || []" stripe>
        <el-table-column prop="deviceId" label="设备ID" width="90" />
        <el-table-column prop="day" label="日期" width="110" />
        <el-table-column label="总记录" width="100">
          <template #default="{ row }">{{ row.totalCount }}</template>
        </el-table-column>
        <el-table-column label="超温记录" width="100">
          <template #default="{ row }">
            <span :class="{ 'over-text': row.overCount > 0 }">{{ row.overCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="平均温度" width="110">
          <template #default="{ row }">{{ row.avgTemp ?? '—' }} ℃</template>
        </el-table-column>
        <el-table-column label="合格率" width="110">
          <template #default="{ row }">
            <span :class="{ 'over-text': row.passRate < 100 }">{{ row.passRate }}%</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { getTempStatistics } from '@/api/base'

const route = useRoute()
const categoryCode = route.meta.categoryCode

const loading = ref(false)
const data = ref({})
const chartEl = ref()
let chart = null

const today = new Date()
const defaultRange = [new Date(today.getFullYear(), today.getMonth(), today.getDate() - 6), today]
const range = ref([formatDate(defaultRange[0]), formatDate(defaultRange[1])])

function formatDate(d) {
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

const fmtCount = (v) => (v == null ? '—' : v.toLocaleString())

async function load() {
  loading.value = true
  try {
    const res = await getTempStatistics({
      categoryCode,
      startDate: range.value[0],
      endDate: range.value[1]
    })
    data.value = res.data
    await nextTick()
    render()
  } finally {
    loading.value = false
  }
}

function render() {
  if (chart) {
    chart.dispose()
    chart = null
  }
  if (!chartEl.value) return
  const rows = data.value.rows || []
  // 按日期聚合总记录与超温
  const byDate = {}
  rows.forEach((r) => {
    if (!byDate[r.day]) byDate[r.day] = { total: 0, over: 0 }
    byDate[r.day].total += r.totalCount || 0
    byDate[r.day].over += r.overCount || 0
  })
  const dates = Object.keys(byDate).sort()
  chart = echarts.init(chartEl.value)
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: { data: ['温度记录', '超温记录'], textStyle: { color: '#7c94a8' } },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: dates, axisLine: { lineStyle: { color: '#7c94a8' } } },
    yAxis: { type: 'value', axisLine: { lineStyle: { color: '#7c94a8' } } },
    series: [
      {
        name: '温度记录',
        type: 'bar',
        data: dates.map((d) => byDate[d].total),
        itemStyle: { color: '#3f9fd6', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 36
      },
      {
        name: '超温记录',
        type: 'line',
        data: dates.map((d) => byDate[d].over),
        smooth: true,
        lineStyle: { color: '#e06c75', width: 3 },
        itemStyle: { color: '#e06c75' }
      }
    ]
  })
}

onMounted(load)
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; }
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; margin-bottom: 14px; }
.metric { border-radius: 12px; text-align: center; padding: 6px 0; }
.m-label { color: var(--text-sub); font-size: 12px; }
.m-value { font-size: 28px; font-weight: 800; color: var(--brand-primary); line-height: 1.3; }
.m-value small { font-size: 13px; font-weight: 400; }
.m-value.ok { color: var(--brand-accent); }
.m-value.over { color: #e06c75; }
.m-value.warn { color: #d0a24c; }
.m-sub { color: var(--text-sub); font-size: 11px; margin-top: 2px; }
.chart-card { border-radius: 12px; margin-bottom: 14px; }
.chart-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; color: var(--text-main); }
.chart-note { font-size: 12px; color: var(--text-sub); font-weight: 400; }
.chart { height: 340px; }
.over-text { color: #e06c75; font-weight: 700; }
</style>
