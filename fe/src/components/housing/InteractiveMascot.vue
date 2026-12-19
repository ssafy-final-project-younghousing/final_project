<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const root = ref(null)
const pupil = ref({ x: 0, y: 0 })
const parallax = ref({ x: 0, y: 0 })
const activeHouse = ref(null)
const waving = ref(false)
let waveTimer = null

const labels = {
  villa: '실거래 시세 비교',
  tower: '월 부담 계산',
  mint: '맞춤 주거 지원',
  coral: '안심 계약·반환',
  main: '안녕! 같이 집을 골라볼까요?',
}

function handlePointerMove(event) {
  if (!root.value) return
  const rect = root.value.getBoundingClientRect()
  const cx = rect.left + rect.width / 2
  const cy = rect.top + rect.height / 2
  const dx = event.clientX - cx
  const dy = event.clientY - cy
  const dist = Math.hypot(dx, dy) || 1
  const ratio = Math.min(1, dist / 260)
  const nx = (dx / dist) * ratio
  const ny = (dy / dist) * ratio

  pupil.value = { x: nx * 4.2, y: ny * 3.2 }
  parallax.value = { x: nx * 7, y: ny * 4.5 }
}

function handlePointerLeave() {
  pupil.value = { x: 0, y: 0 }
  parallax.value = { x: 0, y: 0 }
  activeHouse.value = null
}

function triggerWave() {
  activeHouse.value = 'main'
  waving.value = true
  clearTimeout(waveTimer)
  waveTimer = setTimeout(() => {
    waving.value = false
  }, 900)
}

function go(routeName) {
  router.push({ name: routeName })
}

const eyeTransform = computed(
  () => `translate(${pupil.value.x.toFixed(2)}px, ${pupil.value.y.toFixed(2)}px)`,
)
const backLayerTransform = computed(
  () => `translate(${(-parallax.value.x * 0.5).toFixed(2)}px, ${(-parallax.value.y * 0.4).toFixed(2)}px)`,
)
const midLayerTransform = computed(
  () => `translate(${(parallax.value.x * 0.35).toFixed(2)}px, ${(parallax.value.y * 0.25).toFixed(2)}px)`,
)
const frontLayerTransform = computed(
  () => `translate(${(parallax.value.x * 0.7).toFixed(2)}px, ${(parallax.value.y * 0.5).toFixed(2)}px)`,
)

onMounted(() => {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  window.addEventListener('pointermove', handlePointerMove, { passive: true })
  window.addEventListener('blur', handlePointerLeave)
})

onBeforeUnmount(() => {
  window.removeEventListener('pointermove', handlePointerMove)
  window.removeEventListener('blur', handlePointerLeave)
  clearTimeout(waveTimer)
})
</script>

