// 业务字典：与后端枚举字符串保持一致
export const APP_STATUS_MAP = {
  SUBMITTED: { label: '已申报', type: 'info' },
  ACCEPTED: { label: '已受理', type: 'warning' },
  REJECTED: { label: '不予受理', type: 'danger' },
  QUARANTINED: { label: '检疫合格待出证', type: 'primary' },
  CERTIFIED: { label: '已出证', type: 'success' },
  CLOSED: { label: '已关闭', type: 'info' }
}

export const CERT_TYPE_MAP = {
  ANIMAL_A: { label: '动物A(跨省)', type: 'danger' },
  ANIMAL_B: { label: '动物B(省内)', type: 'success' }
}

export const CERT_STATUS_MAP = {
  NORMAL: { label: '正常', type: 'success' },
  REVOKED: { label: '已作废', type: 'danger' },
  SPLIT: { label: '已拆分', type: 'warning' },
  EXPIRED: { label: '已过期', type: 'info' }
}

export const PURPOSE_MAP = {
  COMMON: '普通(商品用)',
  BREEDING: '种用',
  DAIRY: '乳用'
}

export const PURPOSE_OPTIONS = [
  { value: 'COMMON', label: '普通(商品用)' },
  { value: 'BREEDING', label: '种用' },
  { value: 'DAIRY', label: '乳用' }
]

export const AREA_LEVEL_MAP = {
  EPIDEMIC: { label: '疫区(封锁区)', type: 'danger' },
  THREATENED: { label: '受威胁区', type: 'warning' }
}

export const AREA_STATUS_MAP = {
  ACTIVE: { label: '封锁中', type: 'danger' },
  LIFTED: { label: '已解除', type: 'success' }
}

export const ARRIVAL_STATUS_MAP = {
  REPORTED: { label: '已报告', type: 'primary' },
  OVERDUE: { label: '逾期报告', type: 'danger' },
  CONFIRMED: { label: '已确认', type: 'info' },
  ISOLATING: { label: '隔离观察中', type: 'warning' },
  COMPLETED: { label: '已完成', type: 'success' }
}

export const QUALIFIED_OPTIONS = [
  { value: 'QUALIFIED', label: '合格' },
  { value: 'UNQUALIFIED', label: '不合格' }
]

export const ANIMAL_CATEGORY_OPTIONS = ['生猪', '肉牛', '肉羊', '肉鸡', '蛋鸡', '奶牛', '其他']

export function dictLabel(map, key) {
  return map[key]?.label || key || '-'
}
export function dictType(map, key) {
  return map[key]?.type || 'info'
}
