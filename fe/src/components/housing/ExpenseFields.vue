<script setup>
import FormField from '../common/FormField.vue'
import SelectField from './SelectField.vue'
const values = defineModel('values', { type: Object, required: true })
defineProps({ loanOnly: Boolean })
const repayments = [
  { value: 'INTEREST_ONLY', label: '이자만 납부' },
  { value: 'EQUAL_P_I', label: '원리금 균등상환' },
  { value: 'MANUAL', label: '월 납입액 직접 입력' },
]
</script>
<template>
  <div class="stack">
    <div v-if="!loanOnly" class="form-columns">
      <FormField
        v-model.number="values.monthlyRentManwon"
        label="월세 (만원)"
        type="number"
        min="0"
        max="1000000"
        required
      /><FormField
        v-model.number="values.maintenanceFeeManwon"
        label="관리비 (만원)"
        type="number"
        min="0"
        max="1000000"
        required
      />
    </div>
    <FormField
      v-model.number="values.loanPrincipalManwon"
      label="대출금 (만원)"
      type="number"
      min="0"
      max="100000000"
      required
    />
    <FormField
      v-model.number="values.loanAnnualRatePct"
      label="연 금리 (%)"
      type="number"
      min="0"
      max="100"
      step="0.1"
      required
    />
    <label class="rate-range"
      ><span class="visually-hidden">연 금리 조절</span
      ><input
        v-model.number="values.loanAnnualRatePct"
        type="range"
        min="0"
        max="10"
        step="0.1"
        aria-label="연 금리 조절"
      /><span class="range-labels"><small>0%</small><small>10%</small></span></label
    >
    <SelectField
      v-model="values.loanRepaymentType"
      label="상환 방식"
      :options="repayments"
      required
    />
    <FormField
      v-if="values.loanRepaymentType === 'EQUAL_P_I'"
      v-model.number="values.loanTermMonths"
      label="대출 기간 (개월)"
      type="number"
      min="1"
      max="600"
      required
    />
    <FormField
      v-if="values.loanRepaymentType === 'MANUAL'"
      v-model.number="values.manualLoanPaymentManwon"
      label="월 납입액 (만원)"
      type="number"
      min="0"
      required
    />
  </div>
</template>
<style scoped>
.rate-range {
  display: grid;
  gap: 7px;
}
.rate-range input {
  width: 100%;
  accent-color: var(--primary);
  min-height: 30px;
}
.range-labels {
  display: flex;
  justify-content: space-between;
  color: var(--muted);
}
</style>