<template>
  <div ref="root" class="town-canvas" @mouseleave="activeHouse = null">
    <transition name="bubble-pop">
      <div v-if="activeHouse" class="town-bubble" role="status">
        {{ labels[activeHouse] }}
      </div>
    </transition>

    <svg
      class="town-svg"
      :class="{ 'is-waving': waving }"
      viewBox="0 0 460 270"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      role="img"
      aria-label="여러 집 캐릭터가 모인 주거안심 AI 비서 동네"
    >
      <defs>
        <!-- 배경과 자연스럽게 녹아드는 방사형 오라 -->
        <radialGradient id="ambientAura" cx="50%" cy="56%" r="48%">
          <stop offset="0%" stop-color="#e4edff" stop-opacity="0.85" />
          <stop offset="58%" stop-color="#f2f6ff" stop-opacity="0.45" />
          <stop offset="100%" stop-color="#ffffff" stop-opacity="0" />
        </radialGradient>

        <!-- 3D 클레이 그라데이션들 -->
        <radialGradient id="clayCream" cx="38%" cy="28%" r="72%">
          <stop offset="0%" stop-color="#fffcf7" />
          <stop offset="68%" stop-color="#f9ecd9" />
          <stop offset="100%" stop-color="#e7d6be" />
        </radialGradient>
        <linearGradient id="clayNavy" x1="150" y1="70" x2="290" y2="150" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#3c6099" />
          <stop offset="52%" stop-color="#223b66" />
          <stop offset="100%" stop-color="#172a4a" />
        </linearGradient>
        <linearGradient id="clayBlue" x1="0" y1="0" x2="90" y2="90" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#6b93ff" />
          <stop offset="100%" stop-color="#3a63db" />
        </linearGradient>
        <radialGradient id="clayBlueBody" cx="35%" cy="25%" r="75%">
          <stop offset="0%" stop-color="#ffffff" />
          <stop offset="70%" stop-color="#eef4ff" />
          <stop offset="100%" stop-color="#d8e5ff" />
        </radialGradient>
        <radialGradient id="clayTowerBody" cx="35%" cy="20%" r="80%">
          <stop offset="0%" stop-color="#ffffff" />
          <stop offset="70%" stop-color="#f3f5ff" />
          <stop offset="100%" stop-color="#dde4fb" />
        </radialGradient>
        <linearGradient id="clayMintRoof" x1="0" y1="0" x2="70" y2="40" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#58cca9" />
          <stop offset="100%" stop-color="#2fa282" />
        </linearGradient>
        <radialGradient id="clayMintBody" cx="35%" cy="25%" r="75%">
          <stop offset="0%" stop-color="#ffffff" />
          <stop offset="70%" stop-color="#eefbf6" />
          <stop offset="100%" stop-color="#d2f1e6" />
        </radialGradient>
        <linearGradient id="clayCoralRoof" x1="0" y1="0" x2="70" y2="40" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#ff9b82" />
          <stop offset="100%" stop-color="#e36d52" />
        </linearGradient>
        <radialGradient id="clayCoralBody" cx="35%" cy="25%" r="75%">
          <stop offset="0%" stop-color="#ffffff" />
          <stop offset="70%" stop-color="#fff4f0" />
          <stop offset="100%" stop-color="#fadcd2" />
        </radialGradient>
        <linearGradient id="clayKey" x1="172" y1="150" x2="252" y2="195" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stop-color="#ffe066" />
          <stop offset="60%" stop-color="#ffb81c" />
          <stop offset="100%" stop-color="#e09100" />
        </linearGradient>
        <radialGradient id="clayBlush" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stop-color="#ff8d7d" stop-opacity="0.65" />
          <stop offset="100%" stop-color="#ff8d7d" stop-opacity="0" />
        </radialGradient>
        <filter id="clayDrop" x="-16%" y="-16%" width="132%" height="140%">
          <feDropShadow dx="0" dy="10" stdDeviation="8" flood-color="#1b3054" flood-opacity="0.14" />
        </filter>
        <filter id="claySoft" x="-14%" y="-14%" width="128%" height="136%">
          <feDropShadow dx="0" dy="7" stdDeviation="6" flood-color="#223b66" flood-opacity="0.1" />
        </filter>
      </defs>

      <!-- 틀 없이 배경과 자연스럽게 이어지는 소프트 오라 -->
      <ellipse cx="230" cy="150" rx="215" ry="118" fill="url(#ambientAura)" />

      <!-- 바닥 접지 그림자들 -->
      <ellipse cx="94" cy="212" rx="44" ry="9" fill="#c7d8f8" opacity="0.55" />
      <ellipse cx="366" cy="212" rx="44" ry="9" fill="#c7d8f8" opacity="0.55" />
      <ellipse cx="230" cy="232" rx="68" ry="13" fill="#b7ccf5" opacity="0.6" />

      <!-- 뒤쪽 이웃 집들 -->
      <g class="layer-smooth" :style="{ transform: backLayerTransform }">
        <!-- 1. 좌측 뒤: 블루 빌라 (클릭 시 집 찾기) -->
        <g
          class="house-interactive"
          transform="translate(46, 108)"
          filter="url(#claySoft)"
          tabindex="0"
          role="button"
          aria-label="실거래 시세 비교로 이동"
          @mouseenter="activeHouse = 'villa'"
          @focus="activeHouse = 'villa'"
          @click="go('homes')"
          @keydown.enter="go('homes')"
        >
          <g class="house-hop">
            <rect x="12" y="34" width="76" height="68" rx="18" fill="url(#clayBlueBody)" />
            <path d="M4 42L50 6L96 42" stroke="url(#clayBlue)" stroke-width="13" stroke-linecap="round" stroke-linejoin="round" />
            <rect x="24" y="50" width="18" height="18" rx="6" fill="#d9e6ff" />
            <rect x="58" y="50" width="18" height="18" rx="6" fill="#fff0be" />
            <rect x="41" y="78" width="18" height="24" rx="8" fill="#c8dbff" />
          </g>
        </g>

        <!-- 2. 우측 뒤: 오피스텔 타워 (클릭 시 월 부담 계산) -->
        <g
          class="house-interactive"
          transform="translate(320, 72)"
          filter="url(#claySoft)"
          tabindex="0"
          role="button"
          aria-label="월 부담 계산으로 이동"
          @mouseenter="activeHouse = 'tower'"
          @focus="activeHouse = 'tower'"
          @click="go('expense-calculator')"
          @keydown.enter="go('expense-calculator')"
        >
          <g class="house-hop">
            <rect x="10" y="20" width="76" height="118" rx="20" fill="url(#clayTowerBody)" />
            <rect x="22" y="10" width="52" height="14" rx="7" fill="#3157e8" />
            <rect x="24" y="38" width="16" height="15" rx="5" fill="#ffe699" />
            <rect x="56" y="38" width="16" height="15" rx="5" fill="#dce6ff" />
            <rect x="24" y="62" width="16" height="15" rx="5" fill="#dce6ff" />
            <rect x="56" y="62" width="16" height="15" rx="5" fill="#ffe699" />
            <rect x="24" y="86" width="16" height="15" rx="5" fill="#dce6ff" />
            <rect x="56" y="86" width="16" height="15" rx="5" fill="#dce6ff" />
            <rect x="38" y="112" width="20" height="26" rx="8" fill="#c8d7fb" />
          </g>
        </g>
      </g>

      <!-- 중간 이웃 집들 -->
      <g class="layer-smooth" :style="{ transform: midLayerTransform }">
        <!-- 3. 좌측 앞: 민트 지붕 집 (클릭 시 맞춤 지원) -->
        <g
          class="house-interactive"
          transform="translate(100, 152)"
          filter="url(#claySoft)"
          tabindex="0"
          role="button"
          aria-label="맞춤 주거 지원으로 이동"
          @mouseenter="activeHouse = 'mint'"
          @focus="activeHouse = 'mint'"
          @click="go('support-profile')"
          @keydown.enter="go('support-profile')"
        >
          <g class="house-hop">
            <rect x="8" y="24" width="60" height="50" rx="16" fill="url(#clayMintBody)" />
            <path d="M3 29L38 4L73 29" stroke="url(#clayMintRoof)" stroke-width="11" stroke-linecap="round" stroke-linejoin="round" />
            <!-- 발그레 볼 -->
            <ellipse cx="20" cy="54" rx="5.5" ry="3.5" fill="url(#clayBlush)" />
            <ellipse cx="56" cy="54" rx="5.5" ry="3.5" fill="url(#clayBlush)" />
            <!-- 마우스 시선 추적하는 귀여운 눈 -->
            <g class="eye-track" :style="{ transform: eyeTransform }">
              <ellipse cx="28" cy="46" rx="3.2" ry="4" fill="#1e2430" />
              <circle cx="27" cy="44.5" r="1.2" fill="#ffffff" />
              <ellipse cx="48" cy="46" rx="3.2" ry="4" fill="#1e2430" />
              <circle cx="47" cy="44.5" r="1.2" fill="#ffffff" />
            </g>
            <!-- 얇고 귀여운 동그란 안경 -->
            <circle cx="28" cy="46" r="7.5" stroke="#2a8c70" stroke-width="1.6" fill="#ffffff" fill-opacity="0.2" />
            <circle cx="48" cy="46" r="7.5" stroke="#2a8c70" stroke-width="1.6" fill="#ffffff" fill-opacity="0.2" />
            <path d="M35.5 46H40.5" stroke="#2a8c70" stroke-width="1.6" stroke-linecap="round" />
            <!-- 귀여운 미소 -->
            <path d="M34.5 55.5C36 58.2 40 58.2 41.5 55.5" stroke="#1e6b55" stroke-width="2.2" stroke-linecap="round" />
          </g>
        </g>

        <!-- 4. 우측 앞: 코랄 지붕 집 (클릭 시 내 계약) -->
        <g
          class="house-interactive"
          transform="translate(290, 154)"
          filter="url(#claySoft)"
          tabindex="0"
          role="button"
          aria-label="내 계약으로 이동"
          @mouseenter="activeHouse = 'coral'"
          @focus="activeHouse = 'coral'"
          @click="go('leases')"
          @keydown.enter="go('leases')"
        >
          <g class="house-hop">
            <rect x="6" y="22" width="58" height="48" rx="16" fill="url(#clayCoralBody)" />
            <path d="M2 27L35 4L68 27" stroke="url(#clayCoralRoof)" stroke-width="11" stroke-linecap="round" stroke-linejoin="round" />
            <rect x="18" y="36" width="13" height="13" rx="5" fill="#fff0be" />
            <rect x="39" y="36" width="13" height="13" rx="5" fill="#fbd3c7" />
            <rect x="28" y="54" width="14" height="16" rx="6" fill="#f7c5b6" />
          </g>
        </g>
      </g>

      <!-- 중앙 주인공: 3D 클레이 주거안심 AI 비서 -->
      <g
        class="layer-smooth house-interactive"
        :style="{ transform: frontLayerTransform }"
        tabindex="0"
        role="button"
        aria-label="주거안심 AI 비서 캐릭터와 인사하기"
        @mouseenter="triggerWave"
        @focus="triggerWave"
        @click="triggerWave"
        @keydown.enter="triggerWave"
      >
        <!-- 반짝이는 파란 별 -->
        <g class="mascot-sparkle">
          <path
            d="M158 64C159.5 72 162.8 75.2 170.5 76.5C162.8 77.8 159.5 81 158 89C156.5 81 153.2 77.8 145.5 76.5C153.2 75.2 156.5 72 158 64Z"
            fill="#479cff"
          />
        </g>

        <g class="mascot-float" filter="url(#clayDrop)">
          <!-- 굴뚝 -->
          <rect x="148" y="34" width="28" height="44" rx="9" fill="url(#clayNavy)" />

          <!-- 집 몸체 -->
          <path
            d="M38 96L110 38L182 96L190 168C191.5 182 180.5 194 166.5 194H53.5C39.5 194 28.5 182 30 168L38 96Z"
            fill="url(#clayCream)"
          />

          <!-- 지붕 -->
          <path
            d="M24 102L101 38C106.2 33.7 113.8 33.7 119 38L196 102"
            stroke="url(#clayNavy)"
            stroke-width="21"
            stroke-linecap="round"
            stroke-linejoin="round"
          />

          <!-- 발그레 볼 -->
          <ellipse cx="64" cy="116" rx="16" ry="11" fill="url(#clayBlush)" />
          <ellipse cx="156" cy="116" rx="16" ry="11" fill="url(#clayBlush)" />

          <!-- 눈 (마우스 시선 추적 + 깜빡임) -->
          <g class="mascot-eyes">
            <g :style="{ transform: eyeTransform }" class="eye-track">
              <ellipse cx="82" cy="100" rx="7.8" ry="9.8" fill="#1e2430" />
              <circle cx="79.5" cy="96.5" r="2.7" fill="#ffffff" />
            </g>
            <g :style="{ transform: eyeTransform }" class="eye-track">
              <ellipse cx="138" cy="100" rx="7.8" ry="9.8" fill="#1e2430" />
              <circle cx="135.5" cy="96.5" r="2.7" fill="#ffffff" />
            </g>
          </g>

          <!-- 미소 -->
          <path
            d="M100 109C102.5 117 117.5 117 120 109"
            stroke="#223b66"
            stroke-width="5.2"
            stroke-linecap="round"
          />

          <!-- 노란 하트 열쇠 + 양손 -->
          <g class="mascot-key-group">
            <path
              d="M84 128C69.6 128 58 139.6 58 154C58 168.4 69.6 180 84 180C95.4 180 105.1 172.7 108.6 162.5H122V173.5C122 176.8 124.7 179.5 128 179.5H133C136.3 179.5 139 176.8 139 173.5V162.5H144V172.5C144 175.8 146.7 178.5 150 178.5H155C158.3 178.5 161 175.8 161 172.5V152.5C161 148.6 157.9 145.5 154 145.5H108.6C105.1 135.3 95.4 128 84 128Z"
              fill="url(#clayKey)"
            />
            <path
              d="M84 166C84 166 72 158.8 72 151.3C72 147.6 74.9 144.8 78.4 144.8C80.8 144.8 82.9 146.1 84 148C85.1 146.1 87.2 144.8 89.6 144.8C93.1 144.8 96 147.6 96 151.3C96 158.8 84 166 84 166Z"
              fill="#ffffff"
            />
            <path
              d="M36 140C41 154 53 160 66 158C72 157 75 151 73 145C71 139 64 137 56 139"
              fill="#f8ead6"
              stroke="#e6d3ba"
              stroke-width="2"
              stroke-linecap="round"
            />
            <path
              d="M184 140C179 154 167 160 154 158C148 157 145 151 147 145C149 139 156 137 164 139"
              fill="#f8ead6"
              stroke="#e6d3ba"
              stroke-width="2"
              stroke-linecap="round"
            />
          </g>
        </g>
      </g>
    </svg>
  </div>
