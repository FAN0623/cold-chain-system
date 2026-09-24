<template>
  <div class="dash">
    <!-- 欢迎横幅 -->
    <div class="banner">
      <div class="banner-text">
        <div class="banner-title">欢迎回来，{{ userStore.realName }}</div>
        <div class="banner-sub">多品类冷链运输系统 · 公共底座 + 品类可插拔架构</div>
      </div>
      <div class="banner-stage">
        <span class="stage-dot"></span>M3 食品溯源已上线
      </div>
    </div>

    <!-- 品类接入进度：沉底展示 -->
    <div class="category-row">
      <div class="progress-title">品类接入进度</div>
      <el-row :gutter="18">
        <el-col v-for="cat in categories" :key="cat.categoryCode" :span="8">
          <div class="cat-card" @click="goCategory(cat)">
            <div class="cat-top">
              <div class="cat-icon">{{ catIcon(cat.categoryCode) }}</div>
              <el-tag :type="cat.enabled === 1 ? 'success' : 'info'" size="small" effect="light">
                {{ cat.enabled === 1 ? '已启用' : '已停用' }}
              </el-tag>
            </div>
            <div class="cat-name">{{ cat.categoryName }}</div>
            <div class="cat-code">{{ cat.categoryCode }}</div>
            <div class="cat-temp">
              <span class="temp-min">{{ formatTemp(cat.defaultMinTemp) }}</span>
              <span class="temp-tilde">~</span>
              <span class="temp-max">{{ formatTemp(cat.defaultMaxTemp) }}</span>
              <span class="temp-unit">℃</span>
            </div>
            <div class="cat-route">进入模块 →</div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { listEnabledCategories } from '@/api/system'

const router = useRouter()
const userStore = useUserStore()
const categories = ref([])

function formatTemp(temp) {
  return temp == null ? '-' : Number(temp).toFixed(1)
}

function catIcon(code) {
  return { transport: '🚚', drug: '💊', food: '🌾' }[code] || '❄'
}

function goCategory(cat) {
  if (cat.frontRoute) router.push(cat.frontRoute)
}

onMounted(async () => {
  const { data } = await listEnabledCategories()
  // 权限过滤：仅展示当前用户有目录访问权的品类（按 routers 中的 categoryCode 匹配）
  const allowedCodes = new Set(
    (userStore.routers || [])
      .filter((r) => r.meta?.categoryCode)
      .map((r) => r.meta.categoryCode)
  )
  categories.value = data.filter((cat) => allowedCodes.has(cat.categoryCode))
})
</script>

<style scoped>
/* 工作台：横幅贴顶，进度卡片沉底 */
.dash {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* 欢迎横幅：默认融入画布，hover 浮现 */
.banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26px 30px;
  border-radius: var(--radius-lg);
  background: transparent;
  border: 1px solid transparent;
  margin-bottom: 18px;
  transition: background 0.25s ease, border-color 0.25s ease,
    box-shadow 0.25s ease;
}
.banner:hover {
  background: rgba(255, 255, 255, 0.68);
  border-color: rgba(223, 234, 243, 0.85);
  box-shadow: var(--shadow-card);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}
.banner-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-main);
}
.banner-sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--text-sub);
}
.banner-stage {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-primary);
  background: #fff;
  border: 1px solid var(--border-soft);
  border-radius: 999px;
  padding: 8px 16px;
  box-shadow: var(--shadow-card);
}
.stage-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--brand-gradient);
}

/* 品类进度区：沉到页面底部 */
.category-row {
  margin-top: auto;
  padding-top: 24px;
}
.progress-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-sub);
  margin-bottom: 12px;
  letter-spacing: 0.5px;
}

/* 品类卡片：默认融入画布，hover 浮现并抬升 */
.cat-card {
  border: 1px solid transparent;
  border-radius: var(--radius-lg);
  background: transparent;
  padding: 22px 24px;
  cursor: pointer;
  transition: transform 0.25s ease, background 0.25s ease,
    border-color 0.25s ease, box-shadow 0.25s ease;
}
.cat-card:hover {
  transform: translateY(-4px);
  background: rgba(255, 255, 255, 0.72);
  border-color: rgba(223, 234, 243, 0.85);
  box-shadow: var(--shadow-hover);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}
.cat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.cat-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: rgba(233, 244, 251, 0.65);
  border: 1px solid rgba(223, 234, 243, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  transition: background 0.25s ease, box-shadow 0.25s ease;
}
.cat-card:hover .cat-icon {
  background: var(--brand-soft);
  box-shadow: 0 6px 14px rgba(63, 159, 214, 0.18);
}
.cat-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-main);
}
.cat-code {
  margin: 3px 0 14px;
  font-size: 12px;
  color: var(--text-sub);
}
.cat-temp {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.temp-min,
.temp-max {
  font-size: 26px;
  font-weight: 700;
  color: var(--brand-primary);
}
.temp-tilde {
  color: var(--text-faint);
  font-size: 16px;
}
.temp-unit {
  color: var(--text-sub);
  font-size: 13px;
}
.cat-route {
  margin-top: 12px;
  font-size: 12px;
  color: var(--text-faint);
  transition: color 0.2s ease;
}
.cat-card:hover .cat-route {
  color: var(--brand-primary);
}
.notice {
  font-size: 13px;
  color: var(--text-sub);
  line-height: 1.9;
}
</style>
