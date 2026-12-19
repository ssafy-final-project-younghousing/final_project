<script setup>
defineProps({
  title: { type: String, required: true },
  description: { type: String, default: '' },
  back: { type: [String, Object], default: null },
})
</script>
<template>
  <header class="housing-heading">
    <RouterLink v-if="back" :to="back" class="housing-back">
      <svg width="16" height="16" viewBox="0 0 16 16" fill="none" aria-hidden="true">
        <path
          d="M10 3.5L5.5 8L10 12.5"
          stroke="currentColor"
          stroke-width="1.8"
          stroke-linecap="round"
          stroke-linejoin="round"
        />
      </svg>
      <span>이전</span>
    </RouterLink>
    <div class="housing-heading-row">
      <h1>{{ title }}</h1>
      <div v-if="$slots.action" class="housing-heading-action">
        <slot name="action" />
      </div>
    </div>
    <p v-if="description" class="muted">{{ description }}</p>
    <slot />
  </header>
</template>
<style scoped>
.housing-heading {
  display: grid;
  gap: 8px;
  margin-bottom: 28px;
}
.housing-heading-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.housing-heading-action {
  flex: none;
  font-size: 14px;
  font-weight: 600;
}
.housing-back {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  width: fit-content;
  min-height: 36px;
  padding: 6px 12px 6px 8px;
  margin-left: -8px;
  margin-bottom: 6px;
  border-radius: 999px;
  color: var(--muted);
  text-decoration: none;
  font-size: 14px;
  font-weight: 600;
  transition:
    background-color 0.15s ease,
    color 0.15s ease;
}
.housing-back:hover {
  background: var(--background);
  color: var(--text);
}
h1 {
  font-size: 28px;
  letter-spacing: -0.025em;
}
@media (max-width: 720px) {
  h1 {
    font-size: 24px;
  }
}
</style>