</template>

<style scoped>
.town-canvas {
  position: relative;
  flex: none;
  width: min(100%, 440px);
  user-select: none;
}
.town-bubble {
  position: absolute;
  top: 4px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 2;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(25, 31, 40, 0.88);
  color: #ffffff;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  pointer-events: none;
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.14);
}
.bubble-pop-enter-active,
.bubble-pop-leave-active {
  transition:
    opacity 0.18s ease,
    transform 0.18s ease;
}
.bubble-pop-enter-from,
.bubble-pop-leave-to {
  opacity: 0;
  transform: translate(-50%, 6px);
}
.town-svg {
  display: block;
  width: 100%;
  height: auto;
  overflow: visible;
}
.layer-smooth {
  transition: transform 0.18s ease-out;
}
.house-interactive {
  cursor: pointer;
  outline: none;
}
.house-hop {
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
  transform-box: fill-box;
  transform-origin: center bottom;
}
.house-interactive:hover .house-hop,
.house-interactive:focus-visible .house-hop {
  transform: translateY(-4px) scale(1.02);
}
.eye-track {
  transition: transform 0.1s ease-out;
}
.mascot-float {
  animation: mascot-float 4.2s ease-in-out infinite;
}
.mascot-eyes {
  animation: mascot-blink 4.8s ease-in-out infinite;
  transform-origin: 110px 100px;
}
.mascot-sparkle {
  animation: mascot-twinkle 3.2s ease-in-out infinite;
  transform-origin: 158px 76px;
}
.mascot-key-group {
  transform-origin: 110px 155px;
}
.town-svg.is-waving .mascot-key-group {
  animation: mascot-wave 0.75s ease-in-out;
}

