import { create } from 'zustand';
import { getUnreadCount, getNotifications, markAsRead as markAsReadApi } from '../services/notificationService';

const useNotificationStore = create((set, get) => ({
  unreadCount: 0,
  notifications: [],
  eventSource: null,

  fetchUnreadCount: async () => {
    try {
      const response = await getUnreadCount();
      set({ unreadCount: response.data.count });
    } catch {
      // silently ignore
    }
  },

  fetchNotifications: async (page = 0) => {
    try {
      const response = await getNotifications(page);
      set({ notifications: response.data.content || [] });
    } catch {
      // silently ignore
    }
  },

  markAsRead: async (id) => {
    try {
      await markAsReadApi(id);
      set((state) => ({
        notifications: state.notifications.map((n) =>
          n.id === id ? { ...n, read: true } : n
        ),
        unreadCount: Math.max(0, state.unreadCount - 1),
      }));
    } catch {
      // silently ignore
    }
  },

  connectSSE: () => {
    const existing = get().eventSource;
    if (existing) {
      existing.close();
    }

    const token = localStorage.getItem('bitsbids_token');
    if (!token) return;

    const es = new EventSource(`/api/notifications/stream?token=${token}`);

    es.addEventListener('notification', (event) => {
      set((state) => ({ unreadCount: state.unreadCount + 1 }));
    });

    es.onerror = () => {
      es.close();
      set({ eventSource: null });
    };

    set({ eventSource: es });
  },

  disconnectSSE: () => {
    const es = get().eventSource;
    if (es) {
      es.close();
      set({ eventSource: null });
    }
  },
}));

export default useNotificationStore;
