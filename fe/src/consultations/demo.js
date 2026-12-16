export const consultationDemoEnabled = import.meta.env.DEV

const demoCases = new Map()

export function startDemoCase({
  leaseId,
  remaining,
  movedOutOn,
  sessionVersion,
  requiresAnswer,
  failOnce,
}) {
  if (!consultationDemoEnabled) return null
  const id = crypto.randomUUID()
  demoCases.set(id, {
    leaseId,
    remaining,
    movedOutOn,
    sessionVersion,
    status: requiresAnswer ? 'NEEDS_INFO' : 'ANALYZING',
    readyAt: Date.now() + 900,
    failOnce,
  })
  return id
}

export function readDemoCase(id, sessionVersion) {
  const record = consultationDemoEnabled && demoCases.get(id)
  if (!record || record.sessionVersion !== sessionVersion) return null
  if (record.status === 'ANALYZING' && Date.now() >= record.readyAt) {
    record.status = record.failOnce ? 'FAILED' : 'COMPLETED'
    record.failOnce = false
  }
  return { ...record }
}

export function analyzeDemoCase(id, sessionVersion) {
  const record = demoCases.get(id)
  if (!consultationDemoEnabled || record?.sessionVersion !== sessionVersion) return null
  if (record.status === 'NEEDS_INFO' || record.status === 'FAILED') {
    record.status = 'ANALYZING'
    record.readyAt = Date.now() + 900
  }
  return readDemoCase(id, sessionVersion)
}
