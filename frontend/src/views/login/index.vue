<template>
  <div class="login-page">
    <div class="glow glow-a"></div>
    <div class="glow glow-b"></div>
    <div class="login-wrap">
      <div class="login-brand">
        <div class="brand-badge">❄</div>
        <div class="brand-title">多品类冷链运输系统</div>
        <div class="brand-sub">Cold Chain Transportation System</div>
      </div>

      <div class="login-card">
        <div class="login-greet">欢迎回来</div>
        <div class="login-sub">登录以继续您的冷链管理工作</div>
        <el-form ref="formRef" :model="form" :rules="rules" size="large">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              show-password
              :prefix-icon="Lock"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form>
        <div class="login-tip">演示账号：admin / 123456 · driver1 / 123456</div>
      </div>

      <div class="login-foot">M3 · 食品溯源已上线 · 公共底座 + 品类可插拔</div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/')
  } catch (e) {
    // 错误已由拦截器提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: transparent; /* 透出 App 通体画布（渐变 + 山脉剪影） */
}

/* 装饰光晕：淡青蓝 / 薄荷绿 */
.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
  pointer-events: none;
}
.glow-a {
  width: 420px;
  height: 420px;
  left: -80px;
  top: -60px;
  background: radial-gradient(circle, #8fd8e4 0%, transparent 70%);
}
.glow-b {
  width: 460px;
  height: 460px;
  right: -100px;
  bottom: -80px;
  background: radial-gradient(circle, #9ae3cd 0%, transparent 70%);
}

.login-wrap {
  position: relative;
  z-index: 1;
  width: 400px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.login-brand {
  text-align: center;
  margin-bottom: 28px;
}
.brand-badge {
  width: 60px;
  height: 60px;
  margin: 0 auto 14px;
  border-radius: 20px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12px 28px rgba(53, 181, 200, 0.32);
}
.brand-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-main);
  letter-spacing: 0.5px;
}
.brand-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-sub);
  letter-spacing: 1px;
  text-transform: uppercase;
}

.login-card {
  width: 100%;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(227, 240, 241, 0.9);
  border-radius: 22px;
  padding: 32px 34px 26px;
  box-sizing: border-box;
  box-shadow: 0 18px 48px rgba(53, 181, 200, 0.12);
}
.login-greet {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-main);
}
.login-sub {
  margin: 6px 0 24px;
  font-size: 13px;
  color: var(--text-sub);
}
.login-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  border-radius: 10px;
  background: var(--brand-gradient);
  border: none;
  box-shadow: 0 8px 20px rgba(53, 181, 200, 0.28);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.login-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 26px rgba(53, 181, 200, 0.36);
}
.login-tip {
  margin-top: 16px;
  text-align: center;
  font-size: 12px;
  color: var(--text-faint);
}
.login-foot {
  margin-top: 22px;
  font-size: 12px;
  color: var(--text-faint);
  letter-spacing: 0.5px;
}
</style>
