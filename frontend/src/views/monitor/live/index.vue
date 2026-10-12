<template>
  <div class="page-wrap">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <div class="page-title">实时温度监控</div>
        <div class="page-sub">
          <span :class="['conn-dot', connected ? 'on' : '']"></span>
          {{ connected ? '实时推送已连接（每 15s 自动刷新）' : '推送断开，正在轮询兜底…' }}
        </div>
      </div>
      <div class="summary">
        <div class="sum-item">
          <span class="sum-num ok">{{ stat.normal }}</span>
          <span class="sum-label">正常</span>
        </div>
        <div class="sum-item">
          <span class="sum-num over" v-if="stat.over > 0">{{ stat.over }}</span>
          <span class="sum-num" v-else>0</span>
          <span class="sum-label">超温</span>
        </div>
        <div class="sum-item">
          <span class="sum-num off">{{ stat.offline }}</span>
          <span class="sum-label">离线/停用</span>
        </div>
      </div>
    </div>

    <!-- 监控卡片 -->
    <div class="grid">
      <el-card v-for="d in devices" :key="d.deviceId" shadow="never"
        :class="['dev-card', d.tempStatus === 0 ? 'is-over' : '']">
        <div class="dev-head">
          <div class="dev-name">
            <span class="dev-icon">❄</span>
            <div>
              <div class="dev-title">{{ d.deviceName }}</div>
              <div class="dev-code">{{ d.deviceCode }} · {{ dict.getLabel('device_type', d.deviceType) }}</div>
            </div>
          </div>
          <el-tag size="small" :type="statusType(d.status)" effect="plain">{{ dict.getLabel('device_status', d.status) }}</el-tag>
        </div>

        <div class="temp-main">
          <div class="temp-big" :class="{ 'over': d.tempStatus === 0 }">
            {{ d.temp == null ? '—' : d.temp.toFixed(1) }}<small>℃</small>
          </div>
          <div class="temp-range">合规 {{ fmt(d.minTemp) }} ~ {{ fmt(d.maxTemp) }} ℃</div>
        </div>

        <div class="dev-foot">
          <span class="foot-time">{{ d.collectTime ? time(d.collectTime) : '暂无数据' }}</span>
          <el-tag size="small" :type="tempType(d.tempStatus)" effect="light">
            {{ tempText(d.tempStatus) }}
          </el-tag>
        </div>
        <div v-if="d.warnLevel" class="warn-badge">⚠ 预警中</div>
      </el-card>
    </div>

    <el-empty v-if="!loading && devices.length === 0" description="当前品类暂无设备，请先在「设备管理」中添加" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getLiveList } from '@/api/base'
import { getAccessToken } from '@/api/request'
import { useDictStore } from '@/stores/dict'

const route = useRoute()
const categoryCode = route.meta.categoryCode
const dict = useDictStore()
dict.load(['device_type', 'device_status'])

const devices = ref([])
const loading = ref(false)
const connected = ref(false)
let es = null
let pollTimer = null

const stat = computed(() => {
  const normal = devices.value.filter((d) => d.tempStatus === 1).length
  const over = devices.value.filter((d) => d.tempStatus === 0).length
  const offline = devices.value.filter((d) => d.tempStatus !== 1 && d.tempStatus !== 0).length
  return { normal, over, offline }
})

const statusType = (s) => ({ 1: 'success', 0: 'info', 2: 'warning' }[s] || 'info')
const tempText = (s) => ({ 1: '正常', 0: '超温', 2: '离线' }[s] ?? '—')
const tempType = (s) => ({ 1: 'success', 0: 'danger', 2: 'info' }[s] ?? 'info')
const fmt = (v) => (v == null ? '—' : v)
const time = (t) => String(t).replace('T', ' ').slice(5, 19)

function apply(list) {
  devices.value = list || []
}

// SSE 实时流（优先）；断线自动降级为 15s 轮询
function connectSse() {
  try {
    es = new EventSource(
      `/api/base/monitor/stream?categoryCode=${categoryCode}&token=${getAccessToken()}`
    )
    es.addEventListener('live', (e) => {
      connected.value = true
      apply(JSON.parse(e.data))
    })
    es.onerror = () => {
      connected.value = false
      es?.close()
      es = null
      startPolling()
    }
  } catch (e) {
    startPolling()
  }
}

async function startPolling() {
  stopPolling()
  pollTimer = setInterval(async () => {
    try {
      const res = await getLiveList(categoryCode)
      apply(res.data)
    } catch (e) {
      /* ignore */
    }
  }, 15000)
  try {
    const res = await getLiveList(categoryCode)
    apply(res.data)
  } catch (e) {
    /* ignore */
  }
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

onMounted(() => {
  loading.value = true
  startPolling().finally(() => (loading.value = false))
  connectSse()
})

onBeforeUnmount(() => {
  es?.close()
  stopPolling()
})
</script>

<style scoped>
.page-wrap { max-width: 1180px; margin: 0 auto; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 14px; }
.page-title { font-size: 22px; font-weight: 600; color: var(--text-main); }
.page-sub { color: var(--text-sub); font-size: 12px; margin-top: 4px; display: flex; align-items: center; gap: 6px; }
.conn-dot { width: 8px; height: 8px; border-radius: 50%; background: #c8d6e0; display: inline-block; }
.conn-dot.on { background: var(--brand-accent); box-shadow: 0 0 6px rgba(92, 200, 176, 0.8); }
.summary { display: flex; gap: 26px; }
.sum-item { text-align: center; }
.sum-num { font-size: 22px; font-weight: 700; color: var(--text-main); display: block; }
.sum-num.ok { color: var(--brand-accent); }
.sum-num.over { color: #e06c75; animation: pulse 1.2s infinite; }
@keyframes pulse { 50% { opacity: 0.45; } }
.sum-label { color: var(--text-sub); font-size: 12px; }

.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
@media (max-width: 1100px) { .grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px) { .grid { grid-template-columns: 1fr; } }
.dev-card { border-radius: 14px; transition: transform 0.25s ease; }
.dev-card:hover { transform: translateY(-3px); }
.dev-card.is-over { animation: overGlow 1.6s ease-in-out infinite; }
@keyframes overGlow {
  0%, 100% { box-shadow: 0 0 0 rgba(224, 108, 117, 0); }
  50% { box-shadow: 0 0 22px rgba(224, 108, 117, 0.55); }
}
.dev-head { display: flex; justify-content: space-between; align-items: flex-start; }
.dev-name { display: flex; gap: 10px; align-items: center; }
.dev-icon { width: 38px; height: 38px; border-radius: 10px; background: var(--brand-gradient); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 18px; }
.dev-title { font-weight: 600; color: var(--text-main); }
.dev-code { color: var(--text-sub); font-size: 12px; margin-top: 2px; }
.temp-main { text-align: center; padding: 18px 0 12px; }
.temp-big { font-size: 42px; font-weight: 800; color: var(--brand-primary); line-height: 1; }
.temp-big.over { color: #e06c75; }
.temp-big small { font-size: 16px; font-weight: 400; margin-left: 2px; }
.temp-range { color: var(--text-sub); font-size: 12px; margin-top: 6px; }
.dev-foot { display: flex; justify-content: space-between; align-items: center; color: var(--text-sub); font-size: 12px; border-top: 1px dashed rgba(124, 148, 168, 0.25); padding-top: 10px; }
.warn-badge { position: absolute; top: 12px; right: 12px; font-size: 11px; color: #e06c75; }
</style>
