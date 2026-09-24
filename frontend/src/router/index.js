import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getAccessToken } from '@/api/request'

// 动态组件加载：使用 import.meta.glob 静态注册所有视图（Vite 标准做法，支持多级路径懒加载）
const Layout = () => import('@/layout/index.vue')
const viewModules = import.meta.glob('/src/views/**/*.vue')
const viewCache = {}

function loadView(component) {
  if (!component) {
    return () => import('@/views/error/404.vue')
  }
  const key = `/src/views/${component}.vue`
  if (!viewModules[key]) {
    console.warn(`[router] 未找到视图组件: ${key}`)
    return () => import('@/views/error/404.vue')
  }
  if (!viewCache[component]) {
    viewCache[component] = viewModules[key]
  }
  return viewCache[component]
}

// 后端 RouterVO -> Vue Router 路由记录
function toRoute(node) {
  const isLayout = node.component === 'Layout'
  const children = (node.children || []).map(toRoute)
  // 品类目录（component=Layout 且带 categoryCode）：M0 阶段尚无业务子页面时，
  // 自动注入"品类概览"默认页，避免点击菜单出现空白；M1 起后端挂载真实子路由后不再注入
  if (isLayout && node.meta?.categoryCode && children.length === 0) {
    children.push({
      path: '',
      name: `${node.name}-home`,
      component: loadView('category/home'),
      meta: { title: node.meta.title, categoryCode: node.meta.categoryCode }
    })
  }
  // 目录节点（component=Layout）不挂 component：由根 Layout 的 router-view 直接渲染其子页面，
  // 避免嵌套 Layout 导致侧边菜单重复渲染
  const record = {
    path: node.path,
    name: node.name,
    meta: { title: node.meta?.title, icon: node.meta?.icon, categoryCode: node.meta?.categoryCode },
    children
  }
  if (!isLayout) record.component = loadView(node.component)
  return record
}

const staticRoutes = [
  { path: '/login', component: () => import('@/views/login/index.vue') },
  { path: '/404', component: () => import('@/views/error/404.vue') },
  { path: '/scan/:code', component: () => import('@/views/scan/index.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes: staticRoutes
})

let dynamicAdded = false

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  const hasToken = getAccessToken()

  if (!hasToken) {
    // 消费者扫码溯源页：公开免登录
    if (to.path === '/login' || to.path.startsWith('/scan')) return true
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (to.path === '/login') {
    return { path: '/' }
  }

  if (!dynamicAdded) {
    try {
      if (!userStore.userInfo) {
        await userStore.fetchUserInfo()
      }
      // 动态路由挂到根 Layout 下
      const rootRoute = {
        path: '/',
        component: Layout,
        redirect: '/dashboard',
        children: userStore.routers.map(toRoute)
      }
      router.addRoute(rootRoute)
      // 兜底 404
      router.addRoute({ path: '/:pathMatch(.*)*', redirect: '/404' })
      dynamicAdded = true
      return { ...to, replace: true }
    } catch (e) {
      // 用户信息加载失败：清除登录态回登录页
      return { path: '/login' }
    }
  }
  return true
})

export default router
