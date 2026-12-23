import { KOREA_REGIONS } from './koreaRegions.js'

const aliases = {
  충북: '충청북도',
  충남: '충청남도',
  전남: '전라남도',
  전북: '전북특별자치도',
  전라북도: '전북특별자치도',
  경북: '경상북도',
  경남: '경상남도',
  강원도: '강원특별자치도',
}

export function homeRegion(address) {
  const [province, district] = (address || '').trim().split(/\s+/)
  const regionSido =
    aliases[province] ||
    Object.keys(KOREA_REGIONS).find((name) => name === province || name.slice(0, 2) === province)
  if (!regionSido || !KOREA_REGIONS[regionSido]) return null
  const districts = KOREA_REGIONS[regionSido]
  if (districts.length && !districts.includes(district)) return null
  return { regionSido, regionSigungu: districts.length ? district : null }
}
