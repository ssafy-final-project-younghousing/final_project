export function createRequestKeys() {
  const keys = new Map()

  return (payload) => {
    const fingerprint = JSON.stringify(payload)
    if (!keys.has(fingerprint)) keys.set(fingerprint, crypto.randomUUID())
    return keys.get(fingerprint)
  }
}
