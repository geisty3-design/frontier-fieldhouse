import React from 'react';

declare global {
  interface ImportMeta {
    readonly env?: Record<string, string>;
  }
  interface Window {
    google?: {
      accounts: {
        oauth2: {
          initTokenClient: (config: {
            client_id: string;
            scope: string;
            callback: (res: {
              access_token?: string;
              expires_in?: number;
              error?: string;
              error_description?: string;
            }) => void;
            error_callback?: (err: { type: string; message?: string }) => void;
          }) => { requestAccessToken: (cfg?: { prompt?: string }) => void };
          revoke: (token: string, done?: () => void) => void;
        };
      };
    };
  }
}

// Strictly least-privilege READ-ONLY scopes: never writes or modifies Chad's Calendar or Gmail.
export const SCOPES: string[] = [
  'https://www.googleapis.com/auth/calendar.events.readonly',
  'https://www.googleapis.com/auth/gmail.readonly',
];

const DEFAULT_EXPIRY_S = 3599;
const EXPIRY_BUFFER_S = 300;
const AUTH_TIMEOUT_MS = 60_000;
const PLACEHOLDER_CLIENT_ID = 'YOUR_CLIENT_ID.apps.googleusercontent.com';

let tokenClient: { requestAccessToken: (cfg?: { prompt?: string }) => void } | null = null;
let initializedClientId = '';
let inFlightRequest: Promise<string> | null = null;
let authInitialized = false;
// In-memory only: NEVER localStorage, sessionStorage, or IndexedDB.
let cachedAccessToken: string | null = null;
let tokenExpiryTime: number | null = null;
let runtimePublicClientIdOverride = '';
let pendingResolve: ((token: string) => void) | null = null;
let pendingReject: ((err: Error) => void) | null = null;

export function setRuntimePublicClientId(clientId: string): void {
  const clean = clientId.trim();
  if (clean !== runtimePublicClientIdOverride) {
    runtimePublicClientIdOverride = clean;
    authInitialized = false;
    tokenClient = null;
    initializedClientId = '';
  }
}

export function resolveClientId(): string {
  if (runtimePublicClientIdOverride) return runtimePublicClientIdOverride;
  const fromEnv =
    import.meta.env?.VITE_GOOGLE_CLIENT_ID ||
    (typeof process !== 'undefined' ? process.env?.GOOGLE_CLIENT_ID : '') ||
    '';
  if (!fromEnv || fromEnv === PLACEHOLDER_CLIENT_ID) return '';
  return fromEnv.trim();
}

export function isWorkspaceClientConfigured(): boolean {
  const cid = resolveClientId();
  return Boolean(cid && cid.endsWith('.apps.googleusercontent.com'));
}

export function setAccessToken(token: string, expiresInSeconds = DEFAULT_EXPIRY_S): void {
  cachedAccessToken = token;
  tokenExpiryTime = Date.now() + (expiresInSeconds - EXPIRY_BUFFER_S) * 1000;
}

export function initGoogleAuth(clientId = resolveClientId()): void {
  if (typeof window === 'undefined' || !window.google?.accounts?.oauth2) return;
  if (!clientId || clientId === PLACEHOLDER_CLIENT_ID) {
    console.warn('VITE_GOOGLE_CLIENT_ID is not configured.');
    return;
  }
  if (authInitialized && initializedClientId === clientId && tokenClient) return;

  tokenClient = window.google.accounts.oauth2.initTokenClient({
    client_id: clientId,
    scope: SCOPES.join(' '),
    callback: (res) => {
      const [resolve, reject] = [pendingResolve, pendingReject];
      pendingResolve = pendingReject = null;
      if (res.error) return reject?.(new Error(res.error_description || res.error));
      if (!res.access_token) return reject?.(new Error('No access_token returned by GSI.'));
      if (!resolve) return;
      setAccessToken(res.access_token, res.expires_in || DEFAULT_EXPIRY_S);
      resolve(res.access_token);
    },
    error_callback: (err) => {
      const reject = pendingReject;
      pendingResolve = pendingReject = null;
      reject?.(new Error(err.message || err.type || 'popup_closed_or_blocked'));
    },
  });
  initializedClientId = clientId;
  authInitialized = true;
}

