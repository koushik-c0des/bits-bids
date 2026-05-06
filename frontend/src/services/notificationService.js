import api from './api';

export function getNotifications(page = 0, size = 20) {
  return api.get('/notifications', { params: { page, size } });
}

export function markAsRead(id) {
  return api.put(`/notifications/${id}/read`);
}

export function getUnreadCount() {
  return api.get('/notifications/unread-count');
}
