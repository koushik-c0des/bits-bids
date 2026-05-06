import api from './api';

export function placeBid(listingId, amount) {
  return api.post(`/listings/${listingId}/bids`, { amount });
}

export function getBidHistory(listingId) {
  return api.get(`/listings/${listingId}/bids`);
}

export function acceptBid(listingId) {
  return api.post(`/listings/${listingId}/bids/accept`);
}

export function rejectBid(listingId) {
  return api.post(`/listings/${listingId}/bids/reject`);
}
