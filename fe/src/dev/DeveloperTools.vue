<script setup>
import { presenting } from './session.js'
</script>

<template>
  <span v-if="presenting" hidden class="presentation-frame"></span>
  <aside v-else class="developer-tools" aria-label="발표자료">
    <a href="/presentation.html" target="_blank" rel="noopener" title="새 탭에서 열기"
      >3분용 발표자료</a
    >
  </aside>
</template>

<style scoped>
.developer-tools {
  display: flex;
  justify-content: flex-end;
  width: min(calc(100% - 32px), 1460px);
  margin: 8px auto 0;
}
.developer-tools a {
  display: inline-flex;
  align-items: center;
  min-height: 36px;
  padding: 0 14px;
  background: var(--primary-soft);
  color: var(--primary-text);
  border-radius: 9px;
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
}
.developer-tools a:hover {
  background: #e3eaff;
}
:global(body:has(.presentation-frame) #__vue-devtools-container__) {
  display: none !important;
}
</style>
