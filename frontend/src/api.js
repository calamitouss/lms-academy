const API_URL = import.meta.env.VITE_API_URL ?? (import.meta.env.DEV ? 'http://localhost:8080/api/v1' : '/api/v1')

// kept in sessionStorage, so closing the tab logs you out
const REFRESH_TOKEN = 'refreshToken'
let accessToken = null

let sessionEnded = () => {}
export const onSessionEnd = (callback) => { sessionEnded = callback }

export class ApiError extends Error {
  constructor(code) {
    super(code)
    this.code = code
  }
}

async function call(path, { method = 'GET', body, token, timeout = 60_000 } = {}) {
  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(API_URL + path, {
      method,
      headers,
      body: body && JSON.stringify(body),
      signal: AbortSignal.timeout(timeout),
    })
  } catch {
    throw new ApiError('NETWORK')
  }

  // logout has no body
  const data = await response.json().catch(() => null)
  // 429 without a code comes from nginx
  if (!response.ok) throw new ApiError(data?.code ?? (response.status === 429 ? 'TOO_FAST' : 'UNKNOWN'))
  return data
}

async function refreshAccessToken() {
  try {
    const refreshToken = sessionStorage.getItem(REFRESH_TOKEN)
    const data = await call('/auth/refresh', { method: 'POST', body: { refreshToken } })
    accessToken = data.accessToken
  } catch (error) {
    if (error.code === 'NETWORK') throw error
    sessionStorage.removeItem(REFRESH_TOKEN)
    sessionEnded()
    throw new ApiError('SESSION_ENDED')
  }
}

// the access token lives 15 minutes, then get a new one and try again
async function callLoggedIn(path, options) {
  try {
    return await call(path, { ...options, token: accessToken })
  } catch (error) {
    if (error.code !== 'UNAUTHORIZED') throw error
    await refreshAccessToken()
    return call(path, { ...options, token: accessToken })
  }
}

export async function login(email, password) {
  const data = await call('/auth/login', { method: 'POST', body: { email, password } })
  accessToken = data.accessToken
  const user = await call('/users/me', { token: accessToken })
  sessionStorage.setItem(REFRESH_TOKEN, data.refreshToken)
  return user
}

export async function signUp(details) {
  await call('/auth/register', { method: 'POST', body: details })
  try {
    return await login(details.email, details.password)
  } catch {
    // the account exists now, so signing up again would fail
    throw new ApiError('CREATED_NOT_LOGGED_IN')
  }
}

export async function restoreSession() {
  if (!sessionStorage.getItem(REFRESH_TOKEN)) return null
  try {
    await refreshAccessToken()
    return await callLoggedIn('/users/me')
  } catch {
    return null
  }
}

export const updateProfile = (details) => callLoggedIn('/users/me', { method: 'PUT', body: details })

export async function changePassword(passwords) {
  const data = await callLoggedIn('/auth/password', { method: 'PUT', body: passwords })
  accessToken = data.accessToken
  sessionStorage.setItem(REFRESH_TOKEN, data.refreshToken)
}

export async function logout() {
  const refreshToken = sessionStorage.getItem(REFRESH_TOKEN)
  const token = accessToken
  sessionStorage.removeItem(REFRESH_TOKEN)
  accessToken = null
  await call('/auth/logout', { method: 'POST', body: { refreshToken }, token }).catch(() => {})
}

export const getCatalog = () => call('/catalog')

export const getCatalogCourse = (id) => call(`/catalog/${id}`)

export const getCertificate = (code) => call(`/certificates/verify/${encodeURIComponent(code)}`)

export const getMyClasses = () => callLoggedIn('/enrollments/me')

export function getCourses({ search, level, page }) {
  const params = new URLSearchParams({ page })
  if (search) params.set('q', search)
  if (level) params.set('level', level)
  return callLoggedIn(`/courses?${params}`)
}

export const getCourse = (id) => callLoggedIn(`/courses/${id}`)

// a class is a "cohort" in the backend
export const getCohorts = (courseId) => callLoggedIn(`/courses/${courseId}/cohorts`)

export const joinCohort = (cohortId) => callLoggedIn(`/cohorts/${cohortId}/enrollments`, { method: 'POST' })

