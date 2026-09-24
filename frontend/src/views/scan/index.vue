<template>
  <div class="scan-page" v-loading="loading">
    <!-- 雪花画布背景 -->
    <div class="snow-canvas">
      <span v-for="i in 8" :key="i" class="flake" :style="flakeStyle(i)">{{ i % 2 ? '❄' : '❅' }}</span>
    </div>

    <div class="scan-card">
      <div class="brand">冷链食品溯源 · COLD CHAIN TRACE</div>

      <!-- 未查询状态：输入溯源码 -->
      <div v-if="!result" class="enter-box">
        <div class="enter-title">食品溯源查询</div>
        <div class="enter-sub">扫描包装上的溯源码，或手动输入批次号</div>
        <div class="enter-input">
          <el-input v-model="code" size="large" placeholder="请输入溯源码 / 批次号" clearable
            @keyup.enter="doScan" />
          <el-button type="primary" size="large" :loading="loading" @click="doScan">查询</el-button>
        </div>
        <div class="tips">示例：FB2026090101（栖霞红富士苹果）</div>
      </div>

      <!-- 查询结果 -->
      <template v-else>
        <div class="food-head">
          <div class="food-name">{{ result.batch.foodName }}</div>
          <el-tag size="small" :type="result.chainComplete ? 'success' : 'warning'" effect="dark">
            {{ result.chainComplete ? '追溯链完整' : '链路存在断点' }}
          </el-tag>
        </div>
        <div class="food-meta">
          <div class="fm-row"><span>批次号</span><b>{{ result.batch.batchNo }}</b></div>
          <div class="fm-row"><span>规格</span><b>{{ result.batch.specification || '—' }}</b></div>
          <div class="fm-row"><span>生产商</span><b>{{ result.batch.producer || '—' }}</b></div>
          <div class="fm-row"><span>生产日期</span><b>{{ result.batch.produceDate || '—' }}</b></div>
          <div class="fm-row"><span>有效期至</span><b>{{ result.batch.expireDate || '—' }}</b></div>
          <div class="fm-row"><span>数量</span><b>{{ result.batch.quantity }} {{ result.batch.unit }}</b></div>
        </div>

        <div class="chain-title">全程追溯链</div>
        <el-alert v-if="result.broken" type="warning" :closable="false" show-icon
          :title="`断链提示：${result.broken}`" class="alert" />
        <el-alert v-else type="success" :closable="false" show-icon
          title="链路完整：产地 → 各物流节点全程冷链可追溯" class="alert" />

        <div class="chain-steps">
          <div v-if="result.origin" class="step done">
            <div class="dot"><span>✓</span></div>
            <div class="body">
              <div class="s-title">{{ result.origin.originName }}</div>
              <div class="s-sub">产地 · {{ result.origin.province }} {{ result.origin.city || '' }}</div>
            </div>
          </div>
          <div v-for="(n, i) in result.nodes" :key="n.id" class="step" :class="{ done: n.status === 1, warn: n.status === 0 }">
            <div class="dot"><span>{{ n.status === 1 ? '✓' : '!' }}</span></div>
            <div class="body">
              <div class="s-title">{{ n.nodeName }}</div>
              <div class="s-sub">{{ nodeType(n.nodeType) }} · {{ n.address || '—' }}{{ n.status === 0 ? '（当前停用）' : '' }}</div>
            </div>
          </div>
        </div>

        <el-button class="again" plain round @click="result = null">查询另一个溯源码</el-button>
      </template>

      <div class="foot">本查询为消费者公开服务 · 全程冷链可追溯</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { publicScanFood } from '@/api/food'

const route = useRoute()
const code = ref(route.params.code || '')
const loading = ref(false)
const result = ref(null)

const nodeType = (t) => ({ ORIGIN: '产地', COLD_STORAGE: '冷库', TRANSIT: '中转', TERMINAL: '终端' }[t] || t)

