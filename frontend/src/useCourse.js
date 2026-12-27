import { useCallback } from 'react'
import * as api from './api.js'
import { useLoad } from './useLoad.js'

export function useCourse(courseId, user) {
  const isStudent = user.role === 'STUDENT'
  const load = useCallback(async () => {
    const [course, cohorts, myClasses] = await Promise.all([
      api.getCourse(courseId),
      api.getCohorts(courseId),
      isStudent ? api.getMyClasses() : [],
    ])
    return { course, cohorts, myClasses }
  }, [courseId, isStudent])
  const { data, error, reload, setData } = useLoad(load)

  return {
    data: String(data?.course.id) === courseId ? data : null, // not the course we just left
    error,
    reload,
    setMyClasses: (myClasses) => setData({ ...data, myClasses }),
  }
}

export function findMyClass({ cohorts, myClasses }) {
  const mine = myClasses.filter((item) => cohorts.some((cohort) => cohort.id === item.cohortId))
  return mine.find((item) => item.status === 'ACTIVE') ?? mine.find((item) => item.status !== 'WITHDRAWN')
}
