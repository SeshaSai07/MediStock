import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

export function normalizeApiError(error) {
  if (error.response) {
    const data = error.response.data;
    return {
      kind: 'http',
      status: error.response.status,
      error: data?.error || error.response.statusText || 'Request Failed',
      message: data?.message || `API responded with HTTP ${error.response.status}`,
      fieldErrors: data?.fieldErrors || null,
      path: data?.path || error.config?.url || null,
    };
  }

  if (error.request) {
    return {
      kind: 'network',
      status: null,
      error: 'Network / CORS Error',
      message: `Unable to reach ${API_BASE_URL}. Confirm medistock-backend is running on port 8080 and CORS allows http://localhost:5173.`,
      fieldErrors: null,
      path: error.config?.url || null,
    };
  }

  return {
    kind: 'unknown',
    status: null,
    error: 'Unexpected Error',
    message: error.message || 'An unexpected error occurred.',
    fieldErrors: null,
    path: null,
  };
}

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    error.apiError = normalizeApiError(error);
    return Promise.reject(error);
  }
);

export default apiClient;
