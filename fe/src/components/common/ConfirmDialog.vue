<script setup>
import { ref, useId } from 'vue'

defineProps({
  title: { type: String, required: true },
  confirmLabel: { type: String, default: '삭제' },
  pending: Boolean,
  error: { type: String, default: '' },
})
defineEmits(['confirm'])
const dialog = ref(null)
const titleId = useId()

defineExpose({
  open: () => dialog.value.showModal(),
  close: () => dialog.value.close(),
})
</script>

<template>
  <dialog
    ref="dialog"
    class="panel confirm-dialog"
    :aria-labelledby="titleId"
    @cancel="pending && $event.preventDefault()"
  >
    <h2 :id="titleId">{{ title }}</h2>
    <div class="muted"><slot /></div>
    <p v-if="error" class="status-error" role="alert">{{ error }}</p>
    <div class="button-row">
      <button
        type="button"
        class="button button-secondary"
        :disabled="pending"
        autofocus
        @click="dialog.close()"
      >
        취소
      </button>
      <button
        type="button"
        class="button button-danger"
        :disabled="pending"
        @click="$emit('confirm')"
      >
        {{ confirmLabel }}
      </button>
    </div>
  </dialog>
</template>

<style scoped>
.confirm-dialog {
  width: min(calc(100% - 32px), 480px);
}
.confirm-dialog h2 {
  margin-bottom: 8px;
}
.confirm-dialog::backdrop {
  background: rgb(25 31 40 / 40%);
}
</style>
