export interface RequestOptions {
  headers?: Record<string, string>;
  params?: Record<string, unknown>;
}

/** The part of the site's API client that modules use. An axios instance fits as it is. */
export interface HttpClient {
  get<T>(url: string, options?: RequestOptions): Promise<{ data: T }>;
  post<T>(url: string, body?: unknown, options?: RequestOptions): Promise<{ data: T }>;
  put<T>(url: string, body?: unknown, options?: RequestOptions): Promise<{ data: T }>;
  delete<T>(url: string, options?: RequestOptions): Promise<{ data: T }>;
}

export interface Host {
  /** Must attach the signed-in user's token and show an error message when a request fails. */
  http: HttpClient;
  /** Shows a short success message. */
  notifySuccess: (message: string) => void;
}

let host: Host | null = null;

/** Called once by the site, before it renders. */
export function configureHost(next: Host): void {
  host = next;
}

function requireHost(): Host {
  if (!host) throw new Error('Call configureHost(…) before rendering any foundation module.');
  return host;
}

export const http = (): HttpClient => requireHost().http;

/** Shows `message` once the request succeeds. Failures are already shown by the site's API client. */
export async function withToast<T>(request: Promise<T>, message: string): Promise<T> {
  const result = await request;
  requireHost().notifySuccess(message);
  return result;
}
