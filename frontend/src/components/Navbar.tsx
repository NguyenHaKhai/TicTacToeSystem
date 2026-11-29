import { useAuth } from '../context/AuthContext';
import { Link, useLocation } from '../router';

export function Navbar() {
	const { user, isLoading, logout } = useAuth();
	const { pathname } = useLocation();

	if (isLoading) {
		return (
			<nav className="user-topbar" aria-label="Account navigation" aria-busy="true">
				<div className="skeleton-block skeleton-pill" style={{ marginLeft: 'auto' }} />
			</nav>
		);
	}

	if (!user) {
		return (
			<nav className="user-topbar" aria-label="Account navigation">
				<div className="user-actions" style={{ marginLeft: 'auto' }}>
					{pathname !== '/dashboard' && pathname !== '/' && (
						<Link to="/dashboard" className="nav-btn">
							Play
						</Link>
					)}
					<Link to="/login" className="nav-btn">
						Log in
					</Link>
					<Link to="/register" className="nav-btn active">
						Sign up
					</Link>
				</div>
			</nav>
		);
	}

	const displayIdentity = user.name?.trim() || user.email;
	const showEmailSub = Boolean(
		user.name && user.name.trim().toLowerCase() !== user.email.toLowerCase()
	);

	return (
		<nav className="user-topbar" aria-label="Account navigation">
			<div className="user-identity" title={user.email}>
				<span className="user-dot" aria-hidden="true" />
				<div className="user-identity-text">
					<span className="user-name">{displayIdentity}</span>
					{showEmailSub && <span className="user-email">{user.email}</span>}
				</div>
			</div>

			<div className="user-actions">
				{pathname !== '/dashboard' && pathname !== '/' && (
					<Link to="/dashboard" className="nav-btn">
						Dashboard
					</Link>
				)}
				<Link
					to="/settings"
					className={`nav-btn ${pathname === '/settings' ? 'active' : ''}`}
					aria-current={pathname === '/settings' ? 'page' : undefined}
				>
					Settings
				</Link>
				<button type="button" className="nav-btn nav-btn-logout" onClick={logout}>
					Log out
				</button>
			</div>
		</nav>
	);
}
