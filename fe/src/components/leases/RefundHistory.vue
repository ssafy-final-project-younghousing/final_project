<script setup>
import { computed, ref } from 'vue'
import { deleteRefund } from '../../api/refunds.js'
import ConfirmDialog from '../common/ConfirmDialog.vue'
import { displayDate, won } from '../../utils/lease.js'

const props = defineProps({ lease: { type: Object, required: true } })
const emit = defineEmits(['changed'])
const dialog = ref(null)
const selectedId = ref(null)
const pending = ref(false)
const error = ref('')
const selection = computed(() =>
  props.lease.refunds.find((refund) => refund.refundId === selectedId.value),
)

function confirmRemoval(id) {
  selectedId.value = id
  error.value = ''
  dialog.value.open()
}

async function remove() {
  if (pending.value) return
  pending.value = true
  error.value = ''
  try {
    await deleteRefund(props.lease.leaseId, selectedId.value)
    dialog.value.close()
    emit('changed')
  } catch (failure) {
    error.value = failure.message
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <section v-if="lease.refunds.length" aria-label="반환 기록">
    <h2>반환 기록</h2>
    <ul class="refund-entries">
      <li v-for="refund in lease.refunds" :key="refund.refundId">
        <span class="muted">{{ displayDate(refund.paidOn) }}</span>
        <strong>{{ won(refund.amount) }}</strong>
        <button
          type="button"
          :aria-label="displayDate(refund.paidOn) + ' ' + won(refund.amount) + ' 반환 기록 삭제'"
          @click="confirmRemoval(refund.refundId)"
        >
          삭제
        </button>
      </li>
    </ul>
    <ConfirmDialog
      ref="dialog"
      title="반환 기록을 삭제할까요?"
      confirm-label="반환 기록 삭제"
      :pending="pending"
      :error="error"
      @confirm="remove"
    >
      <p v-if="selection">
        {{ displayDate(selection.paidOn) }} 입금된 {{ won(selection.amount) }} 기록을 삭제합니다.
      </p>
    </ConfirmDialog>
  </section>
</template>

<style scoped>
.refund-entries {
  list-style: none;
  padding: 0;
  margin: 0;
}
.refund-entries li {
  display: grid;
  grid-template-columns: 1fr auto auto;
  gap: 12px;
  align-items: center;
  border-bottom: 1px solid var(--border);
  padding-block: 8px;
}
.refund-entries button {
  min-height: 44px;
  padding-inline: 12px;
  border: 0;
  background: none;
  color: var(--danger);
}
</style>
