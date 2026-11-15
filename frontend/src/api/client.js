import axios from 'axios';

const client = axios.create({
  // Empty VITE_API_BASE_URL => relative '/api', served by the Vite dev proxy (see vite.config.js).
  baseURL: `${(import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')}/api`,
});

client.interceptors.request.use((config) => {
  const token = localStorage.getItem('dtp_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  (res) => res,
  (err) => {
    const message = err.response?.data?.message || err.message || 'Something went wrong';
    return Promise.reject(new Error(message));
  }
);

export default client;
