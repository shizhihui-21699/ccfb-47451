import { reactive } from 'vue'

const TOKEN_KEY = 'qcert_token'
const USER_KEY = 'qcert_user'

function loadUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

/** 全局登录状态（轻量 reactive + localStorage 持久化）。 */
export const auth = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: loadUser()
})

export function setAuth(token, user) {
  auth.token = token
  auth.user = user
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearAuth() {
  auth.token = ''
  auth.user = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function roleCode() {
  return auth.user?.role || ''
}

export function can(...roles) {
  return roles.includes(roleCode())
}

export const ROLE_LABELS = {
  FARMER: '养殖户/货主',
  VET: '官方兽医',
  ADMIN: '监督所管理员',
  RECEIVER: '目的地接收方'
}
