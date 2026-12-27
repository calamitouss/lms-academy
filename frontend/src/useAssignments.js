import { useCallback } from 'react'
import * as api from './api.js'
import { utcDate } from './dates.js'
import { useLoad } from './useLoad.js'

const NOT_ALLOWED = ['FORBIDDEN', 'NOT_FOUND', 'VALIDATION_FAILED']

export function useAssignments(cohortId) {
  const load = useCallback(async () => {
    try {
      const [myClasses, assignments, submissions] = await Promise.all([
        api.getMyClasses(),
        api.getAssignments(cohortId),
        api.getMySubmissions(cohortId),
      ])
      const myClass = myClasses.find((item) => String(item.cohortId) === cohortId)
      return { myClass, assignments, submissions }
    } catch (problem) {
      throw NOT_ALLOWED.includes(problem.code) ? new api.ApiError('NOT_MY_CLASS') : problem
    }
  }, [cohortId])
  const { setData, ...rest } = useLoad(load)
  const addSubmission = (submission) => setData((data) => ({ ...data, submissions: [...data.submissions, submission] }))
  return { ...rest, addSubmission }
}

// late = can still send, but loses points
export function getState(assignment, submission, myClass) {
  if (submission) return submission.status === 'GRADED' ? 'graded' : 'sent'
  if (myClass.status !== 'ACTIVE') return 'missed'
  if (new Date() <= utcDate(assignment.dueAt)) return 'open'
  return assignment.latePolicy === 'REJECT_LATE' ? 'missed' : 'late'
}
