<script setup>
import { computed, ref, watch } from 'vue'
import SkeletonBlock from './SkeletonBlock.vue'

const props = defineProps({
  userId: { type: [Number, String], default: null },
  name: { type: String, required: true },
  src: { type: String, default: null },
})
// 같은 사용자는 프로필과 헤더에서 항상 같은 색을 사용한다.
const palette = [
  ['#e8efff', '#2147b5'],
  ['#dbf6ed', '#08664f'],
  ['#f1eaff', '#6736a7'],
  ['#ffebf1', '#a52654'],
  ['#fff0dd', '#91420c'],
  ['#dff4fe', '#075d83'],
  ['#f1f6d9', '#4c6518'],
]
const colors = computed(() => {
  let seed = 2166136261
  for (const char of String(props.userId ?? props.name.trim())) {
    seed = Math.imul(seed ^ char.codePointAt(0), 16777619)
  }
  const [backgroundColor, color] = palette[(seed >>> 0) % palette.length]
  return { backgroundColor, color }
})
const unavailable = ref(false)
const loaded = ref(false)
watch(
  () => props.src,
  () => {
    unavailable.value = false
    loaded.value = false
  },
)
</script>

<template>
  <span class="avatar" :style="colors" aria-hidden="true">
    <img
      v-if="src && !unavailable"
      :key="src"
      :src="src"
      :class="{ 'avatar-pending': !loaded }"
      @load="loaded = true"
      alt=""
      referrerpolicy="no-referrer"
      @error="unavailable = true"
    />
    <SkeletonBlock
      v-if="src && !unavailable && !loaded"
      width="100%"
      height="100%"
      circle
      class="avatar-placeholder"
    />
    <span v-if="!src || unavailable">{{ Array.from(name.trim())[0] || '나' }}</span>
  </span>
</template>

<style scoped>
.avatar {
  display: inline-grid;
  place-items: center;
  flex: none;
  width: var(--avatar-size, 32px);
  height: var(--avatar-size, 32px);
  overflow: hidden;
  border-radius: 50%;
  background: var(--primary-soft);
  color: var(--primary-text);
  font-weight: 700;
}

.avatar > * {
  grid-area: 1 / 1;
}
.avatar .avatar-pending {
  opacity: 0;
}
.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
