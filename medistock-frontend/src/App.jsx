import { useCallback, useEffect, useState } from 'react';
import apiClient, { API_BASE_URL } from './api/client.js';

const ENDPOINTS = [
  { method: 'GET', path: '/api/health', desc: 'Backend health & CORS check' },
  { method: 'GET/POST', path: '/api/categories', desc: 'List & create medicine categories' },
  { method: 'GET/PUT/DELETE', path: '/api/categories/{id}', desc: 'Read, update & delete category' },
  { method: 'GET/POST', path: '/api/suppliers?search=', desc: 'List/search & create suppliers' },
  { method: 'GET/PUT/DELETE', path: '/api/suppliers/{id}', desc: 'Read, update & delete supplier' },
];

export default function App() {
  const [checking, setChecking] = useState(true);
  const [backendStatus, setBackendStatus] = useState('CHECKING'); // 'CHECKING' | 'UP' | 'DOWN'
  const [serviceName, setServiceName] = useState(null);
  const [errorMessage, setErrorMessage] = useState(null);
  const [lastChecked, setLastChecked] = useState(null);

  const checkHealth = useCallback(async () => {
    setChecking(true);
    setErrorMessage(null);

    try {
      const response = await apiClient.get('/health');
      const status = response.data?.status === 'UP' ? 'UP' : 'DOWN';
      setBackendStatus(status);
      setServiceName(response.data?.service || 'MediStock API');
      setLastChecked(new Date().toLocaleTimeString());
    } catch (error) {
      setBackendStatus('DOWN');
      setServiceName(null);
      setErrorMessage(
        error.apiError?.message || `Unable to reach ${API_BASE_URL}/health`
      );
      setLastChecked(new Date().toLocaleTimeString());
    } finally {
      setChecking(false);
    }
  }, []);

  useEffect(() => {
    checkHealth();
  }, [checkHealth]);

  const isUp = backendStatus === 'UP';

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-900">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-4xl mx-auto px-6 py-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="w-8 h-8 rounded-lg bg-teal-700 text-white font-bold flex items-center justify-center text-lg">
              +
            </span>
            <div>
              <h1 className="text-lg font-bold tracking-tight text-teal-900 leading-none">
                MediStock
              </h1>
              <p className="text-xs text-slate-500 mt-0.5">
                Smart Pharmacy Inventory Management System
              </p>
            </div>
          </div>
          <span className="text-xs font-semibold px-2.5 py-1 rounded-full bg-teal-50 text-teal-800 border border-teal-200">
            Day 1 • Foundation
          </span>
        </div>
      </header>

      <main className="flex-1 max-w-4xl w-full mx-auto px-6 py-10 space-y-6">
        <section className="bg-white border border-slate-200 rounded-xl shadow-xs p-6">
          <div className="flex flex-wrap items-start justify-between gap-4 mb-5">
            <div>
              <h2 className="text-xl font-semibold text-slate-900">
                Backend Connection Status
              </h2>
              <p className="text-sm text-slate-500 mt-1">
                Live check against <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">{API_BASE_URL}/health</code>
              </p>
            </div>
            <button
              type="button"
              onClick={checkHealth}
              disabled={checking}
              className="px-4 py-2 rounded-lg text-sm font-semibold bg-teal-700 text-white hover:bg-teal-800 disabled:opacity-60 cursor-pointer transition-colors"
            >
              {checking ? 'Checking...' : 'Refresh Status'}
            </button>
          </div>

          <div
            className={`rounded-lg border p-4 flex flex-wrap items-center justify-between gap-3 ${
              checking
                ? 'bg-slate-50 border-slate-200 text-slate-700'
                : isUp
                ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                : 'bg-rose-50 border-rose-200 text-rose-900'
            }`}
            role={isUp ? 'status' : 'alert'}
          >
            <div>
              <p className="text-sm font-semibold">
                {checking
                  ? 'Contacting backend API...'
                  : isUp
                  ? `Connected to ${serviceName}`
                  : 'Backend is unreachable or returned an error'}
              </p>
              {errorMessage && (
                <p className="text-xs mt-1 text-rose-800">{errorMessage}</p>
              )}
              {!checking && isUp && lastChecked && (
                <p className="text-xs mt-1 text-emerald-700">
                  CORS check passed • Last checked at {lastChecked}
                </p>
              )}
            </div>

            <span
              className={`text-xs font-bold tracking-wider px-3 py-1 rounded-full ${
                checking
                  ? 'bg-slate-200 text-slate-700'
                  : isUp
                  ? 'bg-emerald-600 text-white'
                  : 'bg-rose-600 text-white'
              }`}
            >
              {checking ? 'CHECKING' : backendStatus}
            </span>
          </div>
        </section>

        <section className="bg-white border border-slate-200 rounded-xl shadow-xs p-6">
          <h3 className="text-base font-semibold text-slate-900 mb-3">
            Day 1 REST API Contracts
          </h3>
          <div className="divide-y divide-slate-100">
            {ENDPOINTS.map((ep) => (
              <div
                key={ep.path}
                className="py-2.5 flex flex-wrap items-center justify-between gap-2 text-sm"
              >
                <div className="flex items-center gap-2.5">
                  <span className="font-mono text-[11px] font-semibold px-2 py-0.5 rounded bg-slate-100 text-slate-700">
                    {ep.method}
                  </span>
                  <code className="font-mono text-xs text-teal-800">{ep.path}</code>
                </div>
                <span className="text-slate-500 text-xs">{ep.desc}</span>
              </div>
            ))}
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-200 bg-white py-3 text-center text-xs text-slate-500">
        MediStock • Day 1 Sprint (Spring Boot 3 • React + Vite + Tailwind • Supabase PostgreSQL)
      </footer>
    </div>
  );
}
