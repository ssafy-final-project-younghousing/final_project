<script setup>
import { ref, watch } from 'vue'
import SkeletonBlock from './SkeletonBlock.vue'

const props = defineProps({
  name: { type: String, required: true },
  src: { type: String, default: null },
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
  <span class="avatar" aria-hidden="true">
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