@keyframes mascot-float {
  0%,
  100% {
    transform: translate(146px, 68px) scale(0.76);
  }
  50% {
    transform: translate(146px, 62px) scale(0.76);
  }
}
@keyframes mascot-blink {
  0%,
  92%,
  100% {
    transform: scaleY(1);
  }
  96% {
    transform: scaleY(0.12);
  }
}
@keyframes mascot-twinkle {
  0%,
  100% {
    transform: scale(1) rotate(0deg);
    opacity: 0.9;
  }
  50% {
    transform: scale(1.2) rotate(12deg);
    opacity: 1;
  }
}
@keyframes mascot-wave {
  0% {
    transform: rotate(0deg) translateY(0);
  }
  25% {
    transform: rotate(-7deg) translateY(-4px);
  }
  55% {
    transform: rotate(6deg) translateY(-3px);
  }
  80% {
    transform: rotate(-3deg) translateY(-1px);
  }
  100% {
    transform: rotate(0deg) translateY(0);
  }
}

@media (max-width: 720px) {
  .town-canvas {
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .mascot-float,
  .mascot-eyes,
  .mascot-sparkle,
  .town-svg.is-waving .mascot-key-group {
    animation: none !important;
  }
  .layer-smooth,
  .eye-track,
  .house-hop {
    transition: none !important;
  }
}
</style>
