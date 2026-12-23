<script setup>
defineProps({
  steps: { type: Array, required: true },
  current: { type: Number, default: 1 },
  reachable: { type: Number, default: 1 },
  subSteps: { type: Number, default: 0 },
  subCurrent: { type: Number, default: 0 },
})
defineEmits(['select'])
</script>
<template>
  <nav class="journey-stepper" aria-label="주거 여정 진행 단계">
    <ol>
      <li
        v-for="(step, index) in steps"
        :key="step"
        :class="{
          current: index + 1 === current,
          completed: index + 1 < current,
          'has-segments': subSteps > 0 && index + 1 === current && index < steps.length - 1,
          upcoming: subSteps > 0 && subCurrent >= subSteps && index + 1 === current + 1,
        }"
      >
        <button
          type="button"
          :disabled="index + 1 > reachable"
          :aria-current="index + 1 === current ? 'step' : undefined"
          @click="$emit('select', index + 1)"
        >
          <span class="step-circle">{{ index + 1 }}</span><span>{{ step }}</span>
        </button>
        <div
          v-if="subSteps > 0 && index + 1 === current && index < steps.length - 1"
          class="step-segments"
          aria-hidden="true"
        >
          <span v-for="seg in subSteps" :key="seg" :class="{ filled: seg <= subCurrent }"></span>
        </div>
      </li>
    </ol>
  </nav>
</template>
<style scoped>
.journey-stepper {
  margin: 18px auto 44px;
}
ol {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  list-style: none;
  padding: 0;
  margin: 0;
}
li {
  position: relative;
  text-align: center;
}
li:not(:last-child):not(.has-segments)::after {
  content: '';
  position: absolute;
  height: 1px;
  background: #dce4f5;
  top: 22px;
  left: calc(50% + 23px);
  right: calc(-50% + 23px);
}
.step-segments {
  position: absolute;
  top: 20px;
  left: calc(50% + 24px);
  right: calc(-50% + 24px);
  display: grid;
  grid-auto-flow: column;
  gap: 5px;
  pointer-events: none;
}
.step-segments span {
  height: 3px;
  border-radius: 999px;
  background: #e1e8f7;
  transition: background-color 0.24s ease;
}
.step-segments span.filled {
  background: var(--primary);
}
.upcoming .step-circle {
  border: 1.5px dashed var(--primary);
  color: var(--primary);
  background: var(--primary-soft);
  font-weight: 700;
}
.upcoming button {
  color: var(--primary-text);
  font-weight: 600;
}
.completed::after {
  background: #b7c9fa !important;
}
button {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  border: 0;
  background: transparent;
  min-height: 72px;
  min-width: 44px;
  color: var(--muted);
  font-size: 13px;
}
button:disabled {
  opacity: 1;
}
.step-circle {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  margin: 8px;
  border: 1px solid #dce4f5;
  border-radius: 50%;
  background: white;
}
.current {
  color: var(--text);
  font-weight: 700;
}
.current .step-circle {
  background: var(--primary);
  color: white;
  border-color: var(--primary);
}
.completed .step-circle {
  background: var(--primary-soft);
  color: var(--primary);
}
@media (max-width: 720px) {
  .journey-stepper {
    margin-bottom: 28px;
  }
  button {
    font-size: 11px;
  }
}
</style>

<style scoped>
.journey-stepper {
  margin: 8px auto 24px;
}
@media (prefers-reduced-motion: no-preference) {
  .step-circle {
    transition:
      background-color 0.25s,
      color 0.25s,
      border-color 0.25s;
  }
  .current .step-circle {
    animation: step-in 0.32s ease-out;
  }
  li.completed::after {
    background: var(--primary);
    animation: advance 0.32s ease-out;
    transform-origin: left;
  }
  @keyframes step-in {
    from {
      transform: scale(0.85);
    }
  }
  @keyframes advance {
    from {
      transform: scaleX(0);
    }
  }
}
@media (max-width: 720px) {
  button {
    font-size: 12px;
  }
}
</style>
