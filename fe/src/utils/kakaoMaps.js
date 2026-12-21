let pending

export function loadKakaoMaps() {
  if (globalThis.kakao?.maps?.Map) return Promise.resolve(globalThis.kakao)
  if (pending) return pending
  const key = import.meta.env.VITE_KAKAO_MAP_APP_KEY
  if (!key) return Promise.reject(new Error('지도 설정을 확인해 주세요.'))
  pending = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    let settled = false
    const finish = (error) => {
      if (settled) return
      settled = true
      clearTimeout(timer)
      if (error) {
        script.remove()
        pending = undefined
        reject(error)
      } else resolve(globalThis.kakao)
    }
    const timer = setTimeout(() => finish(new Error('지도 연결 시간이 초과됐어요.')), 10000)
    script.src =
      'https://dapi.kakao.com/v2/maps/sdk.js?autoload=false&appkey=' + encodeURIComponent(key)
    script.onload = () => {
      if (!globalThis.kakao?.maps?.load)
        return finish(new Error('지도 공급자에 연결하지 못했어요.'))
      globalThis.kakao.maps.load(() => finish())
    }
    script.onerror = () => finish(new Error('지도 공급자에 연결하지 못했어요.'))
    document.head.append(script)
  })
  return pending
}
