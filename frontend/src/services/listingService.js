import api from './api';

export function createListing(data) {
  return api.post('/listings', data);
}

export function uploadMedia(listingId, files) {
  const formData = new FormData();
  files.forEach((file) => formData.append('files', file));
  return api.post(`/listings/${listingId}/media`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
}

export function getListing(id) {
  return api.get(`/listings/${id}`);
}

export function getListings(params = {}) {
  return api.get('/listings', { params });
}

export function deleteListing(id) {
  return api.delete(`/listings/${id}`);
}
