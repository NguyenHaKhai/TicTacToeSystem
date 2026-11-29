import { Navbar } from '../components/Navbar';
import { useAuth } from '../context/AuthContext';
import { Link } from '../router';

// Phase 5 — Settings page:
// "Link Google account" button -> /oauth2/authorization/google
export function SettingsPage() {
	const { user, logout } = useAuth();

	const hasGoogleLinked = Boolean(user?.authProviders?.includes('GOOGLE'));
	const hasLocalPassword = Boolean(user?.authProviders?.includes('LOCAL'));

	function handleLinkGoogleAccount() {
		window.location.href = '/oauth2/authorization/google';
	}

	return (
		<main className="app-shell">
			<Navbar />

			<header>
				<p className="eyebrow">Tic tac toe &bull; Account Settings</p>
				<h1>Settings.</h1>
			</header>

			<section className="auth-card settings-card" aria-labelledby="profile-heading">
				<h2 id="profile-heading" className="settings-section-title">
					Player Profile
				</h2>

				<dl className="profile-grid">
					<div>
						<dt>Display Name</dt>
						<dd>{user?.name || '—'}</dd>
					</div>
					<div>
						<dt>Email Address</dt>
						<dd>{user?.email || '—'}</dd>
					</div>
					<div>
						<dt>Active Sign-In Methods</dt>
						<dd className="provider-badges">
							{hasLocalPassword && <span className="provider-badge">Email &amp; Password</span>}
							{hasGoogleLinked && <span className="provider-badge">Google OAuth 2.0</span>}
							{!hasLocalPassword && !hasGoogleLinked && (
								<span className="provider-badge">Authenticated Session</span>
							)}
						</dd>
					</div>
				</dl>
			</section>

			<section className="auth-card settings-card" aria-labelledby="linking-heading">
				<h2 id="linking-heading" className="settings-section-title">
					Connected Accounts
				</h2>
				<p className="auth-lead">
					Link your Google account with the same email address ({user?.email}) so you can
					sign in seamlessly with either method.
				</p>

				<div className="settings-action-row">
					{hasGoogleLinked && (
						<span className="linked-status">
							&#10003; Google account linked
						</span>
					)}
					<button
						type="button"
						className="google-btn"
						onClick={handleLinkGoogleAccount}
					>
						<svg
							aria-hidden="true"
							width="18"
							height="18"
							viewBox="0 0 24 24"
							fill="currentColor"
						>
							<path d="M21.35 11.1H12v2.9h5.35c-.25 1.4-1.05 2.6-2.25 3.4v2.8h3.6c2.1-1.95 3.3-4.85 3.3-8.3 0-.6-.05-1.2-.15-1.8z" />
							<path d="M12 21c2.95 0 5.45-.95 7.25-2.6l-3.6-2.8c-1 .65-2.25 1.05-3.65 1.05-2.8 0-5.2-1.9-6.05-4.45H2.25v2.85C4.05 18.65 7.75 21 12 21z" />
							<path d="M5.95 12.2c-.2-.65-.35-1.35-.35-2.2s.15-1.55.35-2.2V4.95H2.25C1.45 6.5 1 8.2 1 10s.45 3.5 1.25 5.05l3.7-2.85z" />
							<path d="M12 5.35c1.6 0 3.05.55 4.2 1.65l3.15-3.15C17.45 2.05 14.95 1 12 1 7.75 1 4.05 3.35 2.25 6.95l3.7 2.85C6.8 7.25 9.2 5.35 12 5.35z" />
						</svg>
						<span>Link Google account</span>
					</button>
				</div>
			</section>

			<section className="auth-card settings-card" aria-labelledby="security-heading">
				<h2 id="security-heading" className="settings-section-title">
					Password &amp; Session
				</h2>
				<div className="settings-footer-actions">
					<Link to="/forgot-password" className="nav-btn">
						{hasLocalPassword ? 'Reset password via email' : 'Set a password via email'}
					</Link>
					<Link to="/dashboard" className="nav-btn">
						&larr; Back to Dashboard
					</Link>
					<button type="button" className="nav-btn nav-btn-logout" onClick={logout}>
						Log out
					</button>
				</div>
			</section>
		</main>
	);
}
