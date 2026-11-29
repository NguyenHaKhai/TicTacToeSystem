import {
	createContext,
	useCallback,
	useContext,
	useEffect,
	useMemo,
	useState,
	type ReactNode
} from 'react';
import { useNavigate } from '../router';
import { AUTH_UNAUTHORIZED_EVENT, apiFetch } from '../utils/api';
import { useToast } from './ToastContext';

export type AuthProviderType = 'LOCAL' | 'GOOGLE';

export interface AuthUser {
	id: string;
	email: string;
	name: string;
	authProviders?: AuthProviderType[];
}

export interface AuthContextValue {
	user: AuthUser | null;
	setUser: (user: AuthUser | null) => void;
	isLoading: boolean;
	refreshUser: () => Promise<AuthUser | null>;
	logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
	const [user, setUser] = useState<AuthUser | null>(null);
	const [isLoading, setIsLoading] = useState<boolean>(true);
	const navigate = useNavigate();
	const { showToast } = useToast();

	const refreshUser = useCallback(async (): Promise<AuthUser | null> => {
		try {
			const response = await apiFetch('/api/auth/me', {
				method: 'GET',
				withCredentials: true,
				skipAuthRedirect: true
			});
			if (!response.ok) {
				setUser(null);
				return null;
			}
			const profile = (await response.json()) as AuthUser;
			setUser(profile);
			return profile;
		} catch {
			setUser(null);
			return null;
		}
	}, []);

	// Phase 1: On mount: GET /api/auth/me with credentials: 'include'. Set user or null.
	useEffect(() => {
		let isMounted = true;
		setIsLoading(true);

		fetch('/api/auth/me', { credentials: 'include' })
			.then((res) => (res.ok ? (res.json() as Promise<AuthUser>) : Promise.reject()))
			.then((profile) => {
				if (isMounted) {
					setUser(profile);
				}
			})
			.catch(() => {
				if (isMounted) {
					setUser(null);
				}
			})
			.finally(() => {
				if (isMounted) {
					setIsLoading(false);
				}
			});

		return () => {
			isMounted = false;
		};
	}, []);

	// Listen for 401 responses caught by the apiFetch interceptor
	useEffect(() => {
		const handleUnauthorized = () => {
			setUser((prev) => {
				if (prev !== null) {
					showToast('Your session has expired. Please sign in again.', 'error');
				}
				return null;
			});
		};
		window.addEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);
		return () => window.removeEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);
	}, [showToast]);

	// Phase 5: logout() in AuthContext -> POST /api/auth/logout -> set user = null -> navigate to /login
	const logout = useCallback(async () => {
		try {
			await apiFetch('/api/auth/logout', {
				method: 'POST',
				withCredentials: true,
				skipAuthRedirect: true
			});
		} catch {
			// Even if the network request fails, clear local user state
		} finally {
			setUser(null);
			sessionStorage.removeItem('ttt_active_room');
			showToast('You have been signed out.', 'info');
			navigate('/login', { replace: true });
		}
	}, [navigate, showToast]);

	const value = useMemo<AuthContextValue>(
		() => ({
			user,
			setUser,
			isLoading,
			refreshUser,
			logout
		}),
		[user, isLoading, refreshUser, logout]
	);

	return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
	const ctx = useContext(AuthContext);
	if (!ctx) {
		throw new Error('useAuth must be used within an AuthProvider');
	}
	return ctx;
}
