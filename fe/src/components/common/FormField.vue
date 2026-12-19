<script setup>
import { useId } from 'vue'

const value = defineModel({ type: [String, Number], default: '' })
defineOptions({ inheritAttrs: false })
defineProps({
  label: { type: String, required: true },
  error: { type: String, default: '' },
  help: { type: String, default: '' },
})
const id = useId()
</script>

<template>
  <div class="form-field">
    <label :for="id">{{ label }}</label>
    <input
      :id="id"
      v-model="value"
      v-bind="$attrs"
      :aria-invalid="Boolean(error)"
      :aria-describedby="error || help ? id + '-hint' : undefined"
    />
    <span v-if="error || help" :id="id + '-hint'" :class="error ? 'status-error' : 'muted'">{{
      error || help
    }}</span>
  </div>
</template>

<style scoped>
.form-field {
  display: grid;
  align-content: start;
  gap: 6px;
}
label {
  font-size: 14px;
  font-weight: 700;
}
input {
  width: 100%;
  min-width: 0;
  min-height: 46px;
  padding: 9px 14px;
  border: 1px solid #d0d7e2;
  border-radius: 11px;
  background: var(--surface);
  font-size: 15px;
  transition: border-color 0.15s ease;
}
input:hover {
  border-color: #9fb0c9;
}
input[aria-invalid='true'] {
  border-color: var(--danger);
}
.form-field span {
  font-size: 14px;
}
</style>
