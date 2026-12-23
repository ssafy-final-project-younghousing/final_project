<script setup>
import { computed } from 'vue'
import FormField from '../common/FormField.vue'
import { fieldError } from '../../api/http.js'
const props = defineProps({
  modelValue: { type: Object, required: true },
  index: { type: Number, default: null },
  moneyFirst: Boolean,
  renew: Boolean,
  disabled: Boolean,
  minStartDate: { type: String, default: undefined },
  error: { type: Object, default: null },
})
const emit = defineEmits(['update:modelValue'])
const fields = computed(() =>
  props.moneyFirst
    ? ['deposit', 'monthlyRent', 'startDate', 'endDate']
    : ['startDate', 'endDate', 'deposit', 'monthlyRent'],
)
function money(key) {
  return ['deposit', 'monthlyRent'].includes(key)
}
function label(key) {
  const text = {
    deposit: '보증금 (원)',
    monthlyRent: '월세 (원)',
    startDate: '계약 시작일',
    endDate: '계약 종료일',
  }[key]
  return props.renew ? '새 ' + text : text
}
</script>
<template>
  <div class="stack">
    <FormField
      v-for="key in index === null ? fields : [fields[index]]"
      :key="key"
      :model-value="modelValue[key]"
      :label="label(key)"
      :type="money(key) ? 'number' : 'date'"
      :min="money(key) ? 0 : key === 'startDate' ? minStartDate : modelValue.startDate"
      :max="money(key) ? Number.MAX_SAFE_INTEGER : undefined"
      required
      :disabled="disabled"
      :error="fieldError(error, key)"
      @update:model-value="emit('update:modelValue', { ...modelValue, [key]: $event })"
    />
  </div>
</template>
