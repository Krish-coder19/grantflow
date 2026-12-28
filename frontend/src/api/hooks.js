/*
 * ======================================================================
 * FILE: hooks.js
 * Two reusable React hooks used by almost every page:
 * - useFetch(url, params): loads data from a GET endpoint when the page opens (and again
 *   when url/params change). Returns { data, error, loading, reload, setData }.
 * - useAction(): wraps a button action (POST/PUT/DELETE) with busy / error / success state,
 *   so buttons can be disabled while saving and errors shown in <ErrorBox/>.
 * Example: const act = useAction(); act.run(() => api.post(url), 'Saved.');
 * ======================================================================
 */
import { useCallback, useEffect, useState } from 'react';
import api, { errorOf } from './client.js';

/** Loads a GET endpoint; returns { data, error, loading, reload, setData }. */
export function useFetch(url, params) {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const key = JSON.stringify(params || {});

  // Performs the GET request; status 204 (no content) becomes data = null.
  const reload = useCallback(async () => {
    if (!url) return;
    setLoading(true);
    try {
      const r = await api.get(url, { params });
      setData(r.status === 204 ? null : r.data);
      setError(null);
    } catch (e) {
      setError(errorOf(e));
    } finally {
      setLoading(false);
    }
  }, [url, key]);

  // Load automatically when the component appears or the url/params change.
  useEffect(() => {
    reload();
  }, [reload]);

  return { data, error, loading, reload, setData };
}

/** Wraps an async action with busy/error/success state. */
export function useAction() {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [ok, setOk] = useState('');
  // Runs an async action; returns its result, or undefined if it failed (error is set).
  const run = async (fn, successMessage) => {
    setBusy(true);
    setError(null);
    try {
      const result = await fn();
      if (successMessage) setOk(successMessage);
      return result;
    } catch (e) {
      setError(errorOf(e));
      return undefined;
    } finally {
      setBusy(false);
    }
  };
  return { busy, error, setError, ok, setOk, run };
}
