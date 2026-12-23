<script setup>
import { ref } from 'vue'
defineProps({
  currentZoom: Number,
  lod: Object,
  hud: Object,
  clientHitRate: Number,
  styleMode: String,
})
defineEmits(['changeStyle'])
const hexVisible = defineModel('hexVisible', { type: Boolean })
const hudVisible = ref(false)
const styleOptions = [
  ['liberty', '벡터'],
  ['osm-detail', 'OSM 상세'],
  ['positron', '심플'],
]
</script>
<template>
  <div class="map-hud-top-left" aria-live="polite">
    <span class="lod-badge">Lv.{{ currentZoom.toFixed(1) }} · {{ lod.label }}</span>
    <span class="lod-sub" v-if="hexVisible && lod.showHex">H3 Res {{ lod.resolution }}</span>
  </div>
  <div class="map-controls-bar" role="toolbar" aria-label="지도 상세 제어">
    <div class="style-switcher" role="group" aria-label="지도 스타일">
      <button
        v-for="[id, label] in styleOptions"
        :key="id"
        type="button"
        :aria-pressed="styleMode === id"
        @click="$emit('changeStyle', id)"
      >
        {{ label }}
      </button>
    </div>
    <button type="button" :aria-pressed="hexVisible" @click="hexVisible = !hexVisible">
      구역 나누기
    </button>
    <button type="button" :aria-pressed="hudVisible" @click="hudVisible = !hudVisible">
      캐시 HUD
    </button>
  </div>
  <div v-if="hexVisible && lod.showHex" class="grid-legend">
    <span>캐시 재사용 {{ hud.clientHits }}</span
    ><span>새로 요청 {{ hud.deltaRequested }}</span>
  </div>
  <aside
    v-if="hudVisible && lod.showHex"
    class="spatial-cache-hud"
    aria-label="실시간 공간 캐시 진단 HUD"
  >
    <strong>실시간 공간 캐시 HUD</strong>
    <div class="hud-line">
      <span
        >뷰포트 <b>{{ hud.viewportCells }}</b>셀</span
      >
      <span
        >클라 히트 <b>{{ hud.clientHits }}</b></span
      >
      <span
        >Delta <b>{{ hud.deltaRequested }}</b></span
      >
    </div>
    <div class="hud-line">
      <span
        >응답 <b>{{ hud.elapsedMs }}ms</b></span
      >
      <span class="hud-tier">{{ hud.cacheTier }}</span>
      <span
        >DB <b>{{ hud.dbQueries }}</b>회</span
      >
    </div>
    <div class="hud-meta">
      기존 추정 {{ hud.estimatedLegacyQueries }}회 · 누적 절감
      <b>{{ hud.totalSavedQueries.toLocaleString('ko-KR') }}</b>회 · 히트율
      <b>{{ clientHitRate }}%</b>
      <span v-if="hud.singleFlightShared"> · Single-Flight 공유</span>
    </div>
  </aside>
</template>
<style scoped>
.grid-legend {
  position: absolute;
  bottom: 36px;
  right: 12px;
  z-index: 5;
  display: flex;
  gap: 12px;
  background: white;
  padding: 9px 12px;
  border-radius: 10px;
  color: #182334;
  font-size: 13px;
  font-weight: 700;
}
.grid-legend span::before {
  content: '';
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-right: 5px;
  background: #2563eb;
}
.grid-legend span + span::before {
  background: #ea580c;
}

.map-hud-top-left {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 6;
  display: flex;
  gap: 6px;
  align-items: center;
  pointer-events: none;
}
.lod-badge,
.lod-sub {
  background: rgba(15, 23, 42, 0.86);
  color: #fff;
  border-radius: 999px;
  padding: 5px 11px;
  font-size: 12px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.2);
}
.lod-sub {
  background: rgba(37, 99, 235, 0.92);
}
.map-controls-bar {
  position: absolute;
  top: 12px;
  right: 52px;
  z-index: 6;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  justify-content: flex-end;
  max-width: calc(100% - 210px);
}
.style-switcher {
  display: inline-flex;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid #d0d7e2;
  border-radius: 999px;
  padding: 2px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.12);
}
.style-switcher button,
.map-controls-bar > button {
  border: 1px solid transparent;
  background: rgba(255, 255, 255, 0.94);
  color: #1f2937;
  font-size: 12px;
  font-weight: 650;
  padding: 5px 10px;
  border-radius: 999px;
  cursor: pointer;
  white-space: nowrap;
}
.map-controls-bar > button {
  border-color: #d0d7e2;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.12);
}
.style-switcher button[aria-pressed='true'],
.map-controls-bar > button[aria-pressed='true'] {
  background: #2563eb;
  color: #fff;
  border-color: #2563eb;
}
.spatial-cache-hud {
  position: absolute;
  left: 10px;
  bottom: 36px;
  z-index: 6;
  background: rgba(15, 23, 42, 0.92);
  color: #f8fafc;
  border-radius: 12px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.45;
  font-variant-numeric: tabular-nums;
  max-width: min(350px, calc(100% - 20px));
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.28);
  display: grid;
  gap: 4px;
}
.spatial-cache-hud strong {
  color: #93c5fd;
  font-size: 12px;
}
.hud-line {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.hud-tier {
  background: rgba(37, 99, 235, 0.35);
  color: #bfdbfe;
  padding: 0 6px;
  border-radius: 6px;
  font-weight: 700;
}
.hud-meta {
  color: #cbd5e1;
  font-size: 11px;
}
@media (max-width: 720px) {
  .map-controls-bar {
    top: 46px;
    left: 12px;
    right: 52px;
    max-width: none;
    justify-content: flex-start;
  }
  .spatial-cache-hud {
    bottom: 36px;
    font-size: 11px;
  }
}
</style>
