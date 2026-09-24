<template>
  <div class="category-home" v-loading="loading">
    <!-- 品类主卡片 -->
    <el-card shadow="never" class="hero">
      <div class="hero-body">
        <div class="hero-left">
          <div class="hero-icon">❄</div>
          <div>
            <div class="hero-title">{{ category?.categoryName || '品类' }}</div>
            <div class="hero-code">{{ category?.categoryCode || route.meta.categoryCode }}</div>
          </div>
        </div>
        <div class="hero-right">
          <el-tag :type="category?.enabled === 1 ? 'success' : 'info'" effect="light">
            {{ category?.enabled === 1 ? '已启用' : '已停用' }}
          </el-tag>
        </div>
      </div>
      <div class="temp-band">
        <div class="temp-item">
          <span class="temp-label">最低温</span>
          <span class="temp-value">{{ category?.defaultMinTemp ?? '—' }}<small>℃</small></span>
        </div>
        <div class="temp-arrow">→</div>
        <div class="temp-item">
          <span class="temp-label">最高温</span>
          <span class="temp-value">{{ category?.defaultMaxTemp ?? '—' }}<small>℃</small></span>
        </div>
        <div class="temp-note">该品类温控合规区间（可被设备/批次级配置覆盖）</div>
      </div>
    </el-card>

    <!-- 业务模块接入路线 -->
    <el-card shadow="never" class="mods" header="业务模块接入路线">
      <div class="mod-list">
        <div v-for="m in modulePlan" :key="m.title" class="mod-item">
          <div class="mod-icon">{{ m.icon }}</div>
          <div class="mod-info">
            <div class="mod-title">
              {{ m.title }}
              <el-tag size="small" :type="m.tagType" effect="plain">{{ m.tag }}</el-tag>
            </div>
            <div class="mod-desc">{{ m.desc }}</div>
          </div>
        </div>
      </div>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="当前为 M0 骨架阶段，该品类业务模块将在 M1 起逐个接入；接入后菜单自动挂载，无需改动公共代码。"
      />
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listEnabledCategories } from '@/api/system'

const route = useRoute()
const loading = ref(true)
const categories = ref([])

const category = computed(() =>
  categories.value.find((c) => c.categoryCode === route.meta.categoryCode)
)

// 各品类模块路线（M1 起按菜单挂载状态逐步点亮）
const modulePlan = computed(() => {
  const code = route.meta.categoryCode
  const base = [
    { title: '设备管理', icon: '🛠️', tag: 'M1 接入', tagType: 'warning', desc: '温控设备台账、状态与维护记录' },
    { title: '实时温度监控', icon: '🌡️', tag: 'M1 接入', tagType: 'warning', desc: '设备实时温度大屏与超标高亮' },
    { title: '超温预警', icon: '🚨', tag: 'M1 接入', tagType: 'warning', desc: '规则预警、短信/站内通知与处置闭环' },
    { title: '运输轨迹', icon: '🚚', tag: 'M1 接入', tagType: 'warning', desc: '运单车辆轨迹与温度曲线联动' },
    { title: '温度报表', icon: '📊', tag: 'M1 接入', tagType: 'warning', desc: '区间统计、合格率与导出' }
  ]
  if (code === 'drug') {
    return [
      { title: '药品批次管理', icon: '💊', tag: 'M2 接入', tagType: 'info', desc: '批次台账与温控验证记录' },
      { title: '冷链温控监控', icon: '🌡️', tag: 'M1 接入', tagType: 'warning', desc: '2~8℃ 全程温度监控与合规检查' },
      { title: '电子追溯码', icon: '🔍', tag: 'M2 接入', tagType: 'info', desc: '批号/追溯码扫描查询全程' },
      { title: '冷链验证报告', icon: '📄', tag: 'M2 接入', tagType: 'info', desc: '验证方案、数据与报告管理' },
      { title: '温度报表', icon: '📊', tag: 'M1 接入', tagType: 'warning', desc: '按批次/区间统计与导出' }
    ]
  }
  if (code === 'food') {
    return [
      { title: '产地信息管理', icon: '🌾', tag: 'M2 接入', tagType: 'info', desc: '产地台账与采收批次' },
      { title: '冷链温控记录', icon: '🌡️', tag: 'M1 接入', tagType: 'warning', desc: '运输全程温度留痕可查' },
      { title: '物流节点追溯', icon: '🗺️', tag: 'M2 接入', tagType: 'info', desc: '产地→运输→零售全链路节点' },
      { title: '零售终端管理', icon: '🏪', tag: 'M2 接入', tagType: 'info', desc: '终端台账与在柜温控' },
      { title: '扫码查询', icon: '📱', tag: 'M2 接入', tagType: 'info', desc: '消费者扫码看溯源与温控记录' }
    ]
  }
  return base
})

onMounted(async () => {
  try {
    const res = await listEnabledCategories()
    categories.value = res.data
  } catch (e) {
    /* 接口失败时页面仍可展示路由信息 */
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.category-home {
  max-width: 960px;
  margin: 0 auto;
}
.hero {
  border-radius: 12px;
  margin-bottom: 16px;
}
.hero-body {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}
.hero-left {
  display: flex;
  align-items: center;
  gap: 16px;
}
.hero-icon {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 18px rgba(53, 181, 200, 0.24);
}
.hero-title {
  font-size: 22px;
  font-weight: 600;
  color: var(--text-main);
}
.hero-code {
  color: var(--text-sub);
  font-size: 13px;
  margin-top: 4px;
}
.temp-band {
  margin-top: 20px;
  display: flex;
  align-items: center;
  gap: 18px;
  background: transparent;
  border: 1px solid transparent;
  border-radius: 10px;
  padding: 14px 20px;
  flex-wrap: wrap;
  transition: background 0.25s ease, border-color 0.25s ease;
}
.temp-band:hover {
  background: rgba(255, 255, 255, 0.68);
  border-color: rgba(223, 234, 243, 0.85);
}
.temp-item {
  display: flex;
  flex-direction: column;
}
.temp-label {
  color: var(--text-sub);
  font-size: 12px;
}
.temp-value {
  font-size: 30px;
  font-weight: 700;
  color: var(--text-main);
}
.temp-value small {
  font-size: 14px;
  font-weight: 400;
  color: var(--text-sub);
  margin-left: 2px;
}
.temp-arrow {
  color: var(--brand-primary);
  font-size: 22px;
}
.temp-note {
  margin-left: auto;
  color: var(--text-sub);
  font-size: 12px;
}
.mods {
  border-radius: 12px;
}
.mod-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.mod-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  border: 1px solid transparent;
  border-radius: 10px;
  padding: 14px;
  background: transparent;
  transition: background 0.25s ease, border-color 0.25s ease,
    transform 0.25s ease;
}
.mod-item:hover {
  background: rgba(255, 255, 255, 0.72);
  border-color: rgba(223, 234, 243, 0.85);
  transform: translateY(-2px);
}
.mod-icon {
  font-size: 20px;
  line-height: 1.4;
}
.mod-title {
  font-weight: 600;
  color: var(--text-main);
  display: flex;
  align-items: center;
  gap: 8px;
}
.mod-desc {
  color: var(--text-sub);
  font-size: 12px;
  margin-top: 4px;
  line-height: 1.5;
}
</style>
