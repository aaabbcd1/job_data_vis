import request from './request'

const config = (params, signal) => ({ params, signal })

export const getOverview = (params, signal) => request.get('/stats/overview', config(params, signal))
export const getSalary = (params, signal) => request.get('/stats/salary', config(params, signal))
export const getCity = (params, signal) =>
  request.get('/stats/city', config({ ...params, top: 10 }, signal))
export const getSkills = (params, signal) =>
  request.get('/stats/skills', config({ ...params, top: 20 }, signal))
export const getEducation = (params, signal) => request.get('/stats/education', config(params, signal))
export const getCategory = (params, signal) => request.get('/stats/category', config(params, signal))
export const getTrend = (params, signal) => request.get('/stats/trend', config(params, signal))
export const getSalaryFactor = (params, signal) =>
  request.get('/stats/salary-factor', config({ ...params, dimension: 'experience' }, signal))
