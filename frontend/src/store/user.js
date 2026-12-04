import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('aqcs_token') || '',
    userId: localStorage.getItem('aqcs_user_id') || '',
    username: localStorage.getItem('aqcs_username') || '',
    realName: localStorage.getItem('aqcs_real_name') || '',
    role: localStorage.getItem('aqcs_role') || ''
  }),
  getters: {
    isAdmin: (s) => s.role === 'ADMIN',
    isVet: (s) => s.role === 'VET',
    isFarmer: (s) => s.role === 'FARMER'
  },
  actions: {
    setLogin(data) {
      this.token = data.token
      this.userId = data.userId
      this.username = data.username
      this.realName = data.realName
      this.role = data.role
      localStorage.setItem('aqcs_token', data.token)
      localStorage.setItem('aqcs_user_id', data.userId)
      localStorage.setItem('aqcs_username', data.username)
      localStorage.setItem('aqcs_real_name', data.realName)
      localStorage.setItem('aqcs_role', data.role)
    },
    logout() {
      this.$reset()
      localStorage.clear()
    }
  }
})
