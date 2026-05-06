import { create } from 'zustand';
import api from '../services/api';
import useNotificationStore from './notificationStore';

const useAuthStore = create((set) => ({
  user: null,
  token: null,
  isAuthenticated: false,
  isLoading: false,

  login: async (email) => {
    const response = await api.get('/auth/callback', { params: { email } });
    const { token, userId, email: userEmail, displayAlias } = response.data;

    localStorage.setItem('bitsbids_token', token);

    set({
      token,
      user: { id: userId, email: userEmail, displayAlias },
      isAuthenticated: true,
    });

    useNotificationStore.getState().connectSSE();
    useNotificationStore.getState().fetchUnreadCount();
  },

  logout: async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Logout even if the API call fails
    }
    useNotificationStore.getState().disconnectSSE();
    localStorage.removeItem('bitsbids_token');
    set({ user: null, token: null, isAuthenticated: false });
  },

  fetchMe: async () => {
    const response = await api.get('/auth/me');
    const { id, displayAlias, email, walletBalance } = response.data;
    set({
      user: { id, displayAlias, email, walletBalance },
      isAuthenticated: true,
    });
  },

  initialize: async () => {
    const token = localStorage.getItem('bitsbids_token');
    if (!token) {
      set({ isLoading: false });
      return;
    }
    set({ token, isLoading: true });
    try {
      const response = await api.get('/auth/me');
      const { id, displayAlias, email, walletBalance } = response.data;
      set({
        user: { id, displayAlias, email, walletBalance },
        isAuthenticated: true,
        isLoading: false,
      });

      useNotificationStore.getState().connectSSE();
      useNotificationStore.getState().fetchUnreadCount();
    } catch {
      localStorage.removeItem('bitsbids_token');
      set({ user: null, token: null, isAuthenticated: false, isLoading: false });
    }
  },
}));

export default useAuthStore;
