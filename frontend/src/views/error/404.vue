<template>
  <div class="not-found">
    <div class="code">404</div>
    <div class="text">页面不存在或无权访问</div>
    <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
  </div>
</template>

<script setup>
</script>

<style scoped>
.not-found {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
}
.code {
  font-size: 64px;
  font-weight: 700;
  color: #c0d2e0;
}
.text {
  color: #5b7385;
  margin-bottom: 8px;
}
</style>
