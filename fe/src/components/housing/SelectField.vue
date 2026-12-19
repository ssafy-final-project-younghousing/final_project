<script setup>
import { useId } from 'vue'
const model = defineModel({ default: '' })
defineOptions({ inheritAttrs: false })
defineProps({
  label: { type: String, required: true },
  options: { type: Array, required: true },
  placeholder: { type: String, default: '선택해 주세요' },
  help: { type: String, default: '' },
})
const id = useId()
</script>
<template>
  <div class="housing-select">
    <label :for="id">{{ label }}</label><select
      :id="id"
      v-model="model"
      v-bind="$attrs"
      :aria-describedby="help ? id + '-help' : undefined"
    >
      <option :value="null">{{ placeholder }}</option>
      <option v-for="option in options" :key="String(option.value)" :value="option.value">
        {{ option.label }}
      </option></select
    ><small v-if="help" :id="id + '-help'" class="muted">{{ help }}</small>
  </div>
</template>
<style scoped>
.housing-select {
  display: grid;
  align-content: start;
  gap: 6px;
}
label {
  font-size: 14px;
  font-weight: 700;
}
select {
  width: 100%;
  min-height: 46px;
  padding: 9px 40px 9px 14px;
  border: 1px solid #d0d7e2;
  border-radius: 11px;
  background-color: var(--surface);
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' viewBox='0 0 16 16' fill='none'%3E%3Cpath d='M4 6L8 10L12 6' stroke='%23566474' stroke-width='1.7' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 14px center;
  background-size: 16px 16px;
  appearance: none;
  font-size: 15px;
  transition: border-color 0.15s ease;
}
select:hover {
  border-color: #9fb0c9;
}
</style>
