import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' }
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('bugflow.token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/')) {
      window.dispatchEvent(new Event('bugflow:unauthorized'));
    }
    return Promise.reject(error);
  }
);

export const authApi = {
  login: (body) => api.post('/auth/login', body),
  register: (body) => api.post('/auth/register', body),
  me: () => api.get('/auth/me')
};

export const dashboardApi = { get: () => api.get('/dashboard') };
export const projectApi = {
  list: (params = {}) => api.get('/projects', { params }),
  get: (id) => api.get(`/projects/${id}`),
  create: (body) => api.post('/projects', body),
  update: (id, body) => api.put(`/projects/${id}`, body),
  remove: (id) => api.delete(`/projects/${id}`),
  team: (id) => api.get(`/projects/${id}/team`),
  addMember: (id, userId) => api.post(`/projects/${id}/team`, { userId }),
  removeMember: (id, userId) => api.delete(`/projects/${id}/team/${userId}`)
};

export const ticketApi = {
  list: (params = {}) => api.get('/tickets', { params }),
  get: (id) => api.get(`/tickets/${id}`),
  create: (body) => api.post('/tickets', body),
  update: (id, body) => api.put(`/tickets/${id}`, body),
  status: (id, status) => api.patch(`/tickets/${id}/status`, { status }),
  remove: (id) => api.delete(`/tickets/${id}`),
  comments: (id) => api.get(`/tickets/${id}/comments`),
  addComment: (id, body) => api.post(`/tickets/${id}/comments`, { body }),
  editComment: (id, commentId, body) => api.put(`/tickets/${id}/comments/${commentId}`, { body }),
  deleteComment: (id, commentId) => api.delete(`/tickets/${id}/comments/${commentId}`),
  activity: (id) => api.get(`/tickets/${id}/activity`),
  attachments: (id) => api.get(`/tickets/${id}/attachments`),
  upload: (id, file) => api.post(`/tickets/${id}/attachments`, file, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }),
  download: (id, attachmentId) => api.get(`/tickets/${id}/attachments/${attachmentId}`, { responseType: 'blob' }),
  deleteAttachment: (id, attachmentId) => api.delete(`/tickets/${id}/attachments/${attachmentId}`)
};

export const userApi = {
  me: () => api.get('/users/me'),
  list: (params = {}) => api.get('/users', { params }),
  update: (id, body) => api.patch(`/users/${id}`, body)
};

export const notificationApi = {
  list: (params = {}) => api.get('/notifications', { params }),
  unread: () => api.get('/notifications/unread-count'),
  markRead: (id) => api.patch(`/notifications/${id}/read`),
  markAllRead: () => api.patch('/notifications/read-all')
};

export default api;
