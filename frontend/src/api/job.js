import request from './request'

export const searchJobs = (params) => request.get('/jobs', { params })
export const getJob = (id) => request.get(`/jobs/${id}`)
export const addFavorite = (jobId) => request.post(`/user/favorites/${jobId}`)
export const removeFavorite = (jobId) => request.delete(`/user/favorites/${jobId}`)
export const listFavorites = (params) => request.get('/user/favorites', { params })