function flakeStyle(i) {
  const left = (i * 12 + 5) % 100
  const dur = 9 + (i % 3) * 3
  const delay = -i * 2.3
  const size = 12 + (i % 4) * 4
  return {
    left: left + '%',
    animationDuration: dur + 's',
    animationDelay: delay + 's',
    fontSize: size + 'px',
    opacity: 0.3 + (i % 3) * 0.15
  }
}

async function doScan() {
  if (!code.value.trim()) {
    ElMessage.warning('请输入溯源码')
    return
  }
  loading.value = true
  try {
    const res = await publicScanFood(code.value.trim())
    result.value = res.data
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '未查询到该溯源码对应食品')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (route.params.code) doScan()
})
</script>

<style scoped>
.scan-page {
  min-height: 100vh;
  background: linear-gradient(160deg, #e4f1f9 0%, #f2f9fc 55%, #f7fbfd 100%);
  display: flex;
  justify-content: center;
  padding: 40px 16px 24px;
  position: relative;
  overflow: hidden;
}
.snow-canvas { position: absolute; inset: 0; pointer-events: none; }
.flake {
  position: absolute;
  top: -24px;
  color: rgba(63, 159, 214, 0.55);
  animation: flakeFall linear infinite;
}
@keyframes flakeFall {
  0% { transform: translateY(-24px) translateX(0) rotate(0); }
  100% { transform: translateY(105vh) translateX(28px) rotate(200deg); }
}
.scan-card {
  width: 100%;
  max-width: 440px;
  align-self: flex-start;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-radius: 20px;
  box-shadow: 0 12px 40px rgba(79, 128, 165, 0.12);
  backdrop-filter: blur(12px);
  padding: 26px 24px 18px;
  position: relative;
  z-index: 1;
}
.brand { font-size: 12px; letter-spacing: 2px; color: var(--brand-primary); font-weight: 600; margin-bottom: 18px; }
.enter-title { font-size: 22px; font-weight: 700; color: var(--text-main); }
.enter-sub { margin: 6px 0 18px; font-size: 13px; color: var(--text-sub); }
.enter-input { display: flex; gap: 10px; }
.enter-input .el-input { flex: 1; }
.tips { margin-top: 14px; font-size: 12px; color: var(--text-faint); }
.food-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.food-name { font-size: 21px; font-weight: 700; color: var(--text-main); }
.food-meta { margin-top: 14px; border-radius: 12px; background: rgba(228, 241, 249, 0.45); padding: 12px 14px; }
.fm-row { display: flex; justify-content: space-between; padding: 5px 0; font-size: 13px; }
.fm-row span { color: var(--text-sub); }
.fm-row b { color: var(--text-main); font-weight: 600; }
.chain-title { margin: 20px 0 10px; font-size: 15px; font-weight: 700; color: var(--text-main); }
.alert { margin-bottom: 12px; }
.chain-steps { position: relative; }
.step { display: flex; gap: 12px; padding-bottom: 18px; position: relative; }
.step::before {
  content: '';
  position: absolute;
  left: 11px;
  top: 30px;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, #bcd7e8, rgba(188, 215, 232, 0.2));
}
.step:last-child::before { display: none; }
.dot {
  width: 24px; height: 24px; border-radius: 50%;
  background: #dbe8f2; color: #8aa7ba;
  display: flex; align-items: center; justify-content: center;
  font-size: 12px; font-weight: 700; flex-shrink: 0;
  z-index: 1;
}
.step.done .dot { background: linear-gradient(135deg, #5ac8a6, #3f9fd6); color: #fff; }
.step.warn .dot { background: #f3c96b; color: #fff; }
.s-title { font-size: 14px; font-weight: 600; color: var(--text-main); }
.s-sub { margin-top: 2px; font-size: 12px; color: var(--text-sub); }
.again { margin-top: 8px; width: 100%; }
.foot { margin-top: 18px; text-align: center; font-size: 11px; color: var(--text-faint); letter-spacing: 1px; }
</style>
