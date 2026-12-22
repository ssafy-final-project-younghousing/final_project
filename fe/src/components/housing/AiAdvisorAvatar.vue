<script setup>
defineProps({
  size: { type: Number, default: 56 },
  thinking: { type: Boolean, default: false },
  mood: { type: String, default: 'normal' }, // 'normal' | 'thinking' | 'focus' | 'happy'
})
</script>

<template>
  <span
    class="advisor-avatar"
    :class="{ 'is-thinking': thinking }"
    :style="{ width: size + 'px', height: size + 'px' }"
    aria-hidden="true"
  >
    <svg viewBox="0 0 120 120" fill="none" xmlns="http://www.w3.org/2000/svg">
      <defs>
        <radialGradient id="advBody" cx="38%" cy="30%" r="72%">
          <stop offset="0%" stop-color="#ffffff" />
          <stop offset="72%" stop-color="#eefbf6" />
          <stop offset="100%" stop-color="#d2f1e6" />
        </radialGradient>
        <linearGradient id="advRoof" x1="18" y1="18" x2="102" y2="62" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#58cca9" />
          <stop offset="100%" stop-color="#2fa282" />
        </linearGradient>
        <radialGradient id="advBlush" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stop-color="#ff8d7d" stop-opacity="0.6" />
          <stop offset="100%" stop-color="#ff8d7d" stop-opacity="0" />
        </radialGradient>
      </defs>

      <!-- 반짝이 별 -->
      <path
        class="adv-sparkle"
        d="M22 22C23 27 25 29 30 30C25 31 23 33 22 38C21 33 19 31 14 30C19 29 21 27 22 22Z"
        fill="#479cff"
      />

      <!-- 굴뚝 -->
      <rect x="78" y="24" width="13" height="22" rx="4.5" fill="url(#advRoof)" />

      <!-- 집 몸체 -->
      <path
        d="M26 56L60 28L94 56L98 91C98.8 98 93.4 104 86.4 104H33.6C26.6 104 21.2 98 22 91L26 56Z"
        fill="url(#advBody)"
      />

      <!-- 지붕 -->
      <path
        d="M19 59L55.5 28.5C58.1 26.3 61.9 26.3 64.5 28.5L101 59"
        stroke="url(#advRoof)"
        stroke-width="10.5"
        stroke-linecap="round"
        stroke-linejoin="round"
      />

      <!-- 발그레 볼 -->
      <ellipse cx="38" cy="76" rx="8" ry="5.5" fill="url(#advBlush)" />
      <ellipse cx="82" cy="76" rx="8" ry="5.5" fill="url(#advBlush)" />

      <!-- 눈 (표정 변화) -->
      <g v-if="mood === 'happy'">
        <path d="M40 67C42 62.5 50 62.5 52 67" stroke="#1e2430" stroke-width="3" stroke-linecap="round" />
        <path d="M68 67C70 62.5 78 62.5 80 67" stroke="#1e2430" stroke-width="3" stroke-linecap="round" />
      </g>
      <g v-else-if="mood === 'thinking'">
        <ellipse cx="48" cy="64" rx="4.2" ry="5.2" fill="#1e2430" />
        <circle cx="46.8" cy="62.2" r="1.5" fill="#ffffff" />
        <ellipse cx="76" cy="64" rx="4.2" ry="5.2" fill="#1e2430" />
        <circle cx="74.8" cy="62.2" r="1.5" fill="#ffffff" />
      </g>
      <g v-else>
        <ellipse cx="46" cy="66" rx="4.4" ry="5.5" fill="#1e2430" />
        <circle cx="44.5" cy="64" r="1.6" fill="#ffffff" />
        <ellipse cx="74" cy="66" rx="4.4" ry="5.5" fill="#1e2430" />
        <circle cx="72.5" cy="64" r="1.6" fill="#ffffff" />
      </g>

      <!-- 얇고 귀여운 동그란 안경 -->
      <circle cx="46" cy="66" r="11" stroke="#2a8c70" stroke-width="2.2" fill="#ffffff" fill-opacity="0.22" />
      <circle cx="74" cy="66" r="11" stroke="#2a8c70" stroke-width="2.2" fill="#ffffff" fill-opacity="0.22" />
      <path d="M57 66H63" stroke="#2a8c70" stroke-width="2.2" stroke-linecap="round" />

      <!-- 입 (표정 변화) -->
      <circle v-if="mood === 'thinking'" cx="60" cy="80" r="3.2" fill="#1c5c4b" />
      <path
        v-else-if="mood === 'happy'"
        d="M52 77C54.5 84 65.5 84 68 77"
        stroke="#1c5c4b"
        stroke-width="3.2"
        stroke-linecap="round"
      />
      <path
        v-else
        d="M54 78C56 82.5 64 82.5 66 78"
        stroke="#1c5c4b"
        stroke-width="3"
        stroke-linecap="round"
      />
    </svg>
  </span>
</template>

<style scoped>
.advisor-avatar {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}
.advisor-avatar svg {
  width: 100%;
  height: 100%;
}
.advisor-avatar.is-thinking svg {
  animation: adv-bob 3.4s ease-in-out infinite;
}
.adv-sparkle {
  transform-origin: 22px 30px;
  animation: adv-twinkle 2.8s ease-in-out infinite;
}
@keyframes adv-bob {
  0%,
  100% {
    transform: translateY(0px);
  }
  50% {
    transform: translateY(-3px);
  }
}
@keyframes adv-twinkle {
  0%,
  100% {
    transform: scale(1);
    opacity: 0.85;
  }
  50% {
    transform: scale(1.2);
    opacity: 1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .advisor-avatar.is-thinking svg,
  .adv-sparkle {
    animation: none !important;
  }
}
</style>
