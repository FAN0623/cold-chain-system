<template>
  <div class="app-shell">
    <!-- 顶部导航 -->
    <header class="topbar">
      <div class="brand">
        <div class="brand-logo">❄</div>
        <div class="brand-text">
          <div class="brand-name">冷链运输系统</div>
          <div class="brand-sub">Cold Chain OS</div>
        </div>
      </div>

      <el-menu
        mode="horizontal"
        class="top-menu"
        :default-active="activeMenu"
        router
        :ellipsis="false"
      >
        <template v-for="menu in menus" :key="menu.path">
          <el-sub-menu v-if="menu.children && menu.children.length" :index="menu.path">
            <template #title>
              <span>{{ menu.meta?.title }}</span>
            </template>
            <el-menu-item
              v-for="child in menu.children"
              :key="child.path || menu.path"
              :index="child.path || menu.path"
            >
              {{ child.meta?.title }}
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="menu.path">
            <span>{{ menu.meta?.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>

      <div class="topbar-right">
        <el-dropdown @command="handleCommand">
          <span class="user-chip">
            <span class="user-avatar">{{ avatarChar }}</span>
            <span class="user-name">{{ userStore.realName }}</span>
            <el-icon class="chevron"><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <!-- 内容区 -->
    <main class="content">
      <div class="page-head">
        <div class="page-title">{{ route.meta?.title || '工作台' }}</div>
        <div class="page-desc">{{ pageDesc }}</div>
      </div>
      <div class="page-body">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
      <!-- 全站系统说明（页脚） -->
      <footer class="site-foot">
        当前进度 · M3 食品溯源已接入：产地管理 / 物流节点 / 批次追溯链 / 零售终端接入审批 / 消费者扫码溯源 · 公共底座+品类可插拔，新增品类零改动公共代码
      </footer>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menus = computed(() => userStore.routers)

// 子页面归属父级目录时高亮父菜单（如 /system/user → 系统管理）
const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/system')) return '/system'
  return path
})

const avatarChar = computed(() => (userStore.realName || 'U').charAt(0))

const pageDesc = computed(() => {
  const code = route.meta?.categoryCode
  if (code === 'transport') return '运输全程温控监测、预警与报表'
  if (code === 'drug') return '药品冷链合规与全程追溯'
  if (code === 'food') return '食品从产地到餐桌的溯源管理'
  if (route.path.startsWith('/system')) return '组织、权限与品类框架配置'
  return '多品类冷链 · 公共底座 + 品类可插拔'
})

function handleCommand(command) {
  if (command === 'logout') {
    userStore.logout().then(() => {
      router.push('/login')
    })
  }
}
</script>

<style scoped>
.app-shell {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

/* ---------- 顶栏：近透明毛玻璃，如参考图般浮在画布上 ---------- */
.topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 0 28px;
  height: 64px;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(227, 240, 241, 0.3);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 19px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 14px rgba(53, 181, 200, 0.28);
}
.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-main);
  letter-spacing: 0.5px;
  line-height: 1.2;
}
.brand-sub {
  font-size: 10px;
  color: var(--text-faint);
  letter-spacing: 1.2px;
  text-transform: uppercase;
}

/* 横向菜单 */
.top-menu {
  flex: 1;
  border-bottom: none !important;
  background: transparent !important;
  --el-menu-item-color: var(--text-sub);
  --el-menu-active-color: var(--brand-primary);
  --el-menu-hover-bg-color: transparent;
}
.top-menu :deep(.el-menu-item),
.top-menu :deep(.el-sub-menu__title) {
  font-size: 14px;
  font-weight: 500;
  border-radius: 10px;
  margin: 0 2px;
  transition: color 0.2s ease;
}
.top-menu :deep(.el-menu-item:hover),
.top-menu :deep(.el-sub-menu__title:hover) {
  color: var(--brand-primary) !important;
}
.top-menu :deep(.el-menu-item.is-active) {
  color: var(--brand-primary) !important;
  font-weight: 600;
}
.top-menu :deep(.el-sub-menu .el-menu-item.is-active) {
  color: var(--brand-primary);
}

.topbar-right {
  flex-shrink: 0;
}
.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 12px 5px 5px;
  border-radius: 999px;
  cursor: pointer;
  transition: background 0.2s ease;
}
.user-chip:hover {
  background: var(--brand-soft);
}
.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}
.user-name {
  font-size: 13px;
  color: var(--text-main);
  font-weight: 500;
}
.chevron {
  color: var(--text-faint);
  font-size: 12px;
}

/* ---------- 内容区 ---------- */
.content {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 26px 28px 24px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}
/* 页面头：hero 区，直接坐在画布上 */
.page-head {
  margin-bottom: 18px;
  padding: 6px 2px;
}
.page-title {
  font-size: 26px;
  font-weight: 700;
  color: var(--text-main);
  letter-spacing: 0.5px;
}
.page-desc {
  margin-top: 6px;
  font-size: 14px;
  color: var(--text-sub);
}
.page-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* 全站系统说明页脚：融入画布，hover 浮现 */
.site-foot {
  margin-top: 28px;
  padding: 16px 22px;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-faint);
  line-height: 1.8;
  border-radius: var(--radius-md);
  border: 1px solid transparent;
  transition: background 0.25s ease, border-color 0.25s ease, color 0.25s ease;
}
.site-foot:hover {
  background: rgba(255, 255, 255, 0.55);
  border-color: rgba(223, 234, 243, 0.8);
  color: var(--text-sub);
}
</style>
