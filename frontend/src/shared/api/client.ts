/** Minimal fetch wrapper: HTTP Basic credentials kept in sessionStorage, RFC 7807 problems mapped to ApiError. */
const KEY = 'wallcraft.credentials';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string | null,
    message: string,
    readonly violations: string[] = [],
  ) {
    super(message);
  }
}

export function setCredentials(username: string, password: string): void {
  sessionStorage.setItem(KEY, btoa(unescape(encodeURIComponent(`${username}:${password}`))));
}

export function clearCredentials(): void {
  sessionStorage.removeItem(KEY);
}

export function hasCredentials(): boolean {
  return sessionStorage.getItem(KEY) !== null;
}

function headers(extra?: HeadersInit): Headers {
  const h = new Headers(extra);
  const c = sessionStorage.getItem(KEY);
  if (c) h.set('Authorization', `Basic ${c}`);
  h.set('X-Requested-With', 'XMLHttpRequest');
  return h;
}

async function toError(res: Response): Promise<ApiError> {
  let body: Record<string, unknown> = {};
  try {
    body = await res.json();
  } catch {
    /* not JSON */
  }
  const violations = Array.isArray(body.violations) ? (body.violations as unknown[]).map(String) : [];
  const message = (body.detail as string) || (body.title as string) || `${res.status} ${res.statusText}`;
  if (res.status === 401) clearCredentials();
  return new ApiError(res.status, (body.code as string) ?? null, message, violations);
}

export async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const init: RequestInit = { method, headers: headers() };
  if (body instanceof FormData) {
    init.body = body;
  } else if (body !== undefined) {
    (init.headers as Headers).set('Content-Type', 'application/json');
    init.body = JSON.stringify(body);
  }
  const res = await fetch(path, init);
  if (!res.ok) throw await toError(res);
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export async function fetchBlob(path: string): Promise<Blob> {
  const res = await fetch(path, { headers: headers() });
  if (!res.ok) throw await toError(res);
  return res.blob();
}

export const api = {
  get: <T>(p: string) => request<T>('GET', p),
  post: <T>(p: string, b?: unknown) => request<T>('POST', p, b),
  put: <T>(p: string, b?: unknown) => request<T>('PUT', p, b),
  del: <T>(p: string) => request<T>('DELETE', p),
};
