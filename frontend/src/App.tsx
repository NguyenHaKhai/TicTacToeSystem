import { useEffect, useState } from 'react';
import './App.css';
import { MultiplayerRoom } from './components/MultiplayerRoom';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { DashboardPage } from './pages/DashboardPage';
import { ForgotPasswordPage } from './pages/ForgotPasswordPage';
import { LoginPage } from './pages/LoginPage';
import { OAuth2RedirectPage } from './pages/OAuth2RedirectPage';
import { RegisterPage } from './pages/RegisterPage';
import { ResetPasswordPage } from './pages/ResetPasswordPage';
import { SettingsPage } from './pages/SettingsPage';
import { RouterProvider, useLocation, useNavigate } from './router';
import type { MultiplayerMessage } from './types/game';

function AppRoutes() {
	const { pathname } = useLocation();
	const navigate = useNavigate();
	const [createdRoom, setCreatedRoom] = useState<MultiplayerMessage | null>(null);

	useEffect(() => {
		if (pathname === '/') {
			window.history.replaceState({}, '', '/dashboard');
		}
	}, [pathname]);

	if (pathname === '/login') {
		return <LoginPage />;
	}

	if (pathname === '/register') {
		return <RegisterPage />;
	}

	if (pathname === '/oauth2/redirect') {
		return <OAuth2RedirectPage />;
	}

	if (pathname === '/forgot-password') {
		return <ForgotPasswordPage />;
	}

	if (pathname === '/reset-password') {
		return <ResetPasswordPage />;
	}

	if (pathname === '/settings') {
		return (
			<ProtectedRoute>
				<SettingsPage />
			</ProtectedRoute>
		);
	}

	if (pathname.startsWith('/game')) {
		const pathGameCode = pathname.replace(/^\/game\/?/, '').split('/')[0] || '';
		return (
			<MultiplayerRoom
				pathGameCode={pathGameCode}
				initialRoom={createdRoom}
				onLeave={() => {
					setCreatedRoom(null);
					navigate('/dashboard');
				}}
			/>
		);
	}

	return (
		<DashboardPage
			onRoomCreated={(roomData) => {
				setCreatedRoom(roomData);
				navigate('/game');
			}}
		/>
	);
}

function App() {
	return (
		<RouterProvider>
			<ToastProvider>
				<AuthProvider>
					<AppRoutes />
				</AuthProvider>
			</ToastProvider>
		</RouterProvider>
	);
}

export default App;