export function hasValidAccessToken(): boolean {
  return Boolean(cachedAccessToken && tokenExpiryTime && Date.now() < tokenExpiryTime);
}

export function clearAccessToken(): void {
  cachedAccessToken = tokenExpiryTime = null;
  const reject = pendingReject;
  pendingResolve = pendingReject = inFlightRequest = null;
  reject?.(new Error('Authentication cleared'));
}

export function revokeAccessToken(): void {
  const token = cachedAccessToken;
  clearAccessToken();
  if (token && typeof window !== 'undefined' && window.google?.accounts?.oauth2) {
    window.google.accounts.oauth2.revoke(token, () => {});
  }
}

export async function getAccessToken(
  options: { interactive?: boolean; prompt?: string } = { interactive: true }
): Promise<string> {
  if (hasValidAccessToken() && cachedAccessToken) return cachedAccessToken;
  if (!options.interactive) throw new Error('Not authenticated');
  if (!authInitialized) initGoogleAuth();
  if (!tokenClient) {
    throw new Error(
      'Google OAuth Web Client ID not configured yet. Paste your public *.apps.googleusercontent.com Client ID below (or use Paste Email / .ICS).'
    );
  }
  if (inFlightRequest) return inFlightRequest;

  const client = tokenClient;
  inFlightRequest = new Promise<string>((resolve, reject) => {
    const tid = window.setTimeout(() => {
      if (!pendingReject) return;
      pendingResolve = pendingReject = inFlightRequest = null;
      reject(new Error('timeout: Google authorization popup timed out.'));
    }, AUTH_TIMEOUT_MS);

    pendingResolve = (t) => {
      window.clearTimeout(tid);
      inFlightRequest = null;
      resolve(t);
    };
    pendingReject = (e) => {
      window.clearTimeout(tid);
      inFlightRequest = null;
      reject(e);
    };
    try {
      client.requestAccessToken(options.prompt !== undefined ? { prompt: options.prompt } : {});
    } catch (err) {
      window.clearTimeout(tid);
      pendingResolve = pendingReject = null;
      inFlightRequest = null;
      reject(err instanceof Error ? err : new Error(String(err)));
    }
  });
  return inFlightRequest;
}

export async function fetchWorkspaceApi<T = unknown>(
  url: string,
  init: RequestInit = {},
  options: { interactive?: boolean } = { interactive: true }
): Promise<T> {
  const token = await getAccessToken({ interactive: options.interactive });
  const headers = new Headers(init.headers || {});
  headers.set('Authorization', `Bearer ${token}`);
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');

  const res = await fetch(url, { ...init, headers });
  if (res.status === 401) {
    clearAccessToken();
    throw new Error('401 Unauthorized: Google Workspace session expired. Please authorize again.');
  }
  if (!res.ok) {
    throw new Error(
      `Google Workspace API Error (${res.status}): ${(await res.text()) || res.statusText}`
    );
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T);
}

export function GoogleAuthorizeButton({
  onClick,
  label = 'Authorize Google Calendar & Gmail (Read-Only)',
}: {
  onClick: () => void;
  label?: string;
}): React.ReactElement {
  return React.createElement(
    'button',
    {
      type: 'button',
      onClick,
      className:
        'gsi-material-button inline-flex items-center gap-3 rounded-xl border border-neutral-600 bg-neutral-900 px-4 py-2.5 text-xs font-extrabold text-white shadow-sm transition hover:bg-neutral-800',
    },
    React.createElement(
      'svg',
      {
        version: '1.1',
        xmlns: 'http://www.w3.org/2000/svg',
        viewBox: '0 0 48 48',
        className: 'h-5 w-5 shrink-0',
        'aria-hidden': 'true',
      },
      React.createElement('path', {
        fill: '#EA4335',
        d: 'M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z',
      }),
      React.createElement('path', {
        fill: '#4285F4',
        d: 'M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z',
      }),
      React.createElement('path', {
        fill: '#FBBC05',
        d: 'M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z',
      }),
      React.createElement('path', {
        fill: '#34A853',
        d: 'M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l7.98 6.19C6.51 42.62 14.62 48 24 48z',
      })
    ),
    React.createElement('span', null, label)
  );
}
