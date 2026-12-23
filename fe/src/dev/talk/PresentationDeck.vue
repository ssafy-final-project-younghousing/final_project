<script setup>
function bindFrameKeys(event) {
  const frame = event.target
  // 카카오 등 외부 페이지에는 키보드 이벤트를 연결하지 않는다.
  frame.contentDocument?.defaultView?.addEventListener('keydown', key)
}
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { slides, milestones } from './slides.js'
const index = ref(0),
  scale = ref(1)
const slide = computed(() => slides[index.value])
const stages = [
  ['Vercel', 'Vue 웹 화면'],
  ['Render', 'Spring Boot API'],
  ['TiDB', 'MySQL 호환 데이터베이스'],
]
const plan = [
  ['01', 'API 응답 정리', '목록에 필요한 조건과 추천 이유만 전달'],
  ['02', '맞춤 순위 개선', '필수 조건 확인 후 적합도순으로 정렬'],
  ['03', '모바일 UI 개선', '추천 이유와 확인할 조건을 먼저 표시'],
]
function resize() {
  scale.value = Math.min((innerHeight - 202) / 844, (innerWidth - 64) / 390, 1)
}
function move(n) {
  index.value = Math.max(0, Math.min(n, slides.length - 1))
}
function key(e) {
  if (
    e.altKey ||
    e.ctrlKey ||
    e.metaKey ||
    e.target.closest('input,textarea,select,[contenteditable]')
  )
    return
  if (e.key === 'ArrowRight') move(index.value + 1)
  if (e.key === 'ArrowLeft') move(index.value - 1)
  if (e.key === 'Home') move(0)
  if (e.key === 'End') move(slides.length - 1)
}
function fullscreen() {
  if (document.fullscreenElement) document.exitFullscreen()
  else document.documentElement.requestFullscreen()
}
onMounted(() => {
  resize()
  window.addEventListener('resize', resize)
  window.addEventListener('keydown', key)
})
onUnmounted(() => {
  window.removeEventListener('resize', resize)
  window.removeEventListener('keydown', key)
})
</script>
<template>
  <main :style="{ '--s': Math.max(0.46, scale) }">
    <header>
      <b>주거안심 AI 비서</b><span>{{ slide.time }}</span>
    </header>
    <section :key="index" :class="{ wide: !slide.image && !slide.path }">
      <article aria-live="polite">
        <div class="label">{{ String(index + 1).padStart(2, '0') }}　{{ slide.label }}</div>
        <h1>
          {{ slide.title }}<strong :class="{ big: slide.chart }">{{ slide.focus }}</strong>
        </h1>
        <p>{{ slide.body }}</p>
        <div v-for="[label, value] in slide.rows" :key="label" class="row">
          {{ label }}<b>{{ value }}</b>
        </div>
        <div v-if="slide.steps" class="steps">
          <b v-for="step in slide.steps" :key="step">{{ step }}</b>
        </div>
      </article>
      <figure v-if="slide.image || slide.path">
        <div class="phone">
          <img v-if="slide.image" :src="slide.image" :alt="slide.label + ' 모바일 화면'" />
          <iframe
            v-else
            name="housing-talk"
            :src="slide.path"
            :title="slide.label"
            @load="bindFrameKeys"
          ></iframe>
        </div>
        <figcaption>
          {{ slide.path ? '실제 계정 · 변경 사항이 서버에 저장됩니다' : '모바일 웹 캡처 · 로컬 시연' }}
        </figcaption>
      </figure>
      <div v-else-if="slide.chart">
        <b>영역별 종료 이슈 수</b>
        <div v-for="[label, count] in milestones" :key="label" class="bar">
          {{ label }}
          <div><i :style="{ width: (count / 6) * 100 + '%' }"></i></div>
          <b>{{ count }}건</b>
        </div>
      </div>
      <div v-else-if="slide.infra" class="stack">
        <div v-for="[name, role] in stages" :key="name">
          <b>{{ name }}</b>{{ role }}
        </div>
      </div>
      <div v-else>
        <div v-for="[num, name, detail] in plan" :key="num" class="next">
          <b>{{ num }}　{{ name }}</b
          >{{ detail }}
        </div>
      </div>
    </section>
    <footer>
      <button :disabled="!index" @click="move(index - 1)">← 이전</button>
      <span>{{ index + 1 }} / {{ slides.length }}</span>
      <button @click="move(index === slides.length - 1 ? 0 : index + 1)">
        {{ index === slides.length - 1 ? '처음으로' : '다음 →' }}
      </button>
      <button @click="fullscreen">전체 화면</button>
    </footer>
    <progress :value="index + 1" :max="slides.length" aria-label="발표 진행"></progress>
  </main>
