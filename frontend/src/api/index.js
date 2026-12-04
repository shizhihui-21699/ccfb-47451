import request from './request'

export const login = (data) => request.post('/auth/login', data)
export const me = () => request.get('/auth/me')

// 申报
export const createApplication = (data) => request.post('/applications', data)
export const listApplications = (params) => request.get('/applications', { params })
export const getApplication = (id) => request.get(`/applications/${id}`)
export const acceptApplication = (id) => request.post(`/applications/${id}/accept`)
export const rejectApplication = (id, reason) =>
  request.post(`/applications/${id}/reject`, { reason })
export const quarantine = (id, data) => request.post(`/applications/${id}/quarantine`, data)
export const listQuarantine = (id) => request.get(`/applications/${id}/quarantine`)
export const addTestReport = (id, data) => request.post(`/applications/${id}/test-reports`, data)
export const listTestReports = (id) => request.get(`/applications/${id}/test-reports`)
export const precheck = (id, distanceKm) =>
  request.get(`/applications/${id}/precheck`, { params: { distanceKm } })

// 证明
export const issueCert = (data) => request.post('/certs/issue', data)
export const splitCert = (data) => request.post('/certs/split', data)
export const revokeCert = (id, reason) => request.post(`/certs/${id}/revoke`, { reason })
export const listCerts = (params) => request.get('/certs', { params })
export const getCert = (id) => request.get(`/certs/${id}`)
export const certsByApp = (appId) => request.get(`/certs/by-application/${appId}`)

// 落地与隔离
export const arrivalReport = (data) => request.post('/arrivals', data)
export const listArrivals = (params) => request.get('/arrivals', { params })
export const listIsolations = (params) => request.get('/arrivals/isolations', { params })
export const finishIsolation = (id, data) =>
  request.post(`/arrivals/isolations/${id}/finish`, data)
export const overdueList = () => request.get('/arrivals/overdue')

// 基础数据
export const listFarmers = (keyword) => request.get('/basic/farmers', { params: { keyword } })
export const saveFarmer = (data) => request.post('/basic/farmers', data)
export const deleteFarmer = (id) => request.delete(`/basic/farmers/${id}`)
export const listVets = () => request.get('/basic/vets')
export const saveVet = (data) => request.post('/basic/vets', data)
export const listAreas = (status) => request.get('/basic/areas', { params: { status } })
export const saveArea = (data) => request.post('/basic/areas', data)
export const listPolicies = () => request.get('/basic/policies')
export const savePolicy = (data) => request.post('/basic/policies', data)

// 规则中心
export const listRules = () => request.get('/rules')
export const listConfigs = () => request.get('/rules/configs')
export const saveConfig = (data) => request.post('/rules/configs', data)
