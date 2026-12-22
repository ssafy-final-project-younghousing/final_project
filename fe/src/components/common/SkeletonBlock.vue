<script setup>
defineProps({
  width: { type: String, default: '100%' },
  height: { type: String, default: '1em' },
  circle: Boolean,
})
</script>
<template>
  <span
    class="skeleton-block"
    :class="{ 'skeleton-circle': circle }"
    :style="{ width, height }"
    aria-hidden="true"
    >&nbsp;</span
  >
</template>
