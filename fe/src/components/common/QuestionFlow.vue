<script setup>
import { computed, ref, nextTick } from 'vue'
const props = defineProps({
  questions: { type: Array, required: true },
  busy: Boolean,
  initialIndex: { type: Number, default: 0 },
  indexOffset: { type: Number, default: 0 },
})
const emit = defineEmits(['finish'])
const index = ref(Math.min(props.initialIndex, props.questions.length - 1))
defineExpose({ index })
const heading = ref(null)
const last = computed(() => index.value === props.questions.length - 1)
async function move(delta) {
  if (props.busy) return
  index.value += delta
  await nextTick()
  heading.value?.focus({ preventScroll: true })
  heading.value?.scrollIntoView?.({ block: 'nearest' })
}
</script>
<template>
  <form class="questions" @submit.prevent="!busy && (last ? emit('finish') : move(1))">
    <slot name="context" :index="index" />
    <div class="meter" aria-hidden="true">
      <span v-for="(_, i) in questions" :key="i" :class="{ filled: i <= index }" />
    </div>
    <section class="answer" :key="index">
      <h2 ref="heading" tabindex="-1">
        <small>{{ index + 1 }} / {{ questions.length }}</small
        >{{ questions[index] }}
      </h2>
      <slot :index="index + indexOffset" />
    </section>
    <div class="controls">
      <button
        v-if="index"
        type="button"
        class="button button-secondary"
        :disabled="busy"
        @click="move(-1)"
      >
        이전
      </button>
      <button v-if="!last" type="submit" class="button button-primary" :disabled="busy">
        다음
      </button>
      <slot v-else name="finish" />
    </div>
  </form>
</template>
<style scoped>
.questions {
  width: min(100%, 640px);
  margin: 24px auto;
  display: grid;
  gap: 24px;
  min-width: 0;
  grid-template-columns: minmax(0, 1fr);
}
.meter,
.controls {
  display: flex;
  gap: 8px;
}
.meter span {
  height: 4px;
  flex: 1;
  background: var(--border);
  border-radius: 4px;
}
.meter .filled {
  background: var(--primary-text);
}
.answer {
  display: grid;
  gap: 18px;
  grid-template-columns: minmax(0, 1fr);
}
h2 {
  font-size: clamp(21px, 3vw, 26px);
  line-height: 1.4;
  word-break: keep-all;
  outline: none;
}
small {
  display: block;
  color: var(--primary-text);
  font-size: 14px;
  margin-bottom: 8px;
  font-variant-numeric: tabular-nums;
}
.controls :deep(.button) {
  flex: 1;
}
.controls :deep(.button-primary) {
  flex: 2;
}
@media (prefers-reduced-motion: no-preference) {
  .answer {
    animation: enter 0.23s ease-out;
  }
  .meter span {
    transition: background-color 0.2s;
  }
  @keyframes enter {
    from {
      opacity: 0.2;
      transform: translateY(7px);
    }
  }
}
</style>
