<script setup>
import SkeletonBlock from './SkeletonBlock.vue'
import HomeCard from '../housing/HomeCard.vue'
import LeaseTermsFields from '../leases/LeaseTermsFields.vue'
import FormField from './FormField.vue'
import LeaseCard from '../leases/LeaseCard.vue'
import { vSkeleton } from '../../directives/skeleton.js'

defineProps({
  layout: { type: String, default: 'detail' },
  count: { type: Number, default: 3 },
  rows: { type: Number, default: 5 },
  label: { type: String, default: '정보를 불러오고 있어요.' },
})
// Structural placeholders only: never submitted or presented as real records.
const home = {
  homeCardId: 'loading',
  propertyType: 'APARTMENT',
  cardLabel: '관심 있는 집 정보',
  addressText: '선택한 지역의 주택 주소',
  leaseType: 'MONTHLY_RENT',
  depositManwon: 1000,
  monthlyRentManwon: 50,
  maintenanceFeeManwon: 5,
}
const lease = {
  leaseId: 'loading',
  homeCard: home,
  currentTerms: { startDate: '2026-01-01', endDate: '2028-01-01', deposit: 10000000 },
  remaining: 10000000,
}
</script>
<template>
  <div
    class="skeleton-layout"
    role="status"
    aria-live="polite"
    aria-busy="true"
    :aria-label="label"
  >
    <span class="visually-hidden">{{ label }}</span>
    <div
      v-if="layout === 'explorer' || layout === 'nearby'"
      aria-hidden="true"
      class="skeleton-section"
    >
      <SkeletonBlock v-if="layout === 'explorer'" height="48px" />
      <div :class="layout === 'explorer' ? 'skeleton-explorer' : ''">
        <SkeletonBlock v-if="layout === 'explorer'" height="55dvh" />
        <div class="skeleton-section">
          <SkeletonBlock width="36%" height="20px" />
          <div v-for="n in count" :key="n" class="skeleton-place">
            <SkeletonBlock width="62%" />
            <SkeletonBlock width="80%" height="13px" />
            <SkeletonBlock width="45%" height="14px" />
          </div>
        </div>
      </div>
    </div>
    <div
      v-else-if="layout === 'homes' || layout === 'home'"
      :class="layout === 'homes' ? 'housing-card-grid' : 'stack'"
      aria-hidden="true"
      inert
    >
      <HomeCard
        v-for="n in layout === 'home' ? 1 : count"
        :key="n"
        v-skeleton="true"
        :card="home"
      />
    </div>
    <div v-else-if="layout === 'consultation-question'" class="skeleton-section" aria-hidden="true">
      <div class="question-meta"><SkeletonBlock width="50%" /><SkeletonBlock width="23%" /></div>
      <SkeletonBlock width="72%" height="26px" />
      <SkeletonBlock width="42%" />
      <div class="skeleton-field">
        <SkeletonBlock width="4em" height="14px" /><SkeletonBlock height="56px" />
      </div>
      <div class="question-actions">
        <SkeletonBlock height="52px" /><SkeletonBlock height="52px" />
      </div>
    </div>
    <div v-else-if="layout === 'consultation-start'" class="skeleton-section" aria-hidden="true">
      <SkeletonBlock width="60%" />
      <SkeletonBlock height="4px" />
      <SkeletonBlock width="48%" height="30px" />
      <SkeletonBlock height="52px" />
      <SkeletonBlock height="52px" />
    </div>
    <div v-else-if="layout === 'refund-select'" class="panel skeleton-section" aria-hidden="true">
      <SkeletonBlock width="58%" height="26px" /><SkeletonBlock width="75%" height="30px" />
      <SkeletonBlock width="48%" /><SkeletonBlock height="52px" /><SkeletonBlock width="40%" />
    </div>
    <div v-else-if="layout === 'leases'" class="skeleton-split" aria-hidden="true" inert>
      <div class="stack">
        <LeaseCard v-for="n in count" :key="n" v-skeleton="true" :lease="lease" />
      </div>
      <aside class="panel skeleton-lines">
        <SkeletonBlock width="60%" height="1.5em" /><SkeletonBlock /><SkeletonBlock
          width="80%"
        /><SkeletonBlock height="44px" />
      </aside>
    </div>
    <div
      v-else-if="
        layout === 'policies' ||
        layout === 'records' ||
        layout === 'places' ||
        layout === 'addresses'
      "
      class="stack"
      aria-hidden="true"
      inert
    >
      <article
        v-for="n in count"
        :key="n"
        :class="
          layout === 'policies' ? 'housing-support-item' : layout === 'records' ? 'panel' : ''
        "
        class="skeleton-card"
      >
        <SkeletonBlock v-if="layout === 'policies'" width="6em" height="1.5em" />
        <SkeletonBlock
          :width="n % 2 ? '64%' : '78%'"
          :height="layout === 'places' || layout === 'addresses' ? '1em' : '1.5em'"
        />
        <SkeletonBlock width="90%" /><SkeletonBlock v-if="layout !== 'addresses'" width="56%" />
        <SkeletonBlock v-if="layout === 'policies'" width="13em" height="44px" />
      </article>
    </div>
    <div v-else-if="layout === 'table'" class="housing-table-wrap" aria-hidden="true" inert>
      <table class="skeleton-table">
        <thead>
          <tr>
            <th v-for="n in 4" :key="n"><SkeletonBlock width="4em" /></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row">
            <td v-for="col in 4" :key="col"><SkeletonBlock :width="col % 2 ? '5em' : '4em'" /></td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-else-if="layout === 'stats'" class="housing-stats" aria-hidden="true" inert>
      <div v-for="n in count" :key="n" class="skeleton-lines">
        <SkeletonBlock width="6em" /><SkeletonBlock width="7em" height="2em" />
      </div>
    </div>
    <div
      v-else-if="layout === 'chat' || layout === 'answer'"
      class="skeleton-chat"
      :style="layout === 'answer' ? { minHeight: 'auto' } : undefined"
      aria-hidden="true"
      inert
    >
      <article
        v-for="n in layout === 'answer' ? 1 : count"
        :key="n"
        class="skeleton-bubble skeleton-lines"
      >
        <SkeletonBlock width="50%" /><SkeletonBlock /><SkeletonBlock width="85%" />
      </article>
    </div>
    <div v-else-if="layout === 'map'" aria-hidden="true" inert>
      <SkeletonBlock class="skeleton-map" />
    </div>
    <div v-else-if="layout === 'lease-form'" class="stack" aria-hidden="true" inert>
      <SkeletonBlock height="4px" /><SkeletonBlock width="52%" height="30px" />
      <LeaseTermsFields
        :index="0"
        v-skeleton="true"
        :model-value="{ startDate: '', endDate: '', deposit: '', monthlyRent: '' }"
        disabled
      />
      <div class="button-row">
        <SkeletonBlock height="44px" width="7em" /><SkeletonBlock height="44px" width="9em" />
      </div>
    </div>
    <div
      v-else-if="layout === 'checks' || layout === 'refund-form'"
      class="stack"
      aria-hidden="true"
      inert
    >
      <FormField
        v-for="name in layout === 'checks'
          ? ['전입신고 확인일', '확정일자 확인일']
          : ['입금일', '반환 금액 (원)']"
        :key="name"
        v-skeleton="true"
        :label="name"
        disabled
      />
      <SkeletonBlock width="85%" />
      <div class="button-row">
        <SkeletonBlock height="44px" width="7em" /><SkeletonBlock height="44px" width="9em" />
      </div>
    </div>
    <div v-else-if="layout === 'form'" class="skeleton-fields" aria-hidden="true" inert>
      <div v-for="n in rows" :key="n" class="skeleton-field">
        <SkeletonBlock width="6em" height="14px" /><SkeletonBlock height="46px" />
      </div>
      <SkeletonBlock height="46px" width="10em" />
    </div>
    <div v-else-if="layout === 'evidence'" class="housing-evidence-layout" aria-hidden="true" inert>
      <LoadingSkeleton layout="rows" :rows="9" /><LoadingSkeleton layout="table" :rows="5" />
    </div>
    <div v-else-if="layout === 'lease-detail'" class="skeleton-section" aria-hidden="true" inert>
      <SkeletonBlock width="55%" />
      <div class="skeleton-lines">
        <SkeletonBlock width="7em" /><SkeletonBlock width="10em" height="60px" />
      </div>
      <div v-for="(size, n) in [5, 2, 3]" :key="n" class="skeleton-section">
        <SkeletonBlock height="30px" width="8em" /><LoadingSkeleton layout="rows" :rows="size" />
      </div>
      <div class="button-row">
        <SkeletonBlock width="8em" height="44px" /><SkeletonBlock width="8em" height="44px" />
      </div>
    </div>
    <div v-else-if="layout === 'policy-detail'" class="skeleton-section" aria-hidden="true" inert>
      <SkeletonBlock width="70%" height="30px" /><SkeletonBlock width="45%" />
      <section v-for="n in 3" :key="n" class="housing-section skeleton-lines">
        <SkeletonBlock width="8em" height="25px" /><SkeletonBlock /><SkeletonBlock /><SkeletonBlock
          width="72%"
        />
      </section>
      <SkeletonBlock width="12em" height="44px" />
    </div>
    <div v-else-if="layout === 'home-detail'" class="housing-layout" aria-hidden="true" inert>
      <div class="skeleton-section">
        <SkeletonBlock height="2em" width="60%" /><SkeletonBlock class="skeleton-map" />
        <div class="housing-stats"><SkeletonBlock v-for="n in 3" :key="n" height="64px" /></div>
      </div>
      <aside class="panel skeleton-lines">
        <SkeletonBlock width="50%" height="1.5em" /><SkeletonBlock
          width="75%"
          height="3em"
        /><SkeletonBlock v-for="n in 4" :key="n" height="46px" />
      </aside>
    </div>
    <div v-else class="skeleton-section" aria-hidden="true" inert>
      <SkeletonBlock v-if="layout !== 'rows'" width="55%" height="1.5em" />
      <div class="skeleton-rows detail-rows">
        <div v-for="n in rows" :key="n">
          <SkeletonBlock width="6em" /><SkeletonBlock :width="n % 2 ? '40%' : '55%'" />
        </div>
      </div>
      <div v-if="layout !== 'rows'" class="skeleton-lines">
        <SkeletonBlock /><SkeletonBlock width="86%" /><SkeletonBlock height="44px" width="12em" />
      </div>
    </div>
  </div>
</template>
