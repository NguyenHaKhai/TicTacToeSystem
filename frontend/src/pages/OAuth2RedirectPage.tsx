import { useEffect } from 'react';
import { LoadingSkeleton } from '../components/LoadingSkeleton';
import { useAuth, type AuthUser } from '../context/AuthContext';
import { useNavigate } from '../router';

// Phase 3 — OAuth2 Redirect Handler
// No JWT parsing. No ?token= handling.
export function OAuth2RedirectPage() {
	const { setUser } = useAuth();
	const navigate = useNavigate();

	useEffect(() => {
		fetch('/api/auth/me', { credentials: 'include' })
			.then((r) => (r.ok ? (r.json() as Promise<AuthUser>) : Promise.reject()))
			.then((user) => {
				setUser(user);
				navigate('/dashboard', { replace: true });
			})
			.catch(() => navigate('/login?error=oauth_failed', { replace: true }));
	}, [navigate, setUser]);

	return <LoadingSkeleton label="Completing Google sign-in..." variant="dashboard" />;
}
