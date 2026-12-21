<script setup>
import { nextTick, onScopeDispose, ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
const props = defineProps({ dirty: Boolean, pending: Boolean })
const dialog = ref(null)
let settle
function finish(leave) {
  dialog.value?.close()
  settle?.(leave)
  settle = undefined
}
onBeforeRouteLeave(async () => {
  await nextTick()
  if (!props.dirty) return true
  if (props.pending) return false
  return new Promise((resolve) => {
    settle = resolve
    dialog.value.showModal()
  })
})
onScopeDispose(() => settle?.(false))
</script>
<template>
  <dialog
    ref="dialog"
    class="panel discard-dialog"
    aria-labelledby="discard-title"
    @cancel.prevent="finish(false)"
  >
    <h2 id="discard-title">수정한 내용을 저장하지 않을까요?</h2>
    <p class="muted">변경을 버리면 마지막으로 저장한 내용이 유지돼요.</p>
    <div class="button-row">
      <button type="button" class="button button-secondary" @click="finish(true)">
        변경 버리기
      </button>
      <button type="button" class="button button-primary" autofocus @click="finish(false)">
        계속 수정
      </button>
    </div>
  </dialog>
</template>
<style scoped>
.discard-dialog {
  width: min(calc(100% - 32px), 480px);
}
p {
  margin-top: 8px;
}
.discard-dialog::backdrop {
  background: rgb(25 31 40 / 40%);
}
</style>
