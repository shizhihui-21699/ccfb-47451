// 与后端枚举对应的展示字典
export const ANIMAL_LABEL = {
  PIG: '猪',
  CATTLE: '牛',
  SHEEP: '羊',
  POULTRY: '禽'
}

export const USE_LABEL = {
  SLAUGHTER: '屠宰',
  BREEDING: '种用',
  DAIRY: '乳用',
  FEEDING: '继续饲养'
}

export const APP_STATUS = {
  SUBMITTED: { label: '已申报', type: 'info' },
  ACCEPTED: { label: '已受理', type: 'warning' },
  INSPECTED: { label: '检疫合格待出证', type: 'primary' },
  ISSUED: { label: '已出证', type: 'success' },
  REJECTED: { label: '不予出证', type: 'danger' },
  CANCELLED: { label: '已撤销', type: 'info' }
}

export const CERT_STATUS = {
  VALID: { label: '有效', type: 'success' },
  PARTIAL_SPLIT: { label: '部分拆分', type: 'warning' },
  SPLIT: { label: '已全部分拆', type: 'info' },
  VOID: { label: '已作废', type: 'danger' }
}

export const ZONE_MODE = {
  LOCK_ALL: { label: '疫区封锁·禁止调出', type: 'danger' },
  CROSS_ONLY: { label: '受威胁区·禁跨省', type: 'warning' }
}

export const ACCESS_DECISION = {
  ACCEPT: { label: '接收', type: 'success' },
  REJECT: { label: '不予接收', type: 'danger' },
  TEST_REQUIRED: { label: '须附加检测', type: 'warning' }
}

export const OBS_STATUS = {
  OBSERVING: { label: '隔离观察中', type: 'warning' },
  RELEASED: { label: '已解除隔离', type: 'success' }
}

export function animalLabel(code) {
  return ANIMAL_LABEL[code] || code || '-'
}

export function useLabel(code) {
  return USE_LABEL[code] || code || '-'
}

/** 证明是否已过有效期（动态推导，后端不持久化 EXPIRED）。 */
export function certDerivedStatus(cert) {
  if (!cert) return { label: '-', type: 'info' }
  if (cert.status === 'VOID') return CERT_STATUS.VOID
  if (cert.status === 'SPLIT') return CERT_STATUS.SPLIT
  if (cert.status === 'PARTIAL_SPLIT') return CERT_STATUS.PARTIAL_SPLIT
  if (cert.validUntil && new Date(cert.validUntil) < new Date()) {
    return { label: '已过期', type: 'info' }
  }
  return CERT_STATUS.VALID
}

export function fmtDateTime(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}

export function fmtDate(v) {
  if (!v) return '-'
  return String(v).slice(0, 10)
}

/** 把扁平行政区划列表构建成 el-cascader 需要的树（checkStrictly + emitPath:false 时取 code）。 */
export function buildRegionTree(regions) {
  const byParent = {}
  const roots = []
  for (const r of regions) {
    const node = { value: r.code, label: r.name, code: r.code, name: r.name, lng: r.lng, lat: r.lat, children: [] }
    if (r.parentCode) {
      (byParent[r.parentCode] ||= []).push(node)
    } else {
      roots.push(node)
    }
    byParent[r.code] ||= []
    byParent[r.code].push(node)
  }
  const attach = (nodes) => {
    for (const n of nodes) {
      const kids = (byParent[n.value] || []).filter((k) => k !== n)
      if (kids.length) {
        n.children = kids
        attach(kids)
      } else {
        delete n.children
      }
    }
  }
  attach(roots)
  return roots
}
