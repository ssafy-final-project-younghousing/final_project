<script setup>
import { RouterLink } from 'vue-router'
import LoadingSkeleton from './LoadingSkeleton.vue'

defineProps({
  loading: Boolean,
  hasContent: Boolean,
  skeleton: { type: String, default: 'detail' },
  count: { type: Number, default: 3 },
  rows: { type: Number, default: 5 },
  label: { type: String, default: '정보를 불러오고 있어요.' },
  error: { type: Error, default: null },
  back: { type: [String, Object], default: null },
})
defineEmits(['retry'])
</script>

<template>
  <p v-if="loading && hasContent" class="visually-hidden" role="status" aria-live="polite">
    {{ label }}
  </p>
  <LoadingSkeleton
    v-else-if="loading"
    :layout="skeleton"
    :count="count"
    :rows="rows"
    :label="label"
  />
  <div v-else-if="error" class="panel stack">
    <h2 v-if="error.status === 404">
      {{
        error.code === 'LEASE_NOT_FOUND'
          ? '계약을 확인할 수 없어요'
          : error.code === 'CONSULTATION_NOT_FOUND'
            ? '상담을 확인할 수 없어요'
            : '정보를 확인할 수 없어요'
      }}
    </h2>
    <p class="status-error" role="alert">
      {{ error.status === 404 ? '삭제되었거나 접근할 수 없는 정보예요.' : error.message }}
    </p>
    <div v-if="back || error.status !== 404" class="button-row">
      <RouterLink v-if="back" class="button button-outline" :to="back">목록으로</RouterLink>
      <button
        v-if="error.status !== 404"
        class="button button-secondary"
        type="button"
        @click="$emit('retry')"
      >
        다시 불러오기
      </button>
    </div>
  </div>
</template>
