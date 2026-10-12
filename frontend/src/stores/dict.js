import { defineStore } from 'pinia'
import { listDictData } from '@/api/system'

/**
 * 字典数据 Store：按字典类型懒加载（Promise 缓存 + 页面间共享），
 * 业务页面下拉/状态列统一从字典加载，改动字典配置无需改代码发版。
 */
export const useDictStore = defineStore('dict', {
  state: () => ({
    loaded: {}, // dictType -> true
    options: {}, // dictType -> [{dictType, dictLabel, dictValue, sort, status}]
    loading: {} // dictType -> Promise
  }),
  actions: {
    /** 加载一个或多个字典类型的数据项（幂等，重复调用不重复请求） */
    load(types) {
      const arr = Array.isArray(types) ? types : [types]
      arr.forEach((t) => {
        if (!t || this.loaded[t] || this.loading[t]) return
        this.loading[t] = listDictData(t)
          .then((res) => {
            this.options[t] = (res.data || [])
              .filter((d) => d.status === 1 || d.status === undefined || d.status === null)
              .sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))
            this.loaded[t] = true
            return this.options[t]
          })
          .catch((e) => {
            // 接口失败不置 loaded，允许下次重试
            console.warn(`[dict] 加载 ${t} 失败`, e)
            return []
          })
          .finally(() => {
            this.loading[t] = null
          })
      })
    }
  },
  getters: {
    /** 取某类型的数据项列表（未加载时为空数组，配合 load 使用） */
    getOptions: (state) => (type) => state.options[type] || [],
    /** 值 -> 显示标签；找不到时原样显示（- 表示空值） */
    getLabel: (state) => (type, value) => {
      if (value === null || value === undefined || value === '') return '-'
      const list = state.options[type] || []
      const hit = list.find((d) => String(d.dictValue) === String(value))
      return hit ? hit.dictLabel : String(value)
    }
  }
})
