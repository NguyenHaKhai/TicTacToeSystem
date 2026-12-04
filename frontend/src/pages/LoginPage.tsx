import { useEffect, useRef, useState, type SubmitEvent } from 'react';
import { LoadingSkeleton } from '../components/LoadingSkeleton';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Link, Navigate, useNavigate, useSearchParams } from '../router';
import { apiFetch } from '../utils/api';

const OAUTH_ERROR_MESSAGES: Record<string, string> = {
	oauth_failed:
		'Google sign-in failed or was cancelled. Please try again or sign in with your email and password.',
	email_not_verified:
		'Your Google account email is not verified. Please verify your email with Google before signing in.',
	account_link_required:
		'An account with this email already exists with a password. Please sign in with your email and password first, then link your Google account in Settings.',
	oauth_missing_claims:
		'Google did not return the required profile details (email and account ID). Please try again.'
};

function resolveSafeRedirect(redirectParam: string | null): string {
	if (!redirectParam) return '/dashboard';
	if (redirectParam.startsWith('/') && !redirectParam.startsWith('//')) {
		return redirectParam;
	}
	return '/dashboard';
}

export function LoginPage() {
	const { user, isLoading, refreshUser } = useAuth();
	const { showToast } = useToast();
	const navigate = useNavigate();
	const [searchParams] = useSearchParams();

	const errorParam = searchParams.get('error');
	const resetParam = searchParams.get('reset');
	const redirectTarget = resolveSafeRedirect(searchParams.get('redirect'));

	const [email, setEmail] = useState('');
	const [password, setPassword] = useState('');
	const [showPassword, setShowPassword] = useState(false);
	const [emailError, setEmailError] = useState('');
	const [passwordError, setPasswordError] = useState('');
	const [formError, setFormError] = useState('');
	const [isSubmitting, setIsSubmitting] = useState(false);

	const emailInputRef = useRef<HTMLInputElement | null>(null);
	const passwordInputRef = useRef<HTMLInputElement | null>(null);
	const announcedQueryRef = useRef<string>('');

	const oauthBannerError = errorParam
		? (OAUTH_ERROR_MESSAGES[errorParam] ??
			'Authentication failed. Please try signing in again.')
		: '';
	const resetSuccessBanner =
		resetParam === 'success'
			? 'Password reset successful! You can now sign in with your new password.'
			: '';

	useEffect(() => {
		const queryKey = `${errorParam ?? ''}|${resetParam ?? ''}`;
		if (!queryKey || queryKey === '|' || announcedQueryRef.current === queryKey) {
			return;
		}
		announcedQueryRef.current = queryKey;

		if (oauthBannerError) {
			showToast(oauthBannerError, 'error');
		} else if (resetSuccessBanner) {
			showToast(resetSuccessBanner, 'success');
		}
	}, [errorParam, resetParam, oauthBannerError, resetSuccessBanner, showToast]);

	if (isLoading) {
		return <LoadingSkeleton label="Checking session..." variant="auth" />;
	}

	if (user) {
		return <Navigate to={redirectTarget} replace />;
	}

	function validateEmail(value: string): string {
		const trimmed = value.trim();
		if (!trimmed) return 'Please enter your email address.';
		if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
			return 'Please enter a valid email address.';
		}
		return '';
	}

	function validatePassword(value: string): string {
		if (!value) return 'Please enter your password.';
		return '';
	}

	async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
		e.preventDefault();
		setFormError('');

		const nextEmailErr = validateEmail(email);
		const nextPassErr = validatePassword(password);
		setEmailError(nextEmailErr);
		setPasswordError(nextPassErr);

		if (nextEmailErr) {
			emailInputRef.current?.focus();
			return;
		}
		if (nextPassErr) {
			passwordInputRef.current?.focus();
			return;
		}

		setIsSubmitting(true);
		try {
			const response = await apiFetch('/api/auth/login', {
				method: 'POST',
				skipAuthRedirect: true,
				body: JSON.stringify({
					email: email.trim(),
					password
				})
			});

			const payload = (await response.json().catch(() => ({}))) as {
				message?: string;
				code?: string;
			};

			if (!response.ok) {
				const errMsg =
					payload.message || 'Invalid email or password. Please check your credentials.';
				setFormError(errMsg);
				showToast(errMsg, 'error');
				return;
			}

			await refreshUser();
			showToast('Signed in successfully!', 'success', 3500);
			navigate(redirectTarget, { replace: true });
		} catch {
			const netErr = 'Unable to reach the authentication server. Please try again.';
			setFormError(netErr);
			showToast(netErr, 'error');
		} finally {
			setIsSubmitting(false);
		}
	}

	function handleGoogleSignIn() {
		window.location.href = '/oauth2/authorization/google';
	}

	const registerLink =
		redirectTarget !== '/dashboard'
			? `/register?redirect=${encodeURIComponent(redirectTarget)}`
			: '/register';

	return (
		<main className="app-shell auth-shell">
			<nav className="user-topbar" aria-label="Back navigation">
				<Link to="/dashboard" className="nav-btn">
					&larr; Play as guest
				</Link>
			</nav>
			<header>
				<p className="eyebrow">Tic tac toe &bull; Account</p>
				<h1>Sign in.</h1>
			</header>

			<section className="auth-card" aria-labelledby="login-heading">
				<h2 id="login-heading" className="visually-hidden">
					Sign in to your account
				</h2>

				{resetSuccessBanner && (
					<div className="auth-banner auth-banner-success" role="status">
						<strong>Password updated:</strong> {resetSuccessBanner}
					</div>
				)}

				{(oauthBannerError || formError) && (
					<div className="auth-banner auth-banner-error" role="alert">
						<strong>Sign-in error:</strong> {formError || oauthBannerError}
					</div>
				)}

				<button
					type="button"
					className="google-btn"
					onClick={handleGoogleSignIn}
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
					<span>Continue with Google</span>
				</button>

				<div className="auth-divider" aria-hidden="true">
					<span>or with email</span>
				</div>

				<form
					className="auth-form"
					method="POST"
					action="/api/auth/login"
					noValidate
					onSubmit={handleSubmit}
				>
					<div className="form-field">
						<label htmlFor="login-email">
							Email address <span aria-hidden="true">*</span>
						</label>
						<input
							ref={emailInputRef}
							id="login-email"
							name="email"
							type="email"
							autoComplete="username"
							spellCheck={false}
							enterKeyHint="next"
							required
							value={email}
							aria-invalid={Boolean(emailError)}
							aria-describedby={emailError ? 'login-email-error' : undefined}
							onChange={(e) => {
								setEmail(e.target.value);
								if (emailError) setEmailError('');
								if (formError) setFormError('');
							}}
							onBlur={() => {
								if (email) setEmailError(validateEmail(email));
							}}
						/>
						{emailError && (
							<span id="login-email-error" className="field-error" role="alert">
								{emailError}
							</span>
						)}
					</div>

					<div className="form-field">
						<div className="field-label-row">
							<label htmlFor="login-password">
								Password <span aria-hidden="true">*</span>
							</label>
							<Link to="/forgot-password" className="field-link">
								Forgot password?
							</Link>
						</div>
						<div className="password-input-row">
							<input
								ref={passwordInputRef}
								id="login-password"
								name="password"
								type={showPassword ? 'text' : 'password'}
								autoComplete="current-password"
								enterKeyHint="done"
								required
								value={password}
								aria-invalid={Boolean(passwordError)}
								aria-describedby={passwordError ? 'login-password-error' : undefined}
								onChange={(e) => {
									setPassword(e.target.value);
									if (passwordError) setPasswordError('');
									if (formError) setFormError('');
								}}
								onBlur={() => {
									if (password) setPasswordError(validatePassword(password));
								}}
							/>
							<button
								type="button"
								className="password-toggle-btn"
								aria-pressed={showPassword}
								aria-label={showPassword ? 'Hide password' : 'Show password'}
								onClick={() => setShowPassword((prev) => !prev)}
							>
								{showPassword ? 'Hide' : 'Show'}
							</button>
						</div>
						{passwordError && (
							<span id="login-password-error" className="field-error" role="alert">
								{passwordError}
							</span>
						)}
					</div>

					<button type="submit" className="submit-btn" disabled={isSubmitting}>
						{isSubmitting ? 'Signing in...' : 'Sign in'}
					</button>
				</form>

				<p className="auth-footer-text">
					Don&apos;t have an account?{' '}
					<Link to={registerLink} className="auth-link">
						Create an account
					</Link>
				</p>
			</section>
		</main>
	);
}