</template>
<style scoped>
main {
  font:
    500 18px/1.5 'Pretendard',
    'Apple SD Gothic Neo',
    sans-serif;
  color: #111113;
  word-break: keep-all;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.025em;
  background: white;
}
header,
footer,
section,
.row,
.steps,
.stack div {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
header,
footer {
  height: 64px;
  padding: 0 5vw;
  font-size: 16px;
  color: #49536a;
}
header {
  border-bottom: 1px solid #eee;
}
section {
  min-height: calc(100dvh - 132px);
  width: min(84vw, 1320px);
  margin: auto;
  gap: 4vw;
  animation: enter 0.38s ease-out;
}
article {
  width: 58%;
}
.wide article {
  width: 50%;
}
.wide > div {
  width: 44%;
}
.label,
strong,
.next b,
.stack b {
  color: #0766da;
}
.label {
  font-weight: 750;
  font-size: clamp(18px, 1.6vw, 26px);
}
h1 {
  font-size: min(4vw, 7vh, 66px);
  line-height: 1.22;
  letter-spacing: -0.055em;
  margin: 0.44em 0;
}
strong {
  display: block;
  font-weight: 800;
}
.big {
  font-size: 2.25em;
}
p {
  font-size: clamp(18px, 1.68vw, 29px);
  line-height: 1.58;
  color: #485063;
  max-width: 27em;
  margin: 0 0 1.4em;
}
.row,
.steps,
.bar,
.next,
.stack div {
  border-top: 1px solid #dfe3ec;
  padding: 0.55em 0;
  font-size: clamp(17px, 1.6vw, 26px);
}
.row,
.steps {
  max-width: 25em;
}
.steps b + b:before {
  content: '→';
  margin-right: 2vw;
  color: #0766da;
}
figure {
  margin: 0 auto;
  text-align: center;
}
.phone {
  width: calc(390px * var(--s));
  height: calc(844px * var(--s));
  border: 9px solid #151619;
  box-shadow:
    0 0 0 2px #858993,
    0 18px 42px #23386f22;
  border-radius: calc(44px * var(--s));
  overflow: hidden;
  background: white;
}
iframe,
img {
  width: 390px;
  height: 844px;
  border: 0;
  transform-origin: top left;
  transform: scale(var(--s));
  display: block;
}
figcaption {
  margin-top: 13px;
  font-size: 14px;
  color: #535c70;
}
.bar {
  display: grid;
  grid-template-columns: 45% 1fr 3em;
  align-items: center;
}
.bar b {
  text-align: right;
}
.bar i {
  display: block;
  height: 0.65em;
  background: #0766da;
  transform-origin: left;
  animation: grow 0.7s ease-out;
}
.next b {
  display: block;
  font-size: 1.25em;
  margin-bottom: 0.25em;
}
.stack div {
  position: relative;
  padding: 1em 0;
}
.stack b {
  font-size: 1.4em;
}
.stack div + div:before {
  position: absolute;
  content: '↓ ↑';
  top: -0.85em;
  left: 36%;
  background: white;
  color: #0766da;
  padding: 0 0.5em;
}
footer {
  justify-content: center;
  gap: 1.3vw;
}
button {
  font: inherit;
  background: #f1f4fa;
  color: #232e47;
  min-height: 44px;
  padding: 0 1em;
  border: 0;
  border-radius: 24px;
  cursor: pointer;
}
button:nth-of-type(2) {
  background: #111113;
  color: white;
}
button:disabled {
  opacity: 0.45;
}
progress {
  position: fixed;
  bottom: 0;
  width: 100%;
  height: 4px;
  accent-color: #0766da;
}
@keyframes enter {
  from {
    opacity: 0.1;
    transform: translateY(8px);
  }
}
@keyframes grow {
  from {
    transform: scaleX(0);
  }
}
@media (prefers-reduced-motion: reduce) {
  section,
  .bar i {
    animation: none;
  }
}
@media (max-width: 800px) {
  section {
    flex-direction: column;
    justify-content: center;
    padding: 28px 0;
    width: 90vw;
  }
  article,
  .wide article,
  .wide > div {
    width: 100%;
  }
  h1 {
    font-size: max(22px, 7vw);
  }
  footer {
    position: sticky;
    bottom: 0;
    background: white;
    padding: 0;
    font-size: 14px;
  }
  button {
    padding: 0 0.6em;
  }
  header {
    height: 46px;
  }
}
@media print {
  footer,
  progress {
    display: none;
  }
}
</style>
