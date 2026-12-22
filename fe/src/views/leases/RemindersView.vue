<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { listReminders } from '../../api/reminders.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDateTime } from '../../utils/consultation.js'
import { dDayLabel, displayDate, homeName } from '../../utils/lease.js'

const {
  data: reminders,
  loading,
  error,
  reload,
} = useResource((_, signal) => listReminders(signal))
// 받은 알림은 최근 것부터, 예정된 알림은 가까운 것부터
const arrived = computed(() => (reminders.value ?? []).filter((r) => r.arrived).reverse())
const upcoming = computed(() => (reminders.value ?? []).filter((r) => !r.arrived))
</script>

<template>
  <section class="page page-detail" aria-labelledby="reminders-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'leases' }">내 계약</RouterLink></p>
    <h1 id="reminders-title">일정 · 알림</h1>
    <p class="muted page-intro">계약 종료 60일·30일·7일 전 오전 9시에 이 화면으로 알려 드려요.</p>
    <ResourceState :has-content="Boolean(reminders)" skeleton="records"  :loading="loading" :error="error" @retry="reload" />
    <p v-skeleton="loading" v-if="(reminders) && !(error) && (!reminders.length)" class="panel muted">
      예정된 알림이 없어요. 계약을 등록하면 종료일 기준으로 알림이 잡혀요.
    </p>
    <div v-skeleton="loading" v-if="(reminders) && !(error) && !(!reminders.length)" class="reminder-groups">
      <section v-if="arrived.length" aria-labelledby="arrived-title">
        <h2 id="arrived-title">받은 알림</h2>
        <ul class="reminder-list">
          <li v-for="item in arrived" :key="item.reminderId" class="reminder arrived">
            <RouterLink :to="{ name: 'lease-detail', params: { leaseId: item.leaseId } }">
              <strong>{{ homeName(item.homeCard) }}</strong>
              계약이 {{ displayDate(item.endDate) }}에 끝나요
            </RouterLink>
            <span class="d-day">{{ dDayLabel(item.daysLeft) }}</span>
            <small class="muted">{{ displayDateTime(item.dueAt) }} 도착</small>
          </li>
        </ul>
      </section>
      <section v-if="upcoming.length" aria-labelledby="upcoming-title">
        <h2 id="upcoming-title">예정된 알림</h2>
        <ul class="reminder-list">
          <li v-for="item in upcoming" :key="item.reminderId" class="reminder">
            <RouterLink :to="{ name: 'lease-detail', params: { leaseId: item.leaseId } }">
              <strong>{{ homeName(item.homeCard) }}</strong>
              종료 {{ item.daysBefore }}일 전 알림
            </RouterLink>
            <span class="d-day">{{ dDayLabel(item.daysLeft) }}</span>
            <small class="muted">{{ displayDateTime(item.dueAt) }} 예정</small>
          </li>
        </ul>
      </section>
    </div>
  </section>
</template>

<style scoped>
.reminder-groups {
  display: grid;
  gap: 32px;
}
.reminder-list {
  display: grid;
  gap: 12px;
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
}
.reminder {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 4px 12px;
  padding: 16px;
  border: 1px solid var(--border);
  border-radius: 12px;
}
.reminder.arrived {
  border-color: var(--primary);
  background: var(--primary-soft);
}
.reminder a {
  color: var(--text);
  text-decoration: none;
  overflow-wrap: anywhere;
}
.reminder strong {
  display: block;
}
.d-day {
  align-self: start;
  font-weight: 700;
  color: var(--primary-text);
}
</style>
