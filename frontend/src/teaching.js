import * as api from './api.js'

export const coursesAddress = (user) => (user.role === 'ADMIN' ? '/courses' : '/')

// only for a clear message, the backend checks this too

export async function loadCourse(courseId, user) {
  const [course, classes] = await Promise.all([api.getCourse(courseId), api.getCohorts(courseId)])
  if (user.role !== 'ADMIN' && course.instructorId !== user.id) throw new api.ApiError('NOT_MY_COURSE')
  return { course, classes }
}

export async function loadClass(courseId, cohortId, user) {
  const { course, classes } = await loadCourse(courseId, user)
  const item = classes.find((one) => String(one.id) === cohortId)
  if (!item) throw new api.ApiError('CLASS_NOT_FOUND')
  return { course, item, assignments: await api.getAssignments(cohortId) }
}

export async function loadAnswers(courseId, cohortId, assignmentId, user) {
  const { course, item, assignments } = await loadClass(courseId, cohortId, user)
  const assignment = assignments.find((one) => String(one.id) === assignmentId)
  if (!assignment) throw new api.ApiError('ASSIGNMENT_NOT_FOUND')
  return { course, item, assignment, answers: await api.getAnswers(assignmentId) }
}
