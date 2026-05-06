import api from './api';

export const getProfile = () => api.get('/users/profile').then((r) => r.data);

export const getWallet = () => api.get('/users/wallet').then((r) => r.data);

export const getTransactions = (page = 0) =>
  api.get('/users/transactions', { params: { page } }).then((r) => r.data);
