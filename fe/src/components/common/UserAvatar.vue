<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  name: { type: String, required: true },
  src: { type: String, default: null },
})
const unavailable = ref(false)
watch(
  () => props.src,
  () => {
    unavailable.value = false
  },
)
</script>

<template>
  <span class="avatar" aria-hidden="true">
    <img
      v-if="src && !unavailable"
      :src="src"
      alt=""
      referrerpolicy="no-referrer"
      @error="unavailable = true"
    />
    <span v-else>{{ Array.from(name.trim())[0] || '나' }}</span>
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

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
