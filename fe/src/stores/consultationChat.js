import { reactive, watch } from 'vue'
import { defineStore } from 'pinia'
import { useAuthStore } from './auth.js'

// Memory only: preserve a conversation during navigation, clear it on sign-out.
export const useConsultationChatStore = defineStore('consultation-chat', () => {
  const conversations = reactive({})
  const auth = useAuthStore()
  watch(
    () => auth.sessionVersion,
    () => {
      if (auth.status === 'anonymous')
        Object.keys(conversations).forEach((key) => delete conversations[key])
    },
  )
  function messagesFor(consultation, lease) {
    const key = `${auth.user?.userId}:${consultation.caseId}`
    const version = `${consultation.revision}:${lease.revision}:${lease.remaining}`
    if (conversations[key]?.version !== version) conversations[key] = { version, messages: [] }
    return conversations[key].messages
  }
  return { messagesFor }
})
