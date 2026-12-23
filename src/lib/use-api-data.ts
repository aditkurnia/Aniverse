"use client";

import { useEffect, useRef, useState } from "react";

export interface ApiState<T> {
  data: T | null;
  loading: boolean;
  error: string | null;
  reload: () => void;
}

/**
 * Fetch data di browser (dipakai juga oleh build APK/static export).
 * `key` berubah => fetch ulang; `load` tidak perlu stabil.
 */
export function useApiData<T>(key: string, load: () => Promise<T>): ApiState<T> {
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [nonce, setNonce] = useState(0);
  const loadRef = useRef(load);
  loadRef.current = load;

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);

    loadRef
      .current()
      .then((result) => {
        if (!cancelled) {
          setData(result);
          setLoading(false);
        }
      })
      .catch((reason: unknown) => {
        if (!cancelled) {
          setError(reason instanceof Error ? reason.message : "Gagal memuat data");
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [key, nonce]);

  return {
    data,
    loading,
    error,
    reload: () => setNonce((value) => value + 1),
  };
}