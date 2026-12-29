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

export function formatApiError(error) {
  if (error.response) {
    const serverMessage =
      error.response.data?.message || error.response.statusText || 'Request failed';
    return {
      kind: 'http',
      status: error.response.status,
      title: `API responded with HTTP ${error.response.status}`,
      detail: serverMessage,
    };
  }

  if (error.request) {
    return {
      kind: 'network',
      status: null,
      title: 'Connection or CORS error',
      detail:
        `Unable to reach ${API_BASE_URL}. Verify that medistock-backend is running on port 8080, ` +
        'PostgreSQL is accessible, and CORS allows origin http://localhost:5173.',
    };
  }

  return {
    kind: 'unknown',
    status: null,
    title: 'Unexpected request error',
    detail: error.message || 'An unexpected error occurred while calling the API.',
  };
}

export default apiClient;
