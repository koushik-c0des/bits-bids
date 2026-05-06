import axios from 'axios';
import useToastStore from '../store/toastStore';

const api = axios.create({
  baseURL: '/api',
});

// Attach JWT from localStorage on every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('bitsbids_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Handle responses: 401 redirect + network error toast
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (!error.response) {
      // Network error — no response from server
      useToastStore.getState().showToast(
        'Network error. Please check your connection and try again.',
        'error'
      );
    } else if (error.response.status === 401) {
      localStorage.removeItem('bitsbids_token');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export default api;
