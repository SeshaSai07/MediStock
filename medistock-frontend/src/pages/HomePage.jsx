import { useCallback, useEffect, useState } from 'react';
import apiClient, { API_BASE_URL, formatApiError } from '../api/client.js';

export default function HomePage() {
  const [status, setStatus] = useState('loading'); // 'loading' | 'connected' | 'error'
  const [categories, setCategories] = useState([]);
  const [errorInfo, setErrorInfo] = useState(null);
  const [lastChecked, setLastChecked] = useState(null);

  const checkConnectivity = useCallback(async () => {
    setStatus('loading');
    setErrorInfo(null);

    try {
      const response = await apiClient.get('/categories');
      const items = Array.isArray(response.data) ? response.data : [];
      setCategories(items);
      setStatus('connected');
      setLastChecked(new Date().toLocaleTimeString());
      console.info(
        `[MediStock Day 1] GET ${API_BASE_URL}/categories succeeded (${response.status}) — ${items.length} categories loaded (CORS OK).`
      );
    } catch (error) {
      const formatted = formatApiError(error);
      setCategories([]);
      setErrorInfo(formatted);
      setStatus('error');
      setLastChecked(new Date().toLocaleTimeString());
      console.error(
        `[MediStock Day 1] GET ${API_BASE_URL}/categories failed:`,
        formatted,
        error
      );
    }
  }, []);

  useEffect(() => {
    checkConnectivity();
  }, [checkConnectivity]);

  return (
    <section>
      <div className="page-header">
        <div>
          <h1 className="page-title">Day 1 Connectivity Check</h1>
          <p className="page-subtitle">
            Verifies live backend connectivity and CORS policy by calling{' '}
            <code>GET /api/categories</code>.
          </p>
        </div>
        <button
          type="button"
          className="btn"
          onClick={checkConnectivity}
          disabled={status === 'loading'}
        >
          {status === 'loading' ? 'Checking...' : 'Retry Check'}
        </button>
      </div>

      <div className="card">
        <div className="meta-row">
          <span>
            API Base URL: <code>{API_BASE_URL}</code>
          </span>
          <span>
            Endpoint: <code>GET /categories</code>
          </span>
          {lastChecked && (
            <span>
              Last checked: <strong>{lastChecked}</strong>
            </span>
          )}
        </div>

        {status === 'loading' && (
          <div className="status-banner loading" role="status">
            <p className="status-title">Contacting backend API...</p>
            <p className="status-detail">
              Requesting <code>{API_BASE_URL}/categories</code> to confirm server reachability and
              CORS headers.
            </p>
          </div>
        )}

        {status === 'connected' && (
          <>
            <div className="status-banner ok" role="status">
              <p className="status-title">
                Connected &amp; CORS verified — {categories.length}{' '}
                {categories.length === 1 ? 'category' : 'categories'} found
              </p>
              <p className="status-detail">
                The frontend at <code>{window.location.origin}</code> successfully read JSON from{' '}
                <code>{API_BASE_URL}/categories</code>.
              </p>
            </div>

            {categories.length === 0 ? (
              <div className="empty-state">
                No categories exist in the database yet. Use the <code>curl</code> commands in the
                Day 1 verification guide to seed records via <code>POST /api/categories</code>, then
                click <strong>Retry Check</strong>.
              </div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Name</th>
                      <th>Description</th>
                    </tr>
                  </thead>
                  <tbody>
                    {categories.map((category) => (
                      <tr key={category.id}>
                        <td>{category.id}</td>
                        <td>
                          <strong>{category.name}</strong>
                        </td>
                        <td>{category.description || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}

        {status === 'error' && errorInfo && (
          <div className="status-banner error" role="alert">
            <p className="status-title">{errorInfo.title}</p>
            <p className="status-detail">{errorInfo.detail}</p>
          </div>
        )}
      </div>
    </section>
  );
}