export const leaveClass = (enrollmentId) => callLoggedIn(`/enrollments/${enrollmentId}`, { method: 'DELETE' })

export const getLeaderboard = (cohortId) => callLoggedIn(`/cohorts/${cohortId}/leaderboard`)

// the AI can take 20 seconds
export const askAboutLesson = (lessonId, question) =>
  callLoggedIn(`/lessons/${lessonId}/ask`, { method: 'POST', body: { question }, timeout: 60_000 })

export const completeLesson = (enrollmentId, lessonId) =>
  callLoggedIn(`/enrollments/${enrollmentId}/lessons/${lessonId}/complete`, { method: 'POST' })

export const getAssignments = (cohortId) => callLoggedIn(`/cohorts/${cohortId}/assignments`)

export const getMySubmissions = (cohortId) => callLoggedIn(`/cohorts/${cohortId}/submissions/me`)

export const submitAnswer = (assignmentId, content) =>
  callLoggedIn(`/assignments/${assignmentId}/submissions`, { method: 'POST', body: { content } })

// 50 is the most the backend sends at once
async function getAllPages(path) {
  const items = []
  let page = 0
  let result
  do {
    result = await callLoggedIn(`${path}${path.includes('?') ? '&' : '?'}size=50&page=${page}`)
    items.push(...result.items)
    page += 1
  } while (page < result.totalPages)
  return items
}

export const getManagedCourses = () => callLoggedIn('/courses/managed')

export const getAllCourses = () => getAllPages('/courses?sort=title')

export const createCourse = (details) => callLoggedIn('/courses', { method: 'POST', body: details })

export const updateCourse = (id, details) => callLoggedIn(`/courses/${id}`, { method: 'PUT', body: details })

export const publishCourse = (id) => callLoggedIn(`/courses/${id}/publish`, { method: 'PATCH' })

export const archiveCourse = (id) => callLoggedIn(`/courses/${id}/archive`, { method: 'PATCH' })

export const addLesson = (courseId, lesson) =>
  callLoggedIn(`/courses/${courseId}/lessons`, { method: 'POST', body: lesson })

export const updateLesson = (courseId, lessonId, lesson) =>
  callLoggedIn(`/courses/${courseId}/lessons/${lessonId}`, { method: 'PUT', body: lesson })

export const createAssignment = (cohortId, details) =>
  callLoggedIn(`/cohorts/${cohortId}/assignments`, { method: 'POST', body: details })

export const updateAssignment = (id, details) => callLoggedIn(`/assignments/${id}`, { method: 'PUT', body: details })

export const deleteAssignment = (id) => callLoggedIn(`/assignments/${id}`, { method: 'DELETE' })

export const getAnswers = (assignmentId) => getAllPages(`/assignments/${assignmentId}/submissions`)

export const gradeAnswer = (submissionId, grade) =>
  callLoggedIn(`/submissions/${submissionId}/grade`, { method: 'PUT', body: grade })

// a big class takes minutes
export const writeAiDrafts = (assignmentId) =>
  callLoggedIn(`/assignments/${assignmentId}/ai-feedback`, { method: 'POST', timeout: 600_000 })

export async function getAllClasses() {
  const [cohorts, report] = await Promise.all([
    callLoggedIn('/admin/cohorts'),
    callLoggedIn('/admin/reports/cohorts'),
  ])
  return cohorts.map((cohort) => ({ ...cohort, ...report.find((row) => row.cohortId === cohort.id) }))
}

export const createClass = (details) => callLoggedIn('/admin/cohorts', { method: 'POST', body: details })

export const changeClassStatus = (cohortId, status) =>
  callLoggedIn(`/admin/cohorts/${cohortId}/status`, { method: 'PATCH', body: { status } })

export const closeClass = (cohortId) => callLoggedIn(`/admin/cohorts/${cohortId}/close`, { method: 'POST' })

export const getStudents = (cohortId, page) =>
  callLoggedIn(`/admin/cohorts/${cohortId}/enrollments?size=50&page=${page}`)

export const getInstructors = () => callLoggedIn('/admin/instructors')

export const createInstructor = (details) => callLoggedIn('/admin/users', { method: 'POST', body: details })
