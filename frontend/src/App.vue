<template>
  <div class="app-root">
    <!-- 冬日雪景画布：冰蓝渐变 + 光晕 + 雪山脉 + 飘雪 -->
    <div class="bg-decor" aria-hidden="true">
      <div class="glow glow-top"></div>
      <div class="glow glow-side"></div>
      <svg class="mountains" viewBox="0 0 1440 320" preserveAspectRatio="none">
        <path
          d="M0,238 L150,132 L320,214 L500,96 L680,190 L860,112 L1040,206 L1230,136 L1440,222 L1440,320 L0,320 Z"
          fill="#c3def0"
          opacity="0.8"
        />
        <path
          d="M0,284 L170,204 L360,262 L590,172 L820,246 L1010,192 L1230,258 L1440,224 L1440,320 L0,320 Z"
          fill="#d8ebf6"
          opacity="0.75"
        />
      </svg>
      <span class="snow s1">❄</span>
      <span class="snow s2">❅</span>
      <span class="snow s3">✦</span>
      <span class="snow s4">❄</span>
      <span class="snow s5">❅</span>
      <span class="snow s6">✦</span>
      <span class="snow s7">❄</span>
      <span class="snow s8">✻</span>
    </div>

    <div class="app-view">
      <router-view />
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.app-root {
  position: relative;
  min-height: 100%;
}

/* ---------- 冬日雪景画布（fixed，随视口不滚动） ---------- */
.bg-decor {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
  background: linear-gradient(
    180deg,
    #e4f1f9 0%,
    #edf6fb 38%,
    #f3fafd 72%,
    #f7fbfd 100%
  );
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.5;
}
.glow-top {
  width: 560px;
  height: 420px;
  left: -120px;
  top: -140px;
  background: radial-gradient(circle, #bfe0f4 0%, transparent 70%);
}
.glow-side {
  width: 520px;
  height: 480px;
  right: -140px;
  top: 30%;
  background: radial-gradient(circle, #d5ebf7 0%, transparent 70%);
}

/* 雪山脉剪影 */
.mountains {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 270px;
}

/* 飘雪：从顶飘落 */
.snow {
  position: absolute;
  top: -48px;
  color: rgba(93, 156, 207, 0.5);
  animation: snowfall linear infinite;
  will-change: transform, opacity;
}
.s1 {
  left: 8%;
  font-size: 18px;
  animation-duration: 16s;
  animation-delay: 0s;
}
.s2 {
  left: 24%;
  font-size: 12px;
  animation-duration: 21s;
  animation-delay: 4s;
}
.s3 {
  left: 41%;
  font-size: 15px;
  animation-duration: 18s;
  animation-delay: 9s;
}
.s4 {
  left: 57%;
  font-size: 11px;
  animation-duration: 24s;
  animation-delay: 2s;
}
.s5 {
  left: 68%;
  font-size: 20px;
  animation-duration: 17s;
  animation-delay: 7s;
}
.s6 {
  left: 79%;
  font-size: 13px;
  animation-duration: 22s;
  animation-delay: 12s;
}
.s7 {
  left: 88%;
  font-size: 16px;
  animation-duration: 19s;
  animation-delay: 5s;
}
.s8 {
  left: 94%;
  font-size: 12px;
  animation-duration: 26s;
  animation-delay: 14s;
}
@keyframes snowfall {
  0% {
    transform: translateY(0) translateX(0);
    opacity: 0;
  }
  10% {
    opacity: 0.85;
  }
  85% {
    opacity: 0.6;
  }
  100% {
    transform: translateY(112vh) translateX(36px);
    opacity: 0.25;
  }
}

/* 内容层浮在画布之上 */
.app-view {
  position: relative;
  z-index: 1;
  min-height: 100%;
}
</style>
