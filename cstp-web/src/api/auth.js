import request from './request'

export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const logout = () => request.post('/auth/logout')
export const getProfile = () => request.get('/user/profile')
export const updateProfile = (form) => request.put('/user/profile', form)
