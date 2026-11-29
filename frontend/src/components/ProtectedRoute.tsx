import type { ReactNode } from 'react';
import { useAuth } from '../context/AuthContext';
import { Navigate, useLocation } from '../router';
import { LoadingSkeleton } from './LoadingSkeleton';

interface ProtectedRouteProps {
	children: ReactNode;
}

export function ProtectedRoute({ children }: ProtectedRouteProps) {
	const { user, isLoading } = useAuth();
	const location = useLocation();

	if (isLoading) {
		return <LoadingSkeleton label="Checking authentication status..." variant="dashboard" />;
	}

	if (!user) {
		const target = `${location.pathname}${location.search}`;
		const redirectQuery =
			target && target !== '/' && target !== '/dashboard'
				? `?redirect=${encodeURIComponent(target)}`
				: '';
		return <Navigate to={`/login${redirectQuery}`} replace />;
	}

	return <>{children}</>;
}
