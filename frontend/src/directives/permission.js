import { useUserStore } from '@/stores/user'

/**
 * v-permission 按钮级权限指令
 * 用法：<el-button v-permission="'system:user:add'">新增</el-button>
 * 与服务端 @PreAuthorize 双重控制
 */
export default {
  mounted(el, binding) {
    const { value } = binding
    if (!value) return
    const perms = useUserStore().perms
    if (!perms.includes(value)) {
      el.parentNode && el.parentNode.removeChild(el)
    }
  }
}
