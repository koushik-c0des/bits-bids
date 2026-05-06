import api from './api';

export function sendMessage(listingId, content) {
  return api.post(`/listings/${listingId}/messages`, { content });
}

export function getMessages(listingId) {
  return api.get(`/listings/${listingId}/messages`);
}

export function getThreads() {
  return api.get('/messages/threads');
}
