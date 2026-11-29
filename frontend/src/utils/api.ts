import { navigateTo } from '../router';
import { API_BASE_URL } from './board';

export const AUTH_UNAUTHORIZED_EVENT = 'ttt:auth-unauthorized';

const PUBLIC_AUTH_PATHS = new Set([
	'/login',
	'/register',
	'/forgot-password',
	'/reset-password',
	'/oauth2/redirect'
]);

export interface ApiFetchOptions extends RequestInit {
	skipAuthRedirect?: boolean;
	withCredentials?: boolean;
}

function resolveUrl(pathOrUrl: string): string {
	if (/^https?:\/\//i.test(pathOrUrl)) {
		return pathOrUrl;
	}
	if (!API_BASE_URL) {
		return pathOrUrl.startsWith('/') ? pathOrUrl : `/${pathOrUrl}`;
	}
	const base = API_BASE_URL.endsWith('/') ? API_BASE_URL.slice(0, -1) : API_BASE_URL;
	const suffix = pathOrUrl.startsWith('/') ? pathOrUrl : `/${pathOrUrl}`;
	return `${base}${suffix}`;
}

/**
 * Fetch wrapper with `withCredentials: true` (`credentials: 'include'`)
 * and a 401 interceptor that redirects to `/login`.
 */
export async function apiFetch(input: string, options: ApiFetchOptions = {}): Promise<Response> {
	const { skipAuthRedirect = false, withCredentials = true, headers, ...rest } = options;

	const mergedHeaders = new Headers(headers);
	if (
		rest.body &&
		typeof rest.body === 'string' &&
		!mergedHeaders.has('Content-Type')
	) {
		mergedHeaders.set('Content-Type', 'application/json');
	}

	const response = await fetch(resolveUrl(input), {
		...rest,
		headers: mergedHeaders,
		credentials: withCredentials ? 'include' : (rest.credentials ?? 'same-origin')
	});

	if (response.status === 401 && !skipAuthRedirect) {
		const currentPathname = window.location.pathname;
		const currentSearch = window.location.search;
		window.dispatchEvent(new CustomEvent(AUTH_UNAUTHORIZED_EVENT));

		if (!PUBLIC_AUTH_PATHS.has(currentPathname)) {
			const currentTarget = `${currentPathname}${currentSearch}`;
			const loginUrl =
				currentTarget && currentTarget !== '/' && currentTarget !== '/dashboard'
					? `/login?redirect=${encodeURIComponent(currentTarget)}`
					: '/login';
			navigateTo(loginUrl, { replace: true });
		}
	}

	return response;
}
